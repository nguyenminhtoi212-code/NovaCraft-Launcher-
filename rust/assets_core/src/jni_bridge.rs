//! Zero-dependency `extern "C"` JNI bindings for
//! `com.aistudio.novacraft.launcher.core.utils.RustAssetsBridge`.

use core::ffi::c_void;

use crate::config::clamp_trim_mb;
use crate::embedded_config;
use crate::manifest::{
    config_asset_count, java_critical_count, manifest_count, skin_asset_count, verify_size_by_index,
};
use crate::runtime::{select_jre_major, select_lwjgl_code};
use crate::skinview::{camera_reset_alpha, compute_cape_rotation};
use crate::{required_java_asset_count, ASSET_CATALOG, ASSETS_ENGINE_VERSION};

/// Default option integer codes matching `DEFAULT_OPTIONS_TXT` (moved out of `assets/game/options.txt`).
pub const OPT_RENDER_DISTANCE: i32 = 0;
pub const OPT_SIMULATION_DISTANCE: i32 = 1;
pub const OPT_PARTICLES: i32 = 2;
pub const OPT_MAX_FPS: i32 = 3;
pub const OPT_AO: i32 = 4;
pub const OPT_MIPMAP_LEVELS: i32 = 5;
pub const OPT_ANISOTROPIC_FILTERING: i32 = 6;
pub const OPT_NARRATOR: i32 = 7;

/// Embedded APK & GitHub configuration keys served directly from `libnovacraft_rust_assets.so`.
pub const CFG_MEMORY_SAVER_ENABLED: i32 = 0;
pub const CFG_MEMORY_TRIM_THRESHOLD_MB: i32 = 1;
pub const CFG_LOW_END_AGGRESSIVE_TRIM: i32 = 2;
pub const CFG_WAITING_SCREEN_ENABLED: i32 = 3;
pub const CFG_WAITING_LOG_CAP: i32 = 4;
pub const CFG_WAITING_TICK_MS: i32 = 5;
pub const CFG_MEM_POLL_MS: i32 = 6;
pub const CFG_JAVA_GC_COOLDOWN_MS: i32 = 7;
pub const CFG_JAVA_FAST_BOOT: i32 = 8;
pub const CFG_SKIP_SYNC_GC_ON_WAIT: i32 = 9;
pub const CFG_GC_ON_CRITICAL_TRIM: i32 = 10;
pub const CFG_DISABLE_BACKDROP_BLUR_ON_WAIT: i32 = 11;
pub const CFG_INSTALL_MAX_CONCURRENCY: i32 = 12;
pub const CFG_MOD_MAX_CONCURRENCY: i32 = 13;
pub const CFG_DOWNLOAD_MAX_RETRIES: i32 = 14;
pub const CFG_PROFILE_CODE: i32 = 15;
pub const CFG_SIZE_OPT_CODE: i32 = 16;
pub const CFG_UNIFIED_UI_STYLE_CODE: i32 = 17;
pub const CFG_GITHUB_CONNECTED: i32 = 18;

/// Resolve a compiled-in configuration integer directly from `embedded_config`.
#[inline]
pub fn embedded_config_int(key: i32) -> i32 {
    match key {
        CFG_MEMORY_SAVER_ENABLED => embedded_config::EMB_RUST_MEMORY_SAVER_ENABLED as i32,
        CFG_MEMORY_TRIM_THRESHOLD_MB => embedded_config::EMB_RUST_MEMORY_TRIM_THRESHOLD_MB,
        CFG_LOW_END_AGGRESSIVE_TRIM => embedded_config::EMB_RUST_LOW_END_AGGRESSIVE_TRIM as i32,
        CFG_WAITING_SCREEN_ENABLED => embedded_config::EMB_RUST_WAITING_SCREEN_ENABLED as i32,
        CFG_WAITING_LOG_CAP => embedded_config::EMB_RUST_WAITING_LOG_CAP,
        CFG_WAITING_TICK_MS => embedded_config::EMB_RUST_WAITING_TICK_MS,
        CFG_MEM_POLL_MS => embedded_config::EMB_RUST_MEM_POLL_MS,
        CFG_JAVA_GC_COOLDOWN_MS => embedded_config::EMB_RUST_JAVA_GC_COOLDOWN_MS,
        CFG_JAVA_FAST_BOOT => embedded_config::EMB_RUST_JAVA_FAST_BOOT as i32,
        CFG_SKIP_SYNC_GC_ON_WAIT => embedded_config::EMB_RUST_SKIP_SYNC_GC_ON_WAIT as i32,
        CFG_GC_ON_CRITICAL_TRIM => embedded_config::EMB_RUST_GC_ON_CRITICAL_TRIM as i32,
        CFG_DISABLE_BACKDROP_BLUR_ON_WAIT => {
            embedded_config::EMB_RUST_DISABLE_BACKDROP_BLUR_ON_WAIT as i32
        }
        CFG_INSTALL_MAX_CONCURRENCY => embedded_config::EMB_RUST_INSTALL_MAX_CONCURRENCY,
        CFG_MOD_MAX_CONCURRENCY => embedded_config::EMB_RUST_MOD_MAX_CONCURRENCY,
        CFG_DOWNLOAD_MAX_RETRIES => embedded_config::EMB_RUST_DOWNLOAD_MAX_RETRIES,
        CFG_PROFILE_CODE => embedded_config::EMB_PROFILE_CODE,
        CFG_SIZE_OPT_CODE => embedded_config::EMB_SIZE_OPT_CODE,
        CFG_UNIFIED_UI_STYLE_CODE => embedded_config::EMB_UNIFIED_UI_STYLE_CODE,
        CFG_GITHUB_CONNECTED => embedded_config::EMB_GITHUB_CONNECTED as i32,
        _ => -1,
    }
}

