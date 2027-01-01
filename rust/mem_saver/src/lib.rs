//! Lightweight memory-saving policy & waiting-screen telemetry engine for NovaCraft.
//!
//! Designed with zero external crates (`std`/`core` only) and `panic = "abort"` so the
//! stripped Android `arm64-v8a` shared library (`libnovacraft_rust_mem.so`) stays tiny
//! and allocates zero heap memory on the hot path.
//!
//! Exported JNI methods bind directly to:
//! `com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge`

use core::ffi::c_void;

pub mod gateways;

/// Engine ABI version reported back to Kotlin (`RustMemoryBridge.nativeVersion()`).
pub const MEM_ENGINE_VERSION: i32 = 6;

/// Crash source codes mapped 1:1 with Kotlin `CrashSource`.
pub const CRASH_SOURCE_LAUNCHER: i32 = 0;
pub const CRASH_SOURCE_MEMORY: i32 = 1;
pub const CRASH_SOURCE_GRAPHICS: i32 = 2;
pub const CRASH_SOURCE_GAME_OR_MODS: i32 = 3;
pub const CRASH_SOURCE_UNKNOWN: i32 = 4;

/// JVM preset codes mapped 1:1 with Kotlin `JvmPresetEngine`.
pub const JVM_PRESET_LOW_END: i32 = 0;
pub const JVM_PRESET_BALANCED: i32 = 1;
pub const JVM_PRESET_HIGH_PERFORMANCE: i32 = 2;
pub const JVM_PRESET_CUSTOM: i32 = 3;

/// Horizon/Rust setting sanitizer kinds mapped 1:1 with Kotlin `RustSettingsStore`.
pub const RUST_SETTING_RENDER_SCALE: i32 = 0;
pub const RUST_SETTING_WORKER_LIMIT: i32 = 1;
pub const RUST_SETTING_CACHE_BUDGET_MIB: i32 = 2;
pub const RUST_SETTING_DISPLAY_HZ: i32 = 3;
pub const RUST_SETTING_UI_SCALE_PERCENT: i32 = 4;

/// Action bitmask returned by `evaluate_trim_action`.
pub const ACTION_CLEAR_CACHES: i32 = 1;
pub const ACTION_ALLOW_GC: i32 = 1 << 1;
pub const ACTION_CRITICAL_PRESSURE: i32 = 1 << 2;
pub const ACTION_LOW_MEMORY: i32 = 1 << 3;

/// Android `ComponentCallbacks2` trim level thresholds (stable platform constants).
const TRIM_MEMORY_UI_HIDDEN: i32 = 20;
const TRIM_MEMORY_RUNNING_LOW: i32 = 10;
const TRIM_MEMORY_RUNNING_CRITICAL: i32 = 15;
const TRIM_MEMORY_COMPLETE: i32 = 80;

/// Pure Rust cache budget calculator (MiB) for the Horizon/Rust engine.
/// Returns `0` when the memory saver is disabled (engine decides automatically).
#[inline]
pub fn recommended_cache_budget_mib(
    total_mb: i32,
    avail_mb: i32,
    threshold_mb: i32,
    saver_enabled: bool,
) -> i32 {
    if !saver_enabled {
        return 0;
    }
    let threshold = threshold_mb.clamp(256, 4096);
    let half_threshold = (threshold / 2).max(128);

    if (total_mb > 0 && total_mb <= 3600) || (avail_mb > 0 && avail_mb <= half_threshold) {
        128
    } else if (total_mb > 0 && total_mb <= 5600) || (avail_mb > 0 && avail_mb <= threshold) {
        192
    } else if total_mb > 0 && total_mb <= 7600 {
        256
    } else {
        384
    }
}

/// Computes device RAM pressure as an integer percentage in `0..=100`.
#[inline]
pub fn compute_pressure_percent(total_mb: i32, avail_mb: i32) -> i32 {
    if total_mb <= 0 {
        return 0;
    }
    let clamped_avail = avail_mb.clamp(0, total_mb);
    let used = (total_mb - clamped_avail) as i64;
    let pct = (used * 100) / (total_mb as i64);
    pct.clamp(0, 100) as i32
}

/// Determines whether the waiting screen / trim callback should reclaim memory.
#[inline]
pub fn should_trim(
    avail_mb: i32,
    threshold_mb: i32,
    trim_level: i32,
    low_memory: bool,
    saver_enabled: bool,
) -> bool {
    if !saver_enabled {
        return false;
    }
    let threshold = threshold_mb.clamp(256, 4096);
    let mem_under_threshold = avail_mb > 0 && avail_mb <= threshold;
    let trim_requested = trim_level >= TRIM_MEMORY_RUNNING_LOW
        || trim_level >= TRIM_MEMORY_UI_HIDDEN
        || trim_level == TRIM_MEMORY_COMPLETE;
    low_memory || mem_under_threshold || trim_requested
}

/// Computes the bounded number of waiting-screen log lines to keep in memory.
#[inline]
pub fn cap_log_count(current_size: i32, max_cap: i32) -> i32 {
    let cap = max_cap.clamp(12, 200);
    if current_size <= 0 {
        0
    } else if current_size > cap {
        cap
    } else {
        current_size
    }
}

