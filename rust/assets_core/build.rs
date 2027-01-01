use std::collections::BTreeMap;
use std::env;
use std::fs;
use std::path::{Path, PathBuf};

fn parse_props(text: &str, out: &mut BTreeMap<String, String>) {
    for raw in text.lines() {
        let line = raw.trim_end_matches('\r').trim();
        if line.is_empty() || line.starts_with('#') || line.starts_with('!') {
            continue;
        }
        if let Some((k, v)) = line.split_once('=') {
            let key = k.trim();
            let val = v.trim();
            if !key.is_empty() {
                out.insert(key.to_string(), val.to_string());
            }
        }
    }
}

fn env_or_prop<'a>(
    env_keys: &[&str],
    prop_key: &str,
    props: &'a BTreeMap<String, String>,
    default: &'a str,
) -> String {
    for ek in env_keys {
        if let Ok(v) = env::var(ek) {
            let trimmed = v.trim();
            if !trimmed.is_empty() {
                return trimmed.to_string();
            }
        }
    }
    props
        .get(prop_key)
        .map(|s| s.trim())
        .filter(|s| !s.is_empty())
        .unwrap_or(default)
        .to_string()
}

fn parse_bool(raw: &str, default: bool) -> bool {
    match raw.trim().to_ascii_lowercase().as_str() {
        "true" | "1" | "yes" | "on" => true,
        "false" | "0" | "no" | "off" => false,
        _ => default,
    }
}

fn parse_i32(raw: &str, default: i32, min_v: i32, max_v: i32) -> i32 {
    raw.trim()
        .parse::<i32>()
        .map(|v| v.clamp(min_v, max_v))
        .unwrap_or(default)
}

fn sanitize_str(raw: &str, max_len: usize) -> String {
    raw.chars()
        .filter(|c| *c != '\\' && *c != '"' && *c != '\n' && *c != '\r')
        .take(max_len)
        .collect()
}

fn is_valid_commit_sha(commit: &str) -> bool {
    let t = commit.trim();
    t.len() == 40 && t.bytes().all(|b| b.is_ascii_hexdigit())
}

