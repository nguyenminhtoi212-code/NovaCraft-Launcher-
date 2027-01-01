//! Pure Rust rewrite of the logic inside `app/src/main/assets/skinview/`:
//! - `skinview.html` (~30 FPS frame-cap wrapper & container template metadata)
//! - `skinview.js` (Modrinth-style idle breathing/cape wave math, animation registry,
//!   spherical camera orbit, exponential decay reset, and Steve fallback URL handling).
//!
//! IMPORTANT: The original WebView files under `app/src/main/assets/skinview/` and `steve.png`
//! remain 100% intact on disk so the existing Android Java/WebView skin viewer keeps working.

use core::f64::consts::PI;

pub const FALLBACK_SKIN_URL: &str = "https://appassets.androidplatform.net/assets/steve.png";
pub const SKINVIEW_HTML_ASSET: &str = "skinview/skinview.html";
pub const SKINVIEW_JS_ASSET: &str = "skinview/skinview.js";
pub const SKINVIEW_BUNDLE_ASSET: &str = "skinview/skinview3d.bundle.js";
pub const DEFAULT_SKIN_PNG_ASSET: &str = "steve.png";

/// Frame cap interval mirroring `setTimeout(..., 16)` in `skinview.html` (~30 fps safe budget).
pub const SKINVIEW_FRAME_DELAY_MS: u32 = 16;
/// Max delta clamp mirroring `IdleAnimation.maxDelta` in `skinview.js`.
pub const IDLE_MAX_DELTA_SEC: f64 = 0.05;
/// Exponential camera reset decay rate mirroring `DECAY = 6` in `skinview.js`.
pub const CAMERA_RESET_DECAY: f64 = 6.0;
/// Default orbit distance & pitch mirroring `setAzimuthAndPitch(0, 10)` / `resetCamera()`.
pub const DEFAULT_CAMERA_AZIMUTH_DEG: f64 = 0.0;
pub const DEFAULT_CAMERA_PITCH_DEG: f64 = 10.0;
pub const DEFAULT_CAMERA_DISTANCE: f64 = 60.0;
pub const RESET_CAMERA_DISTANCE: f64 = 52.0;

/// Supported player animation names from `startAnim(name, speed)` in `skinview.js`.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SkinAnimationKind {
    DefaultIdle,
    NewIdle,
    Walking,
    Running,
    Flying,
    Wave,
    Crouch,
    Hit,
}

impl SkinAnimationKind {
    pub fn parse(name: &str) -> Option<Self> {
        match name.trim() {
            "DefaultIdle" => Some(Self::DefaultIdle),
            "NewIdle" => Some(Self::NewIdle),
            "Walking" => Some(Self::Walking),
            "Running" => Some(Self::Running),
            "Flying" => Some(Self::Flying),
            "Wave" => Some(Self::Wave),
            "Crouch" => Some(Self::Crouch),
            "Hit" => Some(Self::Hit),
            _ => None,
        }
    }

    pub fn as_js_name(self) -> &'static str {
        match self {
            Self::DefaultIdle => "DefaultIdle",
            Self::NewIdle => "NewIdle",
            Self::Walking => "Walking",
            Self::Running => "Running",
            Self::Flying => "Flying",
            Self::Wave => "Wave",
            Self::Crouch => "Crouch",
            Self::Hit => "Hit",
        }
    }
}

/// Cape rotation radians computed identically to `IdleAnimation.getCapeRotation(t)`.
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct CapeRotation {
    pub x_rad: f64,
    pub z_rad: f64,
}

/// Complete idle rig sample for head, body, arms, and cape at elapsed time `t` (seconds).
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct IdlePose {
    pub body_y: f64,
    pub head_y: f64,
    pub body_rot_x: f64,
    pub body_rot_z: f64,
    pub head_rot_y: f64,
    pub head_rot_x: f64,
    pub head_rot_z: f64,
    pub arm_rot_x: f64,
    pub right_arm_rot_z: f64,
    pub left_arm_rot_z: f64,
    pub cape: CapeRotation,
}

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct Vec3 {
    pub x: f64,
    pub y: f64,
    pub z: f64,
}