/// Evaluates the trim action bitmask without touching the heap.
#[inline]
pub fn evaluate_trim_action(
    before_mb: i32,
    after_mb: i32,
    level: i32,
    gc_on_critical: bool,
) -> i32 {
    let is_critical = level == TRIM_MEMORY_RUNNING_CRITICAL || level >= TRIM_MEMORY_COMPLETE;
    let is_low = level >= TRIM_MEMORY_RUNNING_LOW && level < TRIM_MEMORY_UI_HIDDEN;
    let is_background = level >= TRIM_MEMORY_UI_HIDDEN;

    let mut mask = 0;
    if is_critical {
        mask |= ACTION_CRITICAL_PRESSURE | ACTION_LOW_MEMORY | ACTION_CLEAR_CACHES;
        if gc_on_critical {
            mask |= ACTION_ALLOW_GC;
        }
    } else if is_low {
        mask |= ACTION_LOW_MEMORY | ACTION_CLEAR_CACHES;
        if before_mb > 0 && after_mb > 0 && (after_mb - before_mb) > 64 {
            mask |= ACTION_ALLOW_GC;
        }
    } else if is_background {
        mask |= ACTION_CLEAR_CACHES;
    }
    mask
}

/// Computes smooth, bounded waiting-screen progress percentage (`8..=96`) without allocations.
#[inline]
pub fn clamp_progress_percent(stage_index: i32, stage_count: i32, elapsed_sec: i32) -> i32 {
    let count = stage_count.max(1);
    let idx = stage_index.clamp(0, count - 1);
    let base = 20 + (idx * 70) / count;
    let micro = (elapsed_sec.max(0) % 16) * 5 / 16;
    (base + micro).clamp(8, 96)
}

/// Computes a safe, fast-starting maximum JVM heap size (MB) for Minecraft Java Edition.
/// Respects the user's request while preventing OOM kills when device free/total RAM is tight.
#[inline]
pub fn recommended_java_max_heap_mb(
    requested_mb: i32,
    avail_mb: i32,
    total_mb: i32,
    is_64bit: bool,
) -> i32 {
    let mut target = requested_mb.max(512);
    if !is_64bit && target > 1280 {
        target = 1280;
    }
    if total_mb > 0 {
        let cap_by_total = ((total_mb as f32) * 0.62) as i32;
        let safe_total_cap = cap_by_total.max(1024);
        if target > safe_total_cap {
            target = safe_total_cap;
        }
    }
    if avail_mb > 0 && avail_mb < 1400 {
        let safe_avail_cap = (avail_mb - 256).max(512);
        if target > safe_avail_cap {
            target = safe_avail_cap;
        }
    }
    target.max(512)
}

/// Computes a lean initial JVM heap (`-Xms`) so Minecraft Java boots faster without
/// committing large unused memory blocks during the waiting screen.
#[inline]
pub fn recommended_java_initial_heap_mb(
    max_heap_mb: i32,
    current_init_mb: i32,
    avail_mb: i32,
    is_java8: bool,
    fast_boot: bool,
) -> i32 {
    let safe_max = max_heap_mb.max(512);
    let mut init = current_init_mb.clamp(128, safe_max);
    if fast_boot {
        let fast_cap = if is_java8 {
            (safe_max / 4).clamp(192, 512)
        } else if avail_mb > 0 && avail_mb < 1800 {
            (safe_max / 4).clamp(192, 384)
        } else {
            (safe_max / 3).clamp(256, 768)
        };
        if init > fast_cap {
            init = fast_cap;
        }
    }
    init.clamp(128, safe_max)
}

/// Returns `true` when synchronous GC on the waiting screen should be skipped to prevent stalls.
#[inline]
pub fn should_skip_wait_gc(
    avail_mb: i32,
    threshold_mb: i32,
    elapsed_since_gc_ms: i64,
    cooldown_ms: i64,
    skip_sync_gc: bool,
) -> bool {
    let safe_cooldown = cooldown_ms.clamp(3_000, 60_000);
    if elapsed_since_gc_ms < safe_cooldown {
        return true;
    }
    if skip_sync_gc {
        let critical_floor = (threshold_mb.clamp(256, 4096) / 2).max(256);
        return avail_mb <= 0 || avail_mb > critical_floor;
    }
    false
}

/// Computes safe parallel worker count for game installs (`is_mod_api = false`) or
/// rate-limited mod APIs (`is_mod_api = true`) based on live available and total device RAM.
#[inline]
pub fn recommended_download_concurrency(
    base_max: i32,
    avail_mb: i32,
    total_mb: i32,
    is_mod_api: bool,
    saver_enabled: bool,
) -> i32 {
    let hard_cap = if is_mod_api { 8 } else { 24 };
    let floor = if is_mod_api { 2 } else { 4 };
    let mut limit = base_max.clamp(floor, hard_cap);

    if total_mb > 0 && total_mb < 3000 {
        limit = limit.min(if is_mod_api { 3 } else { 6 });
    } else if total_mb > 0 && total_mb < 4500 {
        limit = limit.min(if is_mod_api { 4 } else { 12 });
    }

    if saver_enabled && avail_mb > 0 {
        if avail_mb < 512 {
            limit = limit.min(if is_mod_api { 2 } else { 4 });
        } else if avail_mb < 1024 {
            limit = limit.min(if is_mod_api { 3 } else { 8 });
        } else if avail_mb < 1600 {
            limit = limit.min(if is_mod_api { 5 } else { 14 });
        }
    }

    limit.clamp(floor, hard_cap)
}

