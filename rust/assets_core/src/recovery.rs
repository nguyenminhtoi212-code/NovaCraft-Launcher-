//! Pure Rust APK configuration recovery & full-manifest integrity verification.
//!
//! Uses the configuration baked inside `libnovacraft_rust_assets.so` (`embedded_config`) to
//! reconstruct missing/corrupted APK config files (`horizon-engine.properties`, default
//! `options.txt`, and runtime `version` markers) **without ever deleting Java or skin files**.

use std::fs;
use std::path::Path;

use crate::config::{HorizonAssetsConfig, MinecraftOptions};
use crate::embedded_config;
use crate::manifest::{
    config_asset_count, java_critical_count, manifest_count, skin_asset_count,
    FULL_ASSET_MANIFEST,
};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ApkRecoveryReport {
    pub total_manifest_files: usize,
    pub present_files: usize,
    pub missing_java_files: usize,
    pub missing_skin_files: usize,
    pub missing_config_files: usize,
    pub missing_other_files: usize,
    pub size_mismatches: usize,
    pub version_mismatches: usize,
    pub restored_files: usize,
}

impl ApkRecoveryReport {
    /// True when all Java runtime/auth/LWJGL files are present intact.
    pub fn java_intact(&self) -> bool {
        self.missing_java_files == 0
    }

    /// True when the 3D skin viewer and Steve skin PNG are intact.
    pub fn skin_intact(&self) -> bool {
        self.missing_skin_files == 0
    }

    /// True when every required config, Java, and skin file is healthy.
    pub fn apk_ready(&self) -> bool {
        self.java_intact() && self.skin_intact() && self.missing_config_files == 0
    }
}

/// Build a canonical `HorizonAssetsConfig` directly from values baked inside `libnovacraft_rust_assets.so`.
pub fn embedded_horizon_config() -> HorizonAssetsConfig {
    HorizonAssetsConfig {
        source_repo: embedded_config::EMB_SOURCE_REPO.to_string(),
        commit: embedded_config::EMB_COMMIT.to_string(),
        profile: embedded_config::EMB_PROFILE.to_string(),
        size_opt: embedded_config::EMB_SIZE_OPT.to_string(),
        ndk: embedded_config::EMB_NDK.to_string(),
        patch_set: embedded_config::EMB_PATCH_SET.to_string(),
        release_repo: embedded_config::EMB_GITHUB_REPO.to_string(),
        rust_memory_saver_enabled: embedded_config::EMB_RUST_MEMORY_SAVER_ENABLED,
        rust_memory_trim_threshold_mb: embedded_config::EMB_RUST_MEMORY_TRIM_THRESHOLD_MB,
        rust_low_end_aggressive_trim: embedded_config::EMB_RUST_LOW_END_AGGRESSIVE_TRIM,
        rust_waiting_screen_enabled: embedded_config::EMB_RUST_WAITING_SCREEN_ENABLED,
        rust_waiting_log_cap: embedded_config::EMB_RUST_WAITING_LOG_CAP,
        rust_waiting_tick_ms: embedded_config::EMB_RUST_WAITING_TICK_MS as i64,
        rust_mem_poll_ms: embedded_config::EMB_RUST_MEM_POLL_MS as i64,
        rust_java_gc_cooldown_ms: embedded_config::EMB_RUST_JAVA_GC_COOLDOWN_MS as i64,
        rust_java_fast_boot: embedded_config::EMB_RUST_JAVA_FAST_BOOT,
        rust_skip_sync_gc_on_wait: embedded_config::EMB_RUST_SKIP_SYNC_GC_ON_WAIT,
        rust_gc_on_critical_trim: embedded_config::EMB_RUST_GC_ON_CRITICAL_TRIM,
        rust_disable_backdrop_blur_on_wait: embedded_config::EMB_RUST_DISABLE_BACKDROP_BLUR_ON_WAIT,
        rust_install_max_concurrency: embedded_config::EMB_RUST_INSTALL_MAX_CONCURRENCY,
        rust_mod_max_concurrency: embedded_config::EMB_RUST_MOD_MAX_CONCURRENCY,
        rust_download_max_retries: embedded_config::EMB_RUST_DOWNLOAD_MAX_RETRIES,
        unified_ui_style: embedded_config::EMB_UNIFIED_UI_STYLE.to_string(),
    }
}

/// Serialize canonical `horizon-engine.properties` from the compiled `.so` config for APK recovery.
pub fn render_recovery_properties() -> String {
    let mut out = String::from(
        "# Restored from libnovacraft_rust_assets.so embedded config (non-destructive recovery).\n",
    );
    out.push_str(&embedded_horizon_config().to_properties());
    out
}