fn main() {
    let manifest_dir = PathBuf::from(env::var("CARGO_MANIFEST_DIR").unwrap_or_else(|_| ".".into()));
    let repo_root = manifest_dir
        .parent()
        .and_then(Path::parent)
        .unwrap_or(&manifest_dir)
        .to_path_buf();

    let root_cfg = repo_root.join("horizon-engine.properties");
    let apk_cfg = repo_root.join("app/src/main/assets/horizon-engine.properties");
    let explicit_cfg = env::var("NOVACRAFT_CONFIG_FILE")
        .ok()
        .map(|s| s.trim().to_string())
        .filter(|s| !s.is_empty())
        .map(PathBuf::from);

    let mut props = BTreeMap::new();
    let mut cfg_source = "defaults".to_string();

    if root_cfg.is_file() {
        println!("cargo:rerun-if-changed={}", root_cfg.display());
        if let Ok(text) = fs::read_to_string(&root_cfg) {
            parse_props(&text, &mut props);
            cfg_source = "horizon-engine.properties".to_string();
        }
    }
    if apk_cfg.is_file() {
        println!("cargo:rerun-if-changed={}", apk_cfg.display());
        if let Ok(text) = fs::read_to_string(&apk_cfg) {
            parse_props(&text, &mut props);
            cfg_source = "app/src/main/assets/horizon-engine.properties".to_string();
        }
    }
    if let Some(ref custom) = explicit_cfg {
        if custom.is_file() {
            println!("cargo:rerun-if-changed={}", custom.display());
            if let Ok(text) = fs::read_to_string(custom) {
                parse_props(&text, &mut props);
                cfg_source = custom
                    .file_name()
                    .and_then(|n| n.to_str())
                    .unwrap_or("custom.properties")
                    .to_string();
            }
        }
    }

    for var in [
        "NOVACRAFT_CONFIG_FILE",
        "NOVACRAFT_GITHUB_REPO",
        "NOVACRAFT_GITHUB_SHA",
        "GITHUB_REPOSITORY",
        "GITHUB_SHA",
        "HORIZON_ENGINE_SOURCE_REPO",
        "HORIZON_ENGINE_COMMIT",
        "HORIZON_ENGINE_PROFILE",
        "HORIZON_ENGINE_SIZE_OPT",
        "HORIZON_ENGINE_PATCH_SET",
        "NOVACRAFT_RUST_MEM_SAVER",
        "NOVACRAFT_RUST_TRIM_MB",
        "NOVACRAFT_RUST_AGGRESSIVE_TRIM",
        "NOVACRAFT_RUST_WAIT_UI",
        "NOVACRAFT_RUST_WAIT_LOG_CAP",
        "NOVACRAFT_RUST_WAIT_TICK_MS",
        "NOVACRAFT_RUST_MEM_POLL_MS",
        "NOVACRAFT_RUST_GC_COOLDOWN_MS",
        "NOVACRAFT_RUST_JAVA_FAST_BOOT",
        "NOVACRAFT_RUST_SKIP_SYNC_GC",
        "NOVACRAFT_RUST_GC_CRITICAL",
        "NOVACRAFT_RUST_NO_BLUR_WAIT",
        "NOVACRAFT_RUST_INSTALL_CONC",
        "NOVACRAFT_RUST_MOD_CONC",
        "NOVACRAFT_RUST_DL_RETRIES",
        "NOVACRAFT_UNIFIED_UI_STYLE",
    ] {
        println!("cargo:rerun-if-env-changed={var}");
    }

    let source_repo = sanitize_str(
        &env_or_prop(&["HORIZON_ENGINE_SOURCE_REPO"], "source_repo", &props, ""),
        160,
    );
    let commit = sanitize_str(
        &env_or_prop(&["HORIZON_ENGINE_COMMIT"], "commit", &props, "").to_ascii_lowercase(),
        40,
    );
    let profile_raw = env_or_prop(&["HORIZON_ENGINE_PROFILE"], "profile", &props, "release")
        .to_ascii_lowercase();
    let profile = if profile_raw == "fast" {
        "fast"
    } else {
        "release"
    };
    let profile_code = if profile == "fast" { 1 } else { 0 };

    let size_opt_raw = env_or_prop(&["HORIZON_ENGINE_SIZE_OPT"], "size_opt", &props, "s")
        .to_ascii_lowercase();
    let (size_opt, size_opt_code) = match size_opt_raw.as_str() {
        "z" => ("z", 1),
        "off" => ("off", 2),
        _ => ("s", 0),
    };

    let patch_set = sanitize_str(
        &env_or_prop(&["HORIZON_ENGINE_PATCH_SET"], "patch_set", &props, "amber3"),
        32,
    );
    let ndk = sanitize_str(
        &env_or_prop(&["NOVACRAFT_NDK_VERSION"], "ndk", &props, "28.2.13676358"),
        32,
    );
    let ui_raw = env_or_prop(&["NOVACRAFT_UNIFIED_UI_STYLE"], "unified_ui_style", &props, "default")
        .to_ascii_lowercase();
    let (ui_style, ui_style_code) = match ui_raw.as_str() {
        "liquid" => ("liquid", 1),
        "simple" => ("simple", 2),
        _ => ("default", 0),
    };

    let mem_saver = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_MEM_SAVER"],
            "rust_memory_saver_enabled",
            &props,
            "true",
        ),
        true,
    );
    let trim_mb = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_TRIM_MB"],
            "rust_memory_trim_threshold_mb",
            &props,
            "1024",
        ),
        1024,
        256,
        4096,
    );
    let aggressive_trim = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_AGGRESSIVE_TRIM"],
            "rust_low_end_aggressive_trim",
            &props,
            "true",
        ),
        true,
    );
    let waiting_ui = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_WAIT_UI"],
            "rust_waiting_screen_enabled",
            &props,
            "true",
        ),
        true,
    );
    let log_cap = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_WAIT_LOG_CAP"],
            "rust_waiting_log_cap",
            &props,
            "24",
        ),
        24,
        12,
        200,
    );
    let wait_tick_ms = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_WAIT_TICK_MS"],
            "rust_waiting_tick_ms",
            &props,
            "350",
        ),
        350,
        160,
        2000,
    );
    let mem_poll_ms = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_MEM_POLL_MS"],
            "rust_mem_poll_ms",
            &props,
            "1500",
        ),
        1500,
        1000,
        10000,
    );
    let gc_cooldown_ms = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_GC_COOLDOWN_MS"],
            "rust_java_gc_cooldown_ms",
            &props,
            "6000",
        ),
        6000,
        3000,
        60000,
    );
    let java_fast_boot = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_JAVA_FAST_BOOT"],
            "rust_java_fast_boot",
            &props,
            "true",
        ),
        true,
    );
    let skip_sync_gc = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_SKIP_SYNC_GC"],
            "rust_skip_sync_gc_on_wait",
            &props,
            "true",
        ),
        true,
    );
    let gc_critical = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_GC_CRITICAL"],
            "rust_gc_on_critical_trim",
            &props,
            "true",
        ),
        true,
    );
    let disable_blur_wait = parse_bool(
        &env_or_prop(
            &["NOVACRAFT_RUST_NO_BLUR_WAIT"],
            "rust_disable_backdrop_blur_on_wait",
            &props,
            "true",
        ),
        true,
    );
    let install_conc = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_INSTALL_CONC"],
            "rust_install_max_concurrency",
            &props,
            "16",
        ),
        16,
        4,
        32,
    );
    let mod_conc = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_MOD_CONC"],
            "rust_mod_max_concurrency",
            &props,
            "4",
        ),
        4,
        2,
        10,
    );
    let dl_retries = parse_i32(
        &env_or_prop(
            &["NOVACRAFT_RUST_DL_RETRIES"],
            "rust_download_max_retries",
            &props,
            "4",
        ),
        4,
        1,
        6,
    );

    let github_repo = sanitize_str(
        &env_or_prop(
            &["NOVACRAFT_GITHUB_REPO", "GITHUB_REPOSITORY"],
            "release_repo",
            &props,
            "",
        ),
        120,
    );
    let github_sha = sanitize_str(
        &env_or_prop(&["NOVACRAFT_GITHUB_SHA", "GITHUB_SHA"], "commit", &props, "")
            .to_ascii_lowercase(),
        40,
    );
    let github_connected = !github_repo.is_empty()
        || (source_repo.starts_with("https://") && is_valid_commit_sha(&commit));

    let out_dir = PathBuf::from(env::var("OUT_DIR").expect("OUT_DIR missing"));
    let generated = format!(
        r#"// Auto-generated by rust/assets_core/build.rs — do not edit manually.
pub const EMB_CONFIG_SOURCE: &str = "{cfg_source}";
pub const EMB_SOURCE_REPO: &str = "{source_repo}";
pub const EMB_COMMIT: &str = "{commit}";
pub const EMB_PROFILE: &str = "{profile}";
pub const EMB_PROFILE_CODE: i32 = {profile_code};
pub const EMB_SIZE_OPT: &str = "{size_opt}";
pub const EMB_SIZE_OPT_CODE: i32 = {size_opt_code};
pub const EMB_PATCH_SET: &str = "{patch_set}";
pub const EMB_NDK: &str = "{ndk}";
pub const EMB_UNIFIED_UI_STYLE: &str = "{ui_style}";
pub const EMB_UNIFIED_UI_STYLE_CODE: i32 = {ui_style_code};
pub const EMB_RUST_MEMORY_SAVER_ENABLED: bool = {mem_saver};
pub const EMB_RUST_MEMORY_TRIM_THRESHOLD_MB: i32 = {trim_mb};
pub const EMB_RUST_LOW_END_AGGRESSIVE_TRIM: bool = {aggressive_trim};
pub const EMB_RUST_WAITING_SCREEN_ENABLED: bool = {waiting_ui};
pub const EMB_RUST_WAITING_LOG_CAP: i32 = {log_cap};
pub const EMB_RUST_WAITING_TICK_MS: i32 = {wait_tick_ms};
pub const EMB_RUST_MEM_POLL_MS: i32 = {mem_poll_ms};
pub const EMB_RUST_JAVA_GC_COOLDOWN_MS: i32 = {gc_cooldown_ms};
pub const EMB_RUST_JAVA_FAST_BOOT: bool = {java_fast_boot};
pub const EMB_RUST_SKIP_SYNC_GC_ON_WAIT: bool = {skip_sync_gc};
pub const EMB_RUST_GC_ON_CRITICAL_TRIM: bool = {gc_critical};
pub const EMB_RUST_DISABLE_BACKDROP_BLUR_ON_WAIT: bool = {disable_blur_wait};
pub const EMB_RUST_INSTALL_MAX_CONCURRENCY: i32 = {install_conc};
pub const EMB_RUST_MOD_MAX_CONCURRENCY: i32 = {mod_conc};
pub const EMB_RUST_DOWNLOAD_MAX_RETRIES: i32 = {dl_retries};
pub const EMB_GITHUB_REPO: &str = "{github_repo}";
pub const EMB_GITHUB_SHA: &str = "{github_sha}";
pub const EMB_GITHUB_CONNECTED: bool = {github_connected};
"#,
        cfg_source = sanitize_str(&cfg_source, 64),
    );
    fs::write(out_dir.join("embedded_config.rs"), generated)
        .expect("failed to write embedded_config.rs");
}