/// Returns optimal stream buffer size in bytes (`16KB`, `32KB`, `64KB`, or `128KB`)
/// balancing download throughput and low heap churn.
#[inline]
pub fn recommended_buffer_bytes(
    avail_mb: i32,
    total_mb: i32,
    expected_size_kb: i32,
    saver_enabled: bool,
) -> i32 {
    if expected_size_kb > 0 && expected_size_kb <= 64 {
        return 16 * 1024;
    }
    if saver_enabled && ((avail_mb > 0 && avail_mb < 640) || (total_mb > 0 && total_mb < 3000)) {
        return 32 * 1024;
    }
    if expected_size_kb >= 2048 && (!saver_enabled || avail_mb >= 1600 || avail_mb <= 0) {
        return 128 * 1024;
    }
    64 * 1024
}

/// Computes retry backoff delay in milliseconds, or `-1` when an HTTP status is non-retryable.
/// Honors `Retry-After` seconds on `429`/`503` while capping wait times safely.
#[inline]
pub fn compute_retry_backoff_ms(attempt: i32, http_code: i32, retry_after_sec: i32) -> i32 {
    match http_code {
        400 | 401 | 403 | 404 | 410 | 451 => return -1,
        429 | 503 => {
            if retry_after_sec > 0 {
                return (retry_after_sec.saturating_mul(1000)).clamp(300, 15_000);
            }
            let shift = attempt.clamp(1, 5) - 1;
            return (650 * (1 << shift)).clamp(650, 10_000);
        }
        500 | 502 | 504 => {
            let shift = attempt.clamp(1, 4) - 1;
            return (350 * (1 << shift)).clamp(350, 4_000);
        }
        _ => {
            let shift = attempt.clamp(1, 4) - 1;
            (150 * (1 << shift)).clamp(150, 2_000)
        }
    }
}

/// Returns `true` when an install/mod progress callback should be emitted to the UI.
#[inline]
pub fn should_emit_progress(elapsed_ms: i64, current: i32, total: i32) -> bool {
    current <= 1 || (total > 0 && current >= total) || elapsed_ms >= 60
}

// ---------------------------------------------------------------------------
// v4 Unified Core Policy Modules (Controls, JVM, Diagnostics, Rust Settings)
// ---------------------------------------------------------------------------

/// Computes effective controller deadzone in thousandths (`50..=700`, i.e., `0.05..=0.70`).
#[inline]
pub fn compute_deadzone_milli(base_milli: i32, deadzone_scale_pct: i32) -> i32 {
    let clamped_scale = deadzone_scale_pct.clamp(50, 200) as i64;
    let raw = (base_milli.max(0) as i64 * clamped_scale) / 100;
    raw.clamp(50, 700) as i32
}

/// Computes the smooth quadratic analog stick curve `m * (0.4 + 0.6 * m)` scaled to `0..=1000`.
#[inline]
pub fn compute_stick_curve_milli(mag_milli: i32, deadzone_milli: i32) -> i32 {
    let dz = deadzone_milli.clamp(50, 950);
    if mag_milli <= dz {
        return 0;
    }
    let span = (1000 - dz).max(1) as f32;
    let m = ((mag_milli - dz) as f32 / span).clamp(0.0, 1.0);
    let curve = m * (0.4 + 0.6 * m);
    (curve * 1000.0 + 0.5).clamp(0.0, 1000.0) as i32
}

/// Snaps a milli-percent coordinate (`0..=100_000`) to `step_milli` and clamps safely.
#[inline]
pub fn snap_grid_milli(raw_milli: i32, step_milli: i32, min_milli: i32, max_milli: i32) -> i32 {
    let (lo, hi) = if min_milli <= max_milli {
        (min_milli, max_milli)
    } else {
        let mid = (min_milli + max_milli) / 2;
        return mid;
    };
    let snapped = if step_milli > 0 {
        let half = step_milli / 2;
        if raw_milli >= 0 {
            ((raw_milli + half) / step_milli) * step_milli
        } else {
            ((raw_milli - half) / step_milli) * step_milli
        }
    } else {
        raw_milli
    };
    snapped.clamp(lo, hi)
}

/// Snaps a virtual control dimension in dp to `step_dp` increments inside `[min_dp, max_dp]`.
#[inline]
pub fn snap_size_dp(raw_dp: i32, step_dp: i32, min_dp: i32, max_dp: i32) -> i32 {
    let lo = min_dp.min(max_dp);
    let hi = min_dp.max(max_dp);
    let base = raw_dp.clamp(lo, hi);
    if step_dp <= 1 {
        return base;
    }
    let rounded = ((base as f32 / step_dp as f32) + 0.5).floor() as i32 * step_dp;
    rounded.clamp(lo, hi)
}

/// Baseline balanced JVM heap recommendation (MiB) from device total RAM.
#[inline]
fn base_recommended_ram_mb(total_ram_mb: i32) -> i32 {
    if total_ram_mb >= 12_000 {
        4096
    } else if total_ram_mb >= 8_000 {
        3072
    } else if total_ram_mb >= 6_000 {
        2560
    } else if total_ram_mb >= 4_000 {
        2048
    } else if total_ram_mb >= 3_000 {
        1280
    } else if total_ram_mb >= 2_500 {
        1024
    } else {
        768
    }
}

/// Computes preset-specific JVM max heap (`-Xmx`, MiB) aligned to 128 MiB boundaries.
#[inline]
pub fn jvm_recommended_ram_mb(preset_code: i32, total_device_ram_mb: i32) -> i32 {
    let max_cap = (((total_device_ram_mb as f32) * 0.6) as i32).max(1024);
    let balanced = base_recommended_ram_mb(total_device_ram_mb);
    let raw = match preset_code {
        JVM_PRESET_LOW_END => balanced.min(1536),
        JVM_PRESET_HIGH_PERFORMANCE => balanced.max(((total_device_ram_mb as f32) * 0.45) as i32).min(4096).max(balanced),
        _ => balanced,
    };
    ((raw / 128) * 128).clamp(1024, max_cap)
}

