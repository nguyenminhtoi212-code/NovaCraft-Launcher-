//! Pure Rust runtime selector for the bundled Java/LWJGL/auth artifacts inside `app/src/main/assets/`.
//!
//! Does NOT replace or alter the actual JVM bytecode or `.so` binaries; instead resolves the
//! exact compatible runtime versions so Java/Forge/Fabric launches stay 100% intact.

/// Parsed Minecraft release version (`major.minor.patch` or `year.drop` style like `26.1`).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct McVersion {
    pub major: u32,
    pub minor: u32,
    pub patch: u32,
}

impl McVersion {
    /// Parse common Minecraft version strings including loader-decorated IDs such as
    /// `1.12.2`, `1.20.4`, `1.21.4`, `26.1`, and `fabric-loader-0.16.9-1.21.4`.
    pub fn parse(raw: &str) -> Option<Self> {
        let trimmed = raw.trim();
        let mut selected: Option<&str> = None;

        if let Some(prefix) = trimmed.split(|c: char| !c.is_ascii_digit() && c != '.').next() {
            if prefix.contains('.') {
                selected = Some(prefix);
            }
        }
        if selected.is_none() {
            for tok in trimmed.split(|c: char| !c.is_ascii_digit() && c != '.') {
                if tok.starts_with("1.") || tok.starts_with("26.") || tok.starts_with("27.") {
                    selected = Some(tok);
                }
            }
        }
        let cleaned = selected.or_else(|| {
            trimmed
                .split(|c: char| !c.is_ascii_digit() && c != '.')
                .find(|s| !s.is_empty())
        })?;

        let mut parts = cleaned.split('.').filter(|p| !p.is_empty());
        let major = parts.next()?.parse::<u32>().ok()?;
        let minor = parts.next().and_then(|p| p.parse::<u32>().ok()).unwrap_or(0);
        let patch = parts.next().and_then(|p| p.parse::<u32>().ok()).unwrap_or(0);
        Some(Self {
            major,
            minor,
            patch,
        })
    }
}

/// Select the bundled JRE major version (`8`, `17`, `21`, or `25`) from `app/src/main/assets/runtimes/`.
#[inline]
pub fn select_jre_major(mc_version: &str) -> i32 {
    let Some(v) = McVersion::parse(mc_version) else {
        return 21;
    };
    if v.major >= 26 {
        return 25;
    }
    if v.major == 1 {
        return match (v.minor, v.patch) {
            (0..=16, _) => 8,
            (17..=19, _) => 17,
            (20, 0..=4) => 17,
            (20, _) => 21,
            (21, _) => 21,
            _ => 25,
        };
    }
    21
}

/// Return the bundled LWJGL directory name (`3.3.3` or `3.4.1`) from `app/src/main/assets/app_runtime/lwjgl/`.
#[inline]
pub fn select_lwjgl_version(mc_version: &str) -> &'static str {
    match McVersion::parse(mc_version) {
        Some(v) if v.major >= 26 || (v.major == 1 && v.minor >= 22) => "3.4.1",
        _ => "3.3.3",
    }
}

/// Numeric code for JNI (`333` = `3.3.3`, `341` = `3.4.1`).
#[inline]
pub fn select_lwjgl_code(mc_version: &str) -> i32 {
    if select_lwjgl_version(mc_version) == "3.4.1" {
        341
    } else {
        333
    }
}

/// Auth agent JAR relative paths inside `app/src/main/assets/`.
pub fn auth_agent_asset(account_type: &str) -> Option<&'static str> {
    match account_type.trim().to_ascii_lowercase().as_str() {
        "elyby" | "authlib" | "custom" => Some("components/auth_libs/authlib-injector.jar"),
        "nide8" => Some("components/auth_libs/nide8auth.jar"),
        _ => None,
    }
}

/// Complete launch asset plan resolved strictly from existing APK asset paths.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct JavaAssetLaunchPlan {
    pub jre_major: i32,
    pub jre_dir: &'static str,
    pub lwjgl_version: &'static str,
    pub lwjgl_dir: &'static str,
    pub auth_agent_jar: Option<&'static str>,
    pub launcher_wrapper_jar: &'static str,
}

pub fn build_asset_launch_plan(mc_version: &str, account_type: &str) -> JavaAssetLaunchPlan {
    let jre_major = select_jre_major(mc_version);
    let jre_dir = match jre_major {
        8 => "runtimes/jre-8",
        17 => "runtimes/jre-17",
        25 => "runtimes/jre-25",
        _ => "runtimes/jre-21",
    };
    let lwjgl_version = select_lwjgl_version(mc_version);
    let lwjgl_dir = if lwjgl_version == "3.4.1" {
        "app_runtime/lwjgl/3.4.1"
    } else {
        "app_runtime/lwjgl/3.3.3"
    };
    JavaAssetLaunchPlan {
        jre_major,
        jre_dir,
        lwjgl_version,
        lwjgl_dir,
        auth_agent_jar: auth_agent_asset(account_type),
        launcher_wrapper_jar: "components/launcher/MioLaunchWrapper.jar",
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn jre_and_lwjgl_selection_matches_bundled_assets() {
        assert_eq!(select_jre_major("1.12.2"), 8);
        assert_eq!(select_jre_major("1.16.5"), 8);
        assert_eq!(select_jre_major("1.18.2"), 17);
        assert_eq!(select_jre_major("1.20.4"), 17);
        assert_eq!(select_jre_major("1.20.6"), 21);
        assert_eq!(select_jre_major("1.21.4"), 21);
        assert_eq!(select_jre_major("26.1"), 25);
        assert_eq!(select_lwjgl_code("1.21.4"), 333);
        assert_eq!(select_lwjgl_code("26.1"), 341);
        assert_eq!(
            auth_agent_asset("elyby"),
            Some("components/auth_libs/authlib-injector.jar")
        );
        assert_eq!(auth_agent_asset("microsoft"), None);
    }
}