/// Pack `(major, minor, patch, explicit_java_major)` into the JRE major version (`8`, `17`, `21`, `25`).
#[inline]
pub fn select_jre_from_parts(major: i32, minor: i32, patch: i32, explicit_java_major: i32) -> i32 {
    if explicit_java_major > 0 {
        return match explicit_java_major {
            25.. => 25,
            21..=24 => 21,
            17..=20 => 17,
            _ => 8,
        };
    }
    if major >= 26 {
        return 25;
    }
    if major == 1 {
        return match (minor, patch) {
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

/// Default numeric option values that replace `app/src/main/assets/game/options.txt`.
#[inline]
pub fn default_option_int(kind: i32) -> i32 {
    match kind {
        OPT_RENDER_DISTANCE => 2,
        OPT_SIMULATION_DISTANCE => 2,
        OPT_PARTICLES => 2,
        OPT_MAX_FPS => 260,
        OPT_AO => 0,
        OPT_MIPMAP_LEVELS => 0,
        OPT_ANISOTROPIC_FILTERING => 1,
        OPT_NARRATOR => 0,
        _ => 0,
    }
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeVersion(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    ASSETS_ENGINE_VERSION
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeCatalogCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    ASSET_CATALOG.len() as i32
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeRequiredJavaCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    required_java_asset_count() as i32
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeSelectJreMajor(
    _env: *mut c_void,
    _class: *mut c_void,
    major: i32,
    minor: i32,
    patch: i32,
    explicit_java_major: i32,
) -> i32 {
    let _ = select_jre_major;
    select_jre_from_parts(major, minor, patch, explicit_java_major)
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeSelectLwjglCode(
    _env: *mut c_void,
    _class: *mut c_void,
    major: i32,
    minor: i32,
    force_341: i32,
) -> i32 {
    if force_341 != 0 || major >= 26 || (major == 1 && minor >= 22) {
        341
    } else {
        let _ = select_lwjgl_code;
        333
    }
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeSanitizeTrimMb(
    _env: *mut c_void,
    _class: *mut c_void,
    raw_mb: i32,
) -> i32 {
    clamp_trim_mb(raw_mb)
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeDefaultOptionInt(
    _env: *mut c_void,
    _class: *mut c_void,
    kind: i32,
) -> i32 {
    default_option_int(kind)
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeGetConfigInt(
    _env: *mut c_void,
    _class: *mut c_void,
    key: i32,
) -> i32 {
    embedded_config_int(key)
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeHasGitHubSource(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    embedded_config::EMB_GITHUB_CONNECTED as i32
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeManifestCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    manifest_count() as i32
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeJavaCriticalCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    java_critical_count() as i32
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeSkinAssetCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    skin_asset_count() as i32
}

#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeConfigAssetCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    config_asset_count() as i32
}

/// Cape X rotation in radians scaled by 10_000 (mirrors `skinview.js` `getCapeRotation`).
#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeComputeIdleCapeRotX(
    _env: *mut c_void,
    _class: *mut c_void,
    elapsed_ms: i32,
) -> i32 {
    let t = (elapsed_ms.max(0) as f64) / 1000.0;
    (compute_cape_rotation(t).x_rad * 10_000.0) as i32
}

/// Cape Z rotation in radians scaled by 10_000 (mirrors `skinview.js` `getCapeRotation`).
#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeComputeIdleCapeRotZ(
    _env: *mut c_void,
    _class: *mut c_void,
    elapsed_ms: i32,
) -> i32 {
    let t = (elapsed_ms.max(0) as f64) / 1000.0;
    (compute_cape_rotation(t).z_rad * 10_000.0) as i32
}

/// Exponential camera reset alpha scaled by 10_000 (mirrors `skinview.js` `DECAY = 6`).
#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeComputeResetAlpha(
    _env: *mut c_void,
    _class: *mut c_void,
    dt_ms: i32,
) -> i32 {
    let dt = (dt_ms.max(0) as f64) / 1000.0;
    (camera_reset_alpha(dt) * 10_000.0) as i32
}

/// Verify an asset byte size against `FULL_ASSET_MANIFEST` (`1` = match, `0` = mismatch/invalid).
#[no_mangle]
pub extern "C" fn Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_nativeVerifyManifestSize(
    _env: *mut c_void,
    _class: *mut c_void,
    index: i32,
    actual_bytes: i64,
) -> i32 {
    if index < 0 || actual_bytes < 0 {
        return 0;
    }
    verify_size_by_index(index as usize, actual_bytes as u64) as i32
}