/// Computes auto initial JVM heap (`-Xms`, MiB) honoring the legacy threshold (`<= 256` -> match max).
#[inline]
pub fn jvm_auto_initial_heap_mb(
    requested_init_mb: i32,
    max_mb: i32,
    legacy_threshold_mb: i32,
) -> i32 {
    let safe_max = max_mb.max(128);
    if requested_init_mb <= legacy_threshold_mb {
        safe_max
    } else {
        requested_init_mb.min(safe_max)
    }
}

/// Scores JVM heap allocation safety in `0..=100` (`>= 75` safe, `45..74` elevated, `< 45` critical).
#[inline]
pub fn jvm_heap_safety_score(ram_mb: i32, max_alloc_mb: i32, total_ram_mb: i32) -> i32 {
    let total = total_ram_mb.max(1024) as f32;
    let alloc = max_alloc_mb.max(512) as f32;
    let used = ram_mb.max(0) as f32;
    let ratio_total = (used / total).clamp(0.0, 1.0);
    let ratio_alloc = (used / alloc).clamp(0.0, 1.0);

    let mut score = 100.0;
    if ratio_total > 0.35 {
        score -= (ratio_total - 0.35) * 110.0;
    }
    if ratio_alloc > 0.78 {
        score -= (ratio_alloc - 0.78) * 150.0;
    }
    (score + 0.5).clamp(0.0, 100.0) as i32
}

/// Classifies crash exit status/signals into `CRASH_SOURCE_*` constants.
#[inline]
pub fn classify_crash_source(
    is_launcher_crash: bool,
    is_signal: bool,
    exit_code: i32,
    has_oom_marker: bool,
) -> i32 {
    if is_launcher_crash {
        return CRASH_SOURCE_LAUNCHER;
    }
    if exit_code == 137 || (is_signal && exit_code == 9) || has_oom_marker {
        return CRASH_SOURCE_MEMORY;
    }
    if exit_code == 134
        || exit_code == 139
        || (is_signal && matches!(exit_code, 4 | 6 | 7 | 8 | 11))
    {
        return CRASH_SOURCE_GRAPHICS;
    }
    if !is_signal && exit_code == 1 {
        return CRASH_SOURCE_GAME_OR_MODS;
    }
    CRASH_SOURCE_UNKNOWN
}

/// Single source of truth for sanitizing numeric Horizon/Rust engine settings.
#[inline]
pub fn sanitize_rust_setting_range(kind: i32, raw_value: i32) -> i32 {
    match kind {
        RUST_SETTING_RENDER_SCALE => raw_value.clamp(25, 100),
        RUST_SETTING_WORKER_LIMIT => raw_value.clamp(0, 64),
        RUST_SETTING_CACHE_BUDGET_MIB => raw_value.clamp(0, 1024),
        RUST_SETTING_DISPLAY_HZ => match raw_value {
            0 | 30 | 60 | 90 | 120 | 144 | 165 => raw_value,
            _ => 0,
        },
        RUST_SETTING_UI_SCALE_PERCENT => match raw_value {
            85 | 100 | 115 | 130 => raw_value,
            _ => 100,
        },
        _ => raw_value,
    }
}

// ---------------------------------------------------------------------------
// C ABI exports (usable by native Horizon code or FFI tests)
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "C" fn novacraft_mem_version() -> i32 {
    MEM_ENGINE_VERSION
}