/// Compute `IdleAnimation.getCapeRotation(t)` in pure Rust.
#[inline]
pub fn compute_cape_rotation(t_sec: f64) -> CapeRotation {
    let wave1 = (t_sec * PI * 2.0 * 0.3).sin();
    let wave2 = (t_sec * PI * 2.0 * 0.25).sin() * 0.3;
    let mut normalized = (wave1 + wave2 + 1.3) / 2.6;
    if normalized < 0.0 {
        normalized = 0.0;
    } else if normalized > 1.0 {
        normalized = 1.0;
    }
    let angle_x = 0.15 + normalized * 0.15;
    let wave_z = (t_sec * PI * 2.0 * 0.35).sin();
    let angle_z = 0.03 + (wave_z + 1.0) / 2.0 * 0.03;
    CapeRotation {
        x_rad: angle_x,
        z_rad: angle_z,
    }
}

/// Compute full `IdleAnimation.animate(player, delta)` pose at elapsed time `t_sec`.
pub fn compute_idle_pose(t_sec: f64) -> IdlePose {
    let arm_x = (t_sec * 2.2).sin() * 0.05;
    let arm_z = ((t_sec * 1.8).sin() + 1.0) / 2.0 * -0.05;
    IdlePose {
        body_y: (t_sec * 2.2).sin() * -0.1 - 6.1,
        head_y: (t_sec * 2.2).sin() * -0.1 - 0.1,
        body_rot_x: (t_sec * 2.2).sin() * 0.02,
        body_rot_z: (t_sec * 1.5).sin() * 0.01,
        head_rot_y: (t_sec * 0.6).sin() * 0.1,
        head_rot_x: (t_sec * 2.2).sin() * 0.04,
        head_rot_z: (t_sec * 1.5).sin() * 0.01,
        arm_rot_x: arm_x,
        right_arm_rot_z: arm_z,
        left_arm_rot_z: -arm_z,
        cape: compute_cape_rotation(t_sec),
    }
}

/// Convert azimuth/pitch degrees and distance into camera coordinates relative to target.
pub fn orbit_camera_position(target: Vec3, azimuth_deg: f64, pitch_deg: f64, distance: f64) -> Vec3 {
    let az = azimuth_deg * PI / 180.0;
    let pitch = pitch_deg * PI / 180.0;
    Vec3 {
        x: target.x + distance * pitch.cos() * az.sin(),
        y: target.y + distance * pitch.sin(),
        z: target.z + distance * pitch.cos() * az.cos(),
    }
}

/// Exponential frame-rate-independent decay factor `1 - e^(-6 * min(dt, 0.1))`.
#[inline]
pub fn camera_reset_alpha(raw_dt_sec: f64) -> f64 {
    let dt = raw_dt_sec.clamp(0.0, 0.1);
    1.0 - (-CAMERA_RESET_DECAY * dt).exp()
}

/// Resolve skin URL safely with Steve fallback matching `skinview.js`.
pub fn resolve_skin_url(raw: Option<&str>) -> &str {
    match raw.map(str::trim) {
        Some(url) if !url.is_empty() && url != "null" && url != "undefined" => url,
        _ => FALLBACK_SKIN_URL,
    }
}

/// Regenerate the canonical `skinview/skinview.html` shell if ever needed for APK recovery.
pub fn render_skinview_html() -> &'static str {
    concat!(
        "<!DOCTYPE html>\n",
        "<html>\n<head>\n",
        "    <meta charset=\"utf-8\">\n",
        "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no\">\n",
        "    <style>\n",
        "        html, body { margin: 0; padding: 0; overflow: hidden; background-color: transparent; }\n",
        "        #skin-container { width: 100%; height: 100%; display: flex; justify-content: center; align-items: center; }\n",
        "        canvas { display: block; }\n",
        "    </style>\n",
        "    <script src=\"skinview3d.bundle.js\"></script>\n",
        "</head>\n<body>\n",
        "<div id=\"skin-container\"></div>\n",
        "<script src=\"skinview.js\"></script>\n",
        "</body>\n</html>\n"
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cape_and_camera_math_match_skinview_js() {
        let c = compute_cape_rotation(0.0);
        assert!((0.15..=0.30).contains(&c.x_rad));
        assert!((0.03..=0.06).contains(&c.z_rad));
        let alpha = camera_reset_alpha(0.05);
        assert!(alpha > 0.25 && alpha < 0.27);
        assert_eq!(SkinAnimationKind::parse("NewIdle"), Some(SkinAnimationKind::NewIdle));
        assert_eq!(SkinAnimationKind::parse("Unknown"), None);
        assert_eq!(resolve_skin_url(Some("null")), FALLBACK_SKIN_URL);
        assert_eq!(
            resolve_skin_url(Some("https://example.com/skin.png")),
            "https://example.com/skin.png"
        );
    }
}