/// Serialize exact default mobile-friendly `game/options.txt` from Rust.
pub fn render_recovery_options_txt() -> String {
    let mut opts = MinecraftOptions::default();
    opts.apply_mobile_baseline();
    opts.set("fov", "0.0");
    opts.set("particles", "2");
    opts.set("bobView", "true");
    opts.set("anaglyph3d", "false");
    opts.set("advancedOpengl", "false");
    opts.set("fboEnable", "true");
    opts.set("fancyGraphics", "false");
    opts.set("ao", "0");
    opts.set("clouds", "false");
    opts.set("renderClouds", "false");
    opts.set("snooperEnabled", "true");
    opts.set("pauseOnLostFocus", "true");
    opts.set("touchscreen", "false");
    opts.set("heldItemTooltips", "true");
    opts.set("showInventoryAchievementHint", "false");
    opts.set("anisotropicFiltering", "1");
    opts.set("narrator", "0");
    opts.set("options.narrator", "0");
    opts.set("fullscreen", "false");
    opts.serialize()
}

/// Non-destructively audit all files inside `assets_root`.
pub fn audit_full_manifest(assets_root: &Path) -> ApkRecoveryReport {
    let mut present_files = 0usize;
    let mut missing_java_files = 0usize;
    let mut missing_skin_files = 0usize;
    let mut missing_config_files = 0usize;
    let mut missing_other_files = 0usize;
    let mut size_mismatches = 0usize;
    let mut version_mismatches = 0usize;

    for entry in FULL_ASSET_MANIFEST {
        let full = assets_root.join(entry.path);
        if full.is_file() {
            present_files += 1;
            if let Ok(meta) = fs::metadata(&full) {
                if !entry.config_asset && meta.len() != entry.expected_bytes {
                    size_mismatches += 1;
                }
            }
            if let Some(expected_ver) = entry.version_marker {
                if let Ok(content) = fs::read_to_string(&full) {
                    if content.trim() != expected_ver {
                        version_mismatches += 1;
                    }
                }
            }
        } else if entry.java_critical {
            missing_java_files += 1;
        } else if entry.skin_asset {
            missing_skin_files += 1;
        } else if entry.config_asset {
            missing_config_files += 1;
        } else {
            missing_other_files += 1;
        }
    }

    ApkRecoveryReport {
        total_manifest_files: manifest_count(),
        present_files,
        missing_java_files,
        missing_skin_files,
        missing_config_files,
        missing_other_files,
        size_mismatches,
        version_mismatches,
        restored_files: 0,
    }
}

/// Restore only missing APK config files (`horizon-engine.properties`, `game/options.txt`) and missing `version` markers.
/// Never deletes or overwrites any existing Java archive or skin asset.
pub fn recover_missing_config_and_markers(assets_root: &Path) -> std::io::Result<ApkRecoveryReport> {
    let mut restored = 0usize;

    let prop_path = assets_root.join("horizon-engine.properties");
    if !prop_path.is_file() {
        if let Some(parent) = prop_path.parent() {
            fs::create_dir_all(parent)?;
        }
        fs::write(&prop_path, render_recovery_properties())?;
        restored += 1;
    }

    let options_path = assets_root.join("game/options.txt");
    if !options_path.is_file() {
        if let Some(parent) = options_path.parent() {
            fs::create_dir_all(parent)?;
        }
        fs::write(&options_path, render_recovery_options_txt())?;
        restored += 1;
    }

    for entry in FULL_ASSET_MANIFEST {
        if let Some(marker) = entry.version_marker {
            let marker_path = assets_root.join(entry.path);
            if !marker_path.is_file() {
                if let Some(parent) = marker_path.parent() {
                    fs::create_dir_all(parent)?;
                }
                fs::write(&marker_path, marker)?;
                restored += 1;
            }
        }
    }

    let mut report = audit_full_manifest(assets_root);
    report.restored_files = restored;
    Ok(report)
}

/// Summary counts exposed to diagnostics and GitHub Actions logs.
pub fn manifest_summary_line() -> String {
    format!(
        "total={} java={} skin={} config={}",
        manifest_count(),
        java_critical_count(),
        skin_asset_count(),
        config_asset_count()
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn recovery_properties_roundtrip_cleanly() {
        let text = render_recovery_properties();
        let parsed = HorizonAssetsConfig::parse(&text);
        assert_eq!(parsed, embedded_horizon_config());
        let opts = render_recovery_options_txt();
        assert!(opts.contains("renderDistance:2\n"));
        assert!(opts.contains("maxFps:260\n"));
    }
}