#[no_mangle]
pub extern "C" fn novacraft_mem_recommended_cache_mib(
    total_mb: i32,
    avail_mb: i32,
    threshold_mb: i32,
    saver_enabled: u8,
) -> i32 {
    recommended_cache_budget_mib(total_mb, avail_mb, threshold_mb, saver_enabled != 0)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_pressure_percent(total_mb: i32, avail_mb: i32) -> i32 {
    compute_pressure_percent(total_mb, avail_mb)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_should_trim(
    avail_mb: i32,
    threshold_mb: i32,
    trim_level: i32,
    low_memory: u8,
    saver_enabled: u8,
) -> u8 {
    if should_trim(
        avail_mb,
        threshold_mb,
        trim_level,
        low_memory != 0,
        saver_enabled != 0,
    ) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "C" fn novacraft_mem_cap_log_count(current_size: i32, max_cap: i32) -> i32 {
    cap_log_count(current_size, max_cap)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_evaluate_trim_action(
    before_mb: i32,
    after_mb: i32,
    level: i32,
    gc_on_critical: u8,
) -> i32 {
    evaluate_trim_action(before_mb, after_mb, level, gc_on_critical != 0)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_clamp_progress_percent(
    stage_index: i32,
    stage_count: i32,
    elapsed_sec: i32,
) -> i32 {
    clamp_progress_percent(stage_index, stage_count, elapsed_sec)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_java_max_heap_mb(
    requested_mb: i32,
    avail_mb: i32,
    total_mb: i32,
    is_64bit: u8,
) -> i32 {
    recommended_java_max_heap_mb(requested_mb, avail_mb, total_mb, is_64bit != 0)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_java_init_heap_mb(
    max_heap_mb: i32,
    current_init_mb: i32,
    avail_mb: i32,
    is_java8: u8,
    fast_boot: u8,
) -> i32 {
    recommended_java_initial_heap_mb(
        max_heap_mb,
        current_init_mb,
        avail_mb,
        is_java8 != 0,
        fast_boot != 0,
    )
}

#[no_mangle]
pub extern "C" fn novacraft_mem_should_skip_wait_gc(
    avail_mb: i32,
    threshold_mb: i32,
    elapsed_since_gc_ms: i64,
    cooldown_ms: i64,
    skip_sync_gc: u8,
) -> u8 {
    if should_skip_wait_gc(
        avail_mb,
        threshold_mb,
        elapsed_since_gc_ms,
        cooldown_ms,
        skip_sync_gc != 0,
    ) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "C" fn novacraft_mem_download_concurrency(
    base_max: i32,
    avail_mb: i32,
    total_mb: i32,
    is_mod_api: u8,
    saver_enabled: u8,
) -> i32 {
    recommended_download_concurrency(
        base_max,
        avail_mb,
        total_mb,
        is_mod_api != 0,
        saver_enabled != 0,
    )
}

#[no_mangle]
pub extern "C" fn novacraft_mem_buffer_bytes(
    avail_mb: i32,
    total_mb: i32,
    expected_size_kb: i32,
    saver_enabled: u8,
) -> i32 {
    recommended_buffer_bytes(avail_mb, total_mb, expected_size_kb, saver_enabled != 0)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_retry_backoff_ms(
    attempt: i32,
    http_code: i32,
    retry_after_sec: i32,
) -> i32 {
    compute_retry_backoff_ms(attempt, http_code, retry_after_sec)
}

#[no_mangle]
pub extern "C" fn novacraft_mem_should_emit_progress(
    elapsed_ms: i64,
    current: i32,
    total: i32,
) -> u8 {
    if should_emit_progress(elapsed_ms, current, total) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "C" fn novacraft_ctrl_deadzone_milli(base_milli: i32, deadzone_scale_pct: i32) -> i32 {
    compute_deadzone_milli(base_milli, deadzone_scale_pct)
}

#[no_mangle]
pub extern "C" fn novacraft_ctrl_stick_curve_milli(mag_milli: i32, deadzone_milli: i32) -> i32 {
    compute_stick_curve_milli(mag_milli, deadzone_milli)
}

#[no_mangle]
pub extern "C" fn novacraft_ctrl_snap_grid_milli(
    raw_milli: i32,
    step_milli: i32,
    min_milli: i32,
    max_milli: i32,
) -> i32 {
    snap_grid_milli(raw_milli, step_milli, min_milli, max_milli)
}

#[no_mangle]
pub extern "C" fn novacraft_ctrl_snap_size_dp(
    raw_dp: i32,
    step_dp: i32,
    min_dp: i32,
    max_dp: i32,
) -> i32 {
    snap_size_dp(raw_dp, step_dp, min_dp, max_dp)
}

#[no_mangle]
pub extern "C" fn novacraft_jvm_recommended_ram_mb(preset_code: i32, total_device_ram_mb: i32) -> i32 {
    jvm_recommended_ram_mb(preset_code, total_device_ram_mb)
}

#[no_mangle]
pub extern "C" fn novacraft_jvm_auto_initial_heap_mb(
    requested_init_mb: i32,
    max_mb: i32,
    legacy_threshold_mb: i32,
) -> i32 {
    jvm_auto_initial_heap_mb(requested_init_mb, max_mb, legacy_threshold_mb)
}

#[no_mangle]
pub extern "C" fn novacraft_jvm_heap_safety_score(
    ram_mb: i32,
    max_alloc_mb: i32,
    total_ram_mb: i32,
) -> i32 {
    jvm_heap_safety_score(ram_mb, max_alloc_mb, total_ram_mb)
}

#[no_mangle]
pub extern "C" fn novacraft_diag_classify_crash_source(
    is_launcher_crash: u8,
    is_signal: u8,
    exit_code: i32,
    has_oom_marker: u8,
) -> i32 {
    classify_crash_source(
        is_launcher_crash != 0,
        is_signal != 0,
        exit_code,
        has_oom_marker != 0,
    )
}

#[no_mangle]
pub extern "C" fn novacraft_rust_sanitize_setting(kind: i32, raw_value: i32) -> i32 {
    sanitize_rust_setting_range(kind, raw_value)
}

// ---------------------------------------------------------------------------
// JNI exports for com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeVersion(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    MEM_ENGINE_VERSION
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeRecommendedCacheBudgetMib(
    _env: *mut c_void,
    _class: *mut c_void,
    total_mb: i32,
    avail_mb: i32,
    threshold_mb: i32,
    saver_enabled: u8,
) -> i32 {
    recommended_cache_budget_mib(total_mb, avail_mb, threshold_mb, saver_enabled != 0)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeComputePressurePercent(
    _env: *mut c_void,
    _class: *mut c_void,
    total_mb: i32,
    avail_mb: i32,
) -> i32 {
    compute_pressure_percent(total_mb, avail_mb)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeShouldTrim(
    _env: *mut c_void,
    _class: *mut c_void,
    avail_mb: i32,
    threshold_mb: i32,
    trim_level: i32,
    low_memory: u8,
    saver_enabled: u8,
) -> u8 {
    if should_trim(
        avail_mb,
        threshold_mb,
        trim_level,
        low_memory != 0,
        saver_enabled != 0,
    ) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeCapLogCount(
    _env: *mut c_void,
    _class: *mut c_void,
    current_size: i32,
    max_cap: i32,
) -> i32 {
    cap_log_count(current_size, max_cap)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeEvaluateTrimAction(
    _env: *mut c_void,
    _class: *mut c_void,
    before_mb: i32,
    after_mb: i32,
    level: i32,
    gc_on_critical: u8,
) -> i32 {
    evaluate_trim_action(before_mb, after_mb, level, gc_on_critical != 0)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeClampProgressPercent(
    _env: *mut c_void,
    _class: *mut c_void,
    stage_index: i32,
    stage_count: i32,
    elapsed_sec: i32,
) -> i32 {
    clamp_progress_percent(stage_index, stage_count, elapsed_sec)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeRecommendedJavaMaxHeapMb(
    _env: *mut c_void,
    _class: *mut c_void,
    requested_mb: i32,
    avail_mb: i32,
    total_mb: i32,
    is_64bit: u8,
) -> i32 {
    recommended_java_max_heap_mb(requested_mb, avail_mb, total_mb, is_64bit != 0)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeRecommendedJavaInitHeapMb(
    _env: *mut c_void,
    _class: *mut c_void,
    max_heap_mb: i32,
    current_init_mb: i32,
    avail_mb: i32,
    is_java8: u8,
    fast_boot: u8,
) -> i32 {
    recommended_java_initial_heap_mb(
        max_heap_mb,
        current_init_mb,
        avail_mb,
        is_java8 != 0,
        fast_boot != 0,
    )
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeShouldSkipWaitGc(
    _env: *mut c_void,
    _class: *mut c_void,
    avail_mb: i32,
    threshold_mb: i32,
    elapsed_since_gc_ms: i64,
    cooldown_ms: i64,
    skip_sync_gc: u8,
) -> u8 {
    if should_skip_wait_gc(
        avail_mb,
        threshold_mb,
        elapsed_since_gc_ms,
        cooldown_ms,
        skip_sync_gc != 0,
    ) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeRecommendedDownloadConcurrency(
    _env: *mut c_void,
    _class: *mut c_void,
    base_max: i32,
    avail_mb: i32,
    total_mb: i32,
    is_mod_api: u8,
    saver_enabled: u8,
) -> i32 {
    recommended_download_concurrency(
        base_max,
        avail_mb,
        total_mb,
        is_mod_api != 0,
        saver_enabled != 0,
    )
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeRecommendedBufferBytes(
    _env: *mut c_void,
    _class: *mut c_void,
    avail_mb: i32,
    total_mb: i32,
    expected_size_kb: i32,
    saver_enabled: u8,
) -> i32 {
    recommended_buffer_bytes(avail_mb, total_mb, expected_size_kb, saver_enabled != 0)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeComputeRetryBackoffMs(
    _env: *mut c_void,
    _class: *mut c_void,
    attempt: i32,
    http_code: i32,
    retry_after_sec: i32,
) -> i32 {
    compute_retry_backoff_ms(attempt, http_code, retry_after_sec)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeShouldEmitProgress(
    _env: *mut c_void,
    _class: *mut c_void,
    elapsed_ms: i64,
    current: i32,
    total: i32,
) -> u8 {
    if should_emit_progress(elapsed_ms, current, total) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeComputeDeadzoneMilli(
    _env: *mut c_void,
    _class: *mut c_void,
    base_milli: i32,
    deadzone_scale_pct: i32,
) -> i32 {
    compute_deadzone_milli(base_milli, deadzone_scale_pct)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeComputeStickCurveMilli(
    _env: *mut c_void,
    _class: *mut c_void,
    mag_milli: i32,
    deadzone_milli: i32,
) -> i32 {
    compute_stick_curve_milli(mag_milli, deadzone_milli)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeSnapGridMilli(
    _env: *mut c_void,
    _class: *mut c_void,
    raw_milli: i32,
    step_milli: i32,
    min_milli: i32,
    max_milli: i32,
) -> i32 {
    snap_grid_milli(raw_milli, step_milli, min_milli, max_milli)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeSnapSizeDp(
    _env: *mut c_void,
    _class: *mut c_void,
    raw_dp: i32,
    step_dp: i32,
    min_dp: i32,
    max_dp: i32,
) -> i32 {
    snap_size_dp(raw_dp, step_dp, min_dp, max_dp)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeJvmRecommendedRamMb(
    _env: *mut c_void,
    _class: *mut c_void,
    preset_code: i32,
    total_device_ram_mb: i32,
) -> i32 {
    jvm_recommended_ram_mb(preset_code, total_device_ram_mb)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeJvmAutoInitialHeapMb(
    _env: *mut c_void,
    _class: *mut c_void,
    requested_init_mb: i32,
    max_mb: i32,
    legacy_threshold_mb: i32,
) -> i32 {
    jvm_auto_initial_heap_mb(requested_init_mb, max_mb, legacy_threshold_mb)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeJvmHeapSafetyScore(
    _env: *mut c_void,
    _class: *mut c_void,
    ram_mb: i32,
    max_alloc_mb: i32,
    total_ram_mb: i32,
) -> i32 {
    jvm_heap_safety_score(ram_mb, max_alloc_mb, total_ram_mb)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeClassifyCrashSource(
    _env: *mut c_void,
    _class: *mut c_void,
    is_launcher_crash: u8,
    is_signal: u8,
    exit_code: i32,
    has_oom_marker: u8,
) -> i32 {
    classify_crash_source(
        is_launcher_crash != 0,
        is_signal != 0,
        exit_code,
        has_oom_marker != 0,
    )
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeSanitizeRustSettingRange(
    _env: *mut c_void,
    _class: *mut c_void,
    kind: i32,
    raw_value: i32,
) -> i32 {
    sanitize_rust_setting_range(kind, raw_value)
}

// ---------------------------------------------------------------------------
// Gateway Registry v5 (C ABI + zero-unsafe primitive JNI exports)
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "C" fn novacraft_gw_count() -> i32 {
    gateways::count()
}

#[no_mangle]
pub extern "C" fn novacraft_gw_category(id: i32) -> i32 {
    gateways::category(id)
}

#[no_mangle]
pub extern "C" fn novacraft_gw_requires_java(id: i32) -> u8 {
    if gateways::requires_java(id) { 1 } else { 0 }
}

#[no_mangle]
pub extern "C" fn novacraft_gw_url_ptr(id: i32) -> *const u8 {
    gateways::entry(id).map(|e| e.url.as_ptr()).unwrap_or(core::ptr::null())
}

#[no_mangle]
pub extern "C" fn novacraft_gw_url_len(id: i32) -> i32 {
    gateways::url_len(id)
}

#[no_mangle]
pub extern "C" fn novacraft_gw_is_allowed_scheme(
    is_https: u8,
    is_loopback: u8,
    is_xbox_rp: u8,
) -> u8 {
    if gateways::is_allowed_scheme(is_https != 0, is_loopback != 0, is_xbox_rp != 0) {
        1
    } else {
        0
    }
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayCount(
    _env: *mut c_void,
    _class: *mut c_void,
) -> i32 {
    gateways::count()
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayCategory(
    _env: *mut c_void,
    _class: *mut c_void,
    id: i32,
) -> i32 {
    gateways::category(id)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayRequiresJava(
    _env: *mut c_void,
    _class: *mut c_void,
    id: i32,
) -> u8 {
    if gateways::requires_java(id) { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayUrlLen(
    _env: *mut c_void,
    _class: *mut c_void,
    id: i32,
) -> i32 {
    gateways::url_len(id)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayByteAt(
    _env: *mut c_void,
    _class: *mut c_void,
    id: i32,
    index: i32,
) -> i32 {
    gateways::url_byte_at(id, index)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayIsAllowedScheme(
    _env: *mut c_void,
    _class: *mut c_void,
    is_https: u8,
    is_loopback: u8,
    is_xbox_rp: u8,
) -> u8 {
    if gateways::is_allowed_scheme(is_https != 0, is_loopback != 0, is_xbox_rp != 0) {
        1
    } else {
        0
    }
}

// ---------------------------------------------------------------------------
// Gateway Optimization v6 (packed policy, adaptive cooldown, failover chains)
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "C" fn novacraft_gw_pack_policy(id: i32) -> i64 {
    gateways::pack_policy(id)
}

#[no_mangle]
pub extern "C" fn novacraft_gw_cooldown_ms(
    category: i32,
    http_code: i32,
    consecutive_failures: i32,
) -> i32 {
    gateways::cooldown_ms(category, http_code, consecutive_failures)
}

#[no_mangle]
pub extern "C" fn novacraft_gw_failover_len(group: i32) -> i32 {
    gateways::failover_group_len(group)
}

#[no_mangle]
pub extern "C" fn novacraft_gw_failover_id_at(group: i32, index: i32) -> i32 {
    gateways::failover_group_id_at(group, index)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayPackPolicy(
    _env: *mut c_void,
    _class: *mut c_void,
    id: i32,
) -> i64 {
    gateways::pack_policy(id)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayCooldownMs(
    _env: *mut c_void,
    _class: *mut c_void,
    category: i32,
    http_code: i32,
    consecutive_failures: i32,
) -> i32 {
    gateways::cooldown_ms(category, http_code, consecutive_failures)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayFailoverLen(
    _env: *mut c_void,
    _class: *mut c_void,
    group: i32,
) -> i32 {
    gateways::failover_group_len(group)
}

#[no_mangle]
pub extern "system" fn Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_nativeGatewayFailoverIdAt(
    _env: *mut c_void,
    _class: *mut c_void,
    group: i32,
    index: i32,
) -> i32 {
    gateways::failover_group_id_at(group, index)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cache_budget_respects_saver_and_tiers() {
        assert_eq!(recommended_cache_budget_mib(8192, 4096, 768, false), 0);
        assert_eq!(recommended_cache_budget_mib(3000, 1200, 768, true), 128);
        assert_eq!(recommended_cache_budget_mib(8192, 300, 768, true), 128);
        assert_eq!(recommended_cache_budget_mib(4096, 1500, 768, true), 192);
        assert_eq!(recommended_cache_budget_mib(8192, 600, 768, true), 192);
        assert_eq!(recommended_cache_budget_mib(6144, 2500, 768, true), 256);
        assert_eq!(recommended_cache_budget_mib(12288, 6000, 768, true), 384);
    }

    #[test]
    fn pressure_and_log_cap_clamp_safely() {
        assert_eq!(compute_pressure_percent(0, 0), 0);
        assert_eq!(compute_pressure_percent(4000, 1000), 75);
        assert_eq!(compute_pressure_percent(4000, 9999), 0);
        assert_eq!(cap_log_count(100, 48), 48);
        assert_eq!(cap_log_count(10, 48), 10);
        assert_eq!(cap_log_count(-5, 48), 0);
        assert_eq!(cap_log_count(500, 999), 200);
    }

    #[test]
    fn trim_policy_matches_android_levels() {
        assert!(!should_trim(400, 768, 0, true, false));
        assert!(should_trim(400, 768, 0, false, true));
        assert!(should_trim(2048, 768, TRIM_MEMORY_UI_HIDDEN, false, true));
        let critical = evaluate_trim_action(200, 220, TRIM_MEMORY_RUNNING_CRITICAL, true);
        assert_ne!(critical & ACTION_CRITICAL_PRESSURE, 0);
        assert_ne!(critical & ACTION_ALLOW_GC, 0);
        assert_ne!(critical & ACTION_CLEAR_CACHES, 0);
        let bg = evaluate_trim_action(200, 200, TRIM_MEMORY_UI_HIDDEN, true);
        assert_eq!(bg, ACTION_CLEAR_CACHES);
    }

    #[test]
    fn java_fast_boot_heap_and_gc_skip_work() {
        assert_eq!(recommended_java_max_heap_mb(3000, 4000, 6000, false), 1280);
        assert_eq!(recommended_java_max_heap_mb(4096, 1100, 6000, true), 844);
        assert_eq!(recommended_java_initial_heap_mb(2048, 1536, 3000, false, true), 682);
        assert_eq!(recommended_java_initial_heap_mb(2048, 1024, 1500, false, true), 384);
        assert!(should_skip_wait_gc(900, 768, 20_000, 10_000, true));
        assert!(!should_skip_wait_gc(300, 768, 20_000, 10_000, true));
        assert!(should_skip_wait_gc(200, 768, 2_000, 10_000, true));
    }

    #[test]
    fn download_and_mod_tuner_respects_limits() {
        assert_eq!(recommended_download_concurrency(24, 3000, 8000, false, true), 24);
        assert_eq!(recommended_download_concurrency(24, 400, 8000, false, true), 4);
        assert_eq!(recommended_download_concurrency(12, 3000, 8000, true, true), 8);
        assert_eq!(recommended_download_concurrency(6, 700, 6000, true, true), 3);
        assert_eq!(recommended_buffer_bytes(2000, 6000, 32, true), 16 * 1024);
        assert_eq!(recommended_buffer_bytes(2000, 6000, 4096, true), 128 * 1024);
        assert_eq!(recommended_buffer_bytes(400, 6000, 4096, true), 32 * 1024);
        assert_eq!(compute_retry_backoff_ms(1, 404, 0), -1);
        assert_eq!(compute_retry_backoff_ms(1, 429, 4), 4000);
        assert_eq!(compute_retry_backoff_ms(2, 429, 0), 1300);
        assert!(should_emit_progress(0, 1, 100));
        assert!(should_emit_progress(0, 100, 100));
        assert!(!should_emit_progress(20, 50, 100));
        assert!(should_emit_progress(65, 50, 100));
    }

    #[test]
    fn progress_stays_bounded() {
        assert_eq!(clamp_progress_percent(0, 4, 0), 20);
        assert!(clamp_progress_percent(3, 4, 15) <= 96);
        assert!(clamp_progress_percent(-1, 0, -5) >= 8);
    }

    #[test]
    fn controls_math_clamps_and_snaps() {
        assert_eq!(compute_deadzone_milli(150, 100), 150);
        assert_eq!(compute_deadzone_milli(150, 10), 75);
        assert_eq!(compute_deadzone_milli(500, 200), 700);
        assert_eq!(compute_stick_curve_milli(100, 150), 0);
        assert_eq!(compute_stick_curve_milli(1000, 150), 1000);
        assert!(compute_stick_curve_milli(575, 150) > 300);
        assert_eq!(snap_grid_milli(52_400, 5_000, 2_000, 98_000), 50_000);
        assert_eq!(snap_grid_milli(1_000, 5_000, 2_000, 98_000), 2_000);
        assert_eq!(snap_size_dp(51, 4, 26, 156), 52);
        assert_eq!(snap_size_dp(12, 4, 26, 156), 28);
    }

    #[test]
    fn jvm_presets_and_safety_score_work() {
        assert_eq!(jvm_recommended_ram_mb(JVM_PRESET_LOW_END, 8000), 1536);
        assert_eq!(jvm_recommended_ram_mb(JVM_PRESET_BALANCED, 8000), 3072);
        assert_eq!(jvm_recommended_ram_mb(JVM_PRESET_HIGH_PERFORMANCE, 8000), 3584);
        assert_eq!(jvm_auto_initial_heap_mb(256, 2048, 256), 2048);
        assert_eq!(jvm_auto_initial_heap_mb(512, 2048, 256), 512);
        assert!(jvm_heap_safety_score(2048, 4600, 8192) >= 85);
        assert!(jvm_heap_safety_score(4400, 4600, 8192) < 65);
    }

    #[test]
    fn crash_classifier_and_settings_sanitizer_work() {
        assert_eq!(classify_crash_source(true, false, 1, false), CRASH_SOURCE_LAUNCHER);
        assert_eq!(classify_crash_source(false, false, 137, false), CRASH_SOURCE_MEMORY);
        assert_eq!(classify_crash_source(false, false, 1, true), CRASH_SOURCE_MEMORY);
        assert_eq!(classify_crash_source(false, true, 11, false), CRASH_SOURCE_GRAPHICS);
        assert_eq!(classify_crash_source(false, false, 1, false), CRASH_SOURCE_GAME_OR_MODS);
        assert_eq!(classify_crash_source(false, false, 42, false), CRASH_SOURCE_UNKNOWN);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_RENDER_SCALE, 10), 25);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_WORKER_LIMIT, 99), 64);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_CACHE_BUDGET_MIB, 2048), 1024);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_DISPLAY_HZ, 120), 120);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_DISPLAY_HZ, 75), 0);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_UI_SCALE_PERCENT, 115), 115);
        assert_eq!(sanitize_rust_setting_range(RUST_SETTING_UI_SCALE_PERCENT, 99), 100);
    }
}
