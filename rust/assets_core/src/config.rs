//! Pure Rust parsers, sanitizers, and round-trip serializers for APK config files:
//! - `app/src/main/assets/horizon-engine.properties`
//! - `app/src/main/assets/game/options.txt`

use std::collections::BTreeMap;

/// Clamped configuration mirroring `app/build.gradle.kts` & Kotlin `ApkEngineConfig`.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct HorizonAssetsConfig {
    pub source_repo: String,
    pub commit: String,
    pub profile: String,
    pub size_opt: String,
    pub ndk: String,
    pub patch_set: String,
    pub release_repo: String,
    pub rust_memory_saver_enabled: bool,
    pub rust_memory_trim_threshold_mb: i32,
    pub rust_low_end_aggressive_trim: bool,
    pub rust_waiting_screen_enabled: bool,
    pub rust_waiting_log_cap: i32,
    pub rust_waiting_tick_ms: i64,
    pub rust_mem_poll_ms: i64,
    pub rust_java_gc_cooldown_ms: i64,
    pub rust_java_fast_boot: bool,
    pub rust_skip_sync_gc_on_wait: bool,
    pub rust_gc_on_critical_trim: bool,
    pub rust_disable_backdrop_blur_on_wait: bool,
    pub rust_install_max_concurrency: i32,
    pub rust_mod_max_concurrency: i32,
    pub rust_download_max_retries: i32,
    pub unified_ui_style: String,
}

impl Default for HorizonAssetsConfig {
    fn default() -> Self {
        Self {
            source_repo: String::new(),
            commit: String::new(),
            profile: "release".to_string(),
            size_opt: "s".to_string(),
            ndk: "28.2.13676358".to_string(),
            patch_set: "amber3".to_string(),
            release_repo: String::new(),
            rust_memory_saver_enabled: true,
            rust_memory_trim_threshold_mb: 1024,
            rust_low_end_aggressive_trim: true,
            rust_waiting_screen_enabled: true,
            rust_waiting_log_cap: 24,
            rust_waiting_tick_ms: 350,
            rust_mem_poll_ms: 1500,
            rust_java_gc_cooldown_ms: 6000,
            rust_java_fast_boot: true,
            rust_skip_sync_gc_on_wait: true,
            rust_gc_on_critical_trim: true,
            rust_disable_backdrop_blur_on_wait: true,
            rust_install_max_concurrency: 16,
            rust_mod_max_concurrency: 4,
            rust_download_max_retries: 4,
            unified_ui_style: "default".to_string(),
        }
    }
}

#[inline]
pub fn clamp_trim_mb(value: i32) -> i32 {
    value.clamp(256, 4096)
}

#[inline]
fn parse_bool(raw: Option<&String>, default: bool) -> bool {
    match raw.map(|s| s.trim().to_ascii_lowercase()) {
        Some(ref s) if s == "true" || s == "1" || s == "yes" => true,
        Some(ref s) if s == "false" || s == "0" || s == "no" => false,
        _ => default,
    }
}

#[inline]
fn parse_i32(raw: Option<&String>, default: i32, min_v: i32, max_v: i32) -> i32 {
    raw.and_then(|s| s.trim().parse::<i32>().ok())
        .map(|v| v.clamp(min_v, max_v))
        .unwrap_or(default)
}

#[inline]
fn parse_i64(raw: Option<&String>, default: i64, min_v: i64, max_v: i64) -> i64 {
    raw.and_then(|s| s.trim().parse::<i64>().ok())
        .map(|v| v.clamp(min_v, max_v))
        .unwrap_or(default)
}

/// Check if a string is a valid 40-character lowercase/uppercase hex Git commit SHA.
pub fn is_valid_commit_sha(commit: &str) -> bool {
    let trimmed = commit.trim();
    trimmed.len() == 40 && trimmed.bytes().all(|b| b.is_ascii_hexdigit())
}

impl HorizonAssetsConfig {
    /// Parse `horizon-engine.properties` content into a sanitized config struct.
    pub fn parse(input: &str) -> Self {
        let mut map = BTreeMap::new();
        for raw_line in input.lines() {
            let line = raw_line.trim_end_matches('\r').trim();
            if line.is_empty() || line.starts_with('#') || line.starts_with('!') {
                continue;
            }
            if let Some((k, v)) = line.split_once('=') {
                map.insert(k.trim().to_string(), v.trim().to_string());
            }
        }

        let def = Self::default();
        let profile = match map.get("profile").map(|s| s.to_ascii_lowercase()) {
            Some(ref p) if p == "fast" => "fast".to_string(),
            _ => "release".to_string(),
        };
        let size_opt = match map.get("size_opt").map(|s| s.to_ascii_lowercase()) {
            Some(ref s) if s == "z" => "z".to_string(),
            Some(ref s) if s == "off" => "off".to_string(),
            _ => "s".to_string(),
        };
        let unified_ui_style = match map.get("unified_ui_style").map(|s| s.to_ascii_lowercase()) {
            Some(ref s) if s == "liquid" || s == "simple" => s.clone(),
            _ => "default".to_string(),
        };

        Self {
            source_repo: map.get("source_repo").cloned().unwrap_or(def.source_repo),
            commit: map
                .get("commit")
                .map(|s| s.to_ascii_lowercase())
                .unwrap_or(def.commit),
            profile,
            size_opt,
            ndk: map
                .get("ndk")
                .filter(|s| !s.is_empty())
                .cloned()
                .unwrap_or(def.ndk),
            patch_set: map.get("patch_set").cloned().unwrap_or(def.patch_set),
            release_repo: map.get("release_repo").cloned().unwrap_or(def.release_repo),
            rust_memory_saver_enabled: parse_bool(
                map.get("rust_memory_saver_enabled"),
                def.rust_memory_saver_enabled,
            ),
            rust_memory_trim_threshold_mb: parse_i32(
                map.get("rust_memory_trim_threshold_mb"),
                def.rust_memory_trim_threshold_mb,
                256,
                4096,
            ),
            rust_low_end_aggressive_trim: parse_bool(
                map.get("rust_low_end_aggressive_trim"),
                def.rust_low_end_aggressive_trim,
            ),
            rust_waiting_screen_enabled: parse_bool(
                map.get("rust_waiting_screen_enabled"),
                def.rust_waiting_screen_enabled,
            ),
            rust_waiting_log_cap: parse_i32(
                map.get("rust_waiting_log_cap"),
                def.rust_waiting_log_cap,
                12,
                200,
            ),
            rust_waiting_tick_ms: parse_i64(
                map.get("rust_waiting_tick_ms"),
                def.rust_waiting_tick_ms,
                160,
                2000,
            ),
            rust_mem_poll_ms: parse_i64(
                map.get("rust_mem_poll_ms"),
                def.rust_mem_poll_ms,
                1000,
                10000,
            ),
            rust_java_gc_cooldown_ms: parse_i64(
                map.get("rust_java_gc_cooldown_ms"),
                def.rust_java_gc_cooldown_ms,
                3000,
                60000,
            ),
            rust_java_fast_boot: parse_bool(
                map.get("rust_java_fast_boot"),
                def.rust_java_fast_boot,
            ),
            rust_skip_sync_gc_on_wait: parse_bool(
                map.get("rust_skip_sync_gc_on_wait"),
                def.rust_skip_sync_gc_on_wait,
            ),
            rust_gc_on_critical_trim: parse_bool(
                map.get("rust_gc_on_critical_trim"),
                def.rust_gc_on_critical_trim,
            ),
            rust_disable_backdrop_blur_on_wait: parse_bool(
                map.get("rust_disable_backdrop_blur_on_wait"),
                def.rust_disable_backdrop_blur_on_wait,
            ),
            rust_install_max_concurrency: parse_i32(
                map.get("rust_install_max_concurrency"),
                def.rust_install_max_concurrency,
                4,
                32,
            ),
            rust_mod_max_concurrency: parse_i32(
                map.get("rust_mod_max_concurrency"),
                def.rust_mod_max_concurrency,
                2,
                10,
            ),
            rust_download_max_retries: parse_i32(
                map.get("rust_download_max_retries"),
                def.rust_download_max_retries,
                1,
                6,
            ),
            unified_ui_style,
        }
    }

    /// Returns `true` when source repo + commit SHA are both valid for a source rebuild.
    pub fn can_build_from_source(&self) -> bool {
        self.source_repo.starts_with("https://") && is_valid_commit_sha(&self.commit)
    }

    /// Serialize back to canonical `horizon-engine.properties` format.
    pub fn to_properties(&self) -> String {
        format!(
            "source_repo={}\ncommit={}\nprofile={}\nsize_opt={}\nndk={}\npatch_set={}\nrelease_repo={}\n\
rust_memory_saver_enabled={}\nrust_memory_trim_threshold_mb={}\nrust_low_end_aggressive_trim={}\n\
rust_waiting_screen_enabled={}\nrust_waiting_log_cap={}\nrust_waiting_tick_ms={}\n\
rust_mem_poll_ms={}\nrust_java_gc_cooldown_ms={}\nrust_java_fast_boot={}\n\
rust_skip_sync_gc_on_wait={}\nrust_gc_on_critical_trim={}\nrust_disable_backdrop_blur_on_wait={}\n\
rust_install_max_concurrency={}\nrust_mod_max_concurrency={}\nrust_download_max_retries={}\n\
unified_ui_style={}\n",
            self.source_repo,
            self.commit,
            self.profile,
            self.size_opt,
            self.ndk,
            self.patch_set,
            self.release_repo,
            self.rust_memory_saver_enabled,
            self.rust_memory_trim_threshold_mb,
            self.rust_low_end_aggressive_trim,
            self.rust_waiting_screen_enabled,
            self.rust_waiting_log_cap,
            self.rust_waiting_tick_ms,
            self.rust_mem_poll_ms,
            self.rust_java_gc_cooldown_ms,
            self.rust_java_fast_boot,
            self.rust_skip_sync_gc_on_wait,
            self.rust_gc_on_critical_trim,
            self.rust_disable_backdrop_blur_on_wait,
            self.rust_install_max_concurrency,
            self.rust_mod_max_concurrency,
            self.rust_download_max_retries,
            self.unified_ui_style,
        )
    }
}

/// Pure Rust parser & serializer for Minecraft `assets/game/options.txt`.
#[derive(Debug, Clone, Default, PartialEq, Eq)]
pub struct MinecraftOptions {
    entries: BTreeMap<String, String>,
}

impl MinecraftOptions {
    /// Parse `key:value` lines from `options.txt` while preserving unknown keys.
    pub fn parse(input: &str) -> Self {
        let mut entries = BTreeMap::new();
        for raw_line in input.lines() {
            let line = raw_line.trim_end_matches('\r').trim();
            if line.is_empty() {
                continue;
            }
            if let Some((k, v)) = line.split_once(':') {
                entries.insert(k.trim().to_string(), v.trim().to_string());
            }
        }
        Self { entries }
    }

    pub fn get(&self, key: &str) -> Option<&str> {
        self.entries.get(key).map(|s| s.as_str())
    }

    pub fn set(&mut self, key: impl Into<String>, value: impl Into<String>) {
        self.entries.insert(key.into(), value.into());
    }

    /// Apply conservative low-memory mobile defaults matching `app/src/main/assets/game/options.txt`.
    pub fn apply_mobile_baseline(&mut self) {
        self.entries
            .entry("renderDistance".to_string())
            .or_insert_with(|| "2".to_string());
        self.entries
            .entry("simulationDistance".to_string())
            .or_insert_with(|| "2".to_string());
        self.entries
            .entry("maxFps".to_string())
            .or_insert_with(|| "260".to_string());
        self.entries
            .entry("enableVsync".to_string())
            .or_insert_with(|| "false".to_string());
        self.entries
            .entry("entityShadows".to_string())
            .or_insert_with(|| "false".to_string());
        self.entries
            .entry("mipmapLevels".to_string())
            .or_insert_with(|| "0".to_string());
    }

    pub fn serialize(&self) -> String {
        let mut out = String::new();
        for (k, v) in &self.entries {
            out.push_str(k);
            out.push(':');
            out.push_str(v);
            out.push('\n');
        }
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn horizon_config_clamps_and_roundtrips() {
        let cfg = HorizonAssetsConfig::parse(
            "profile=FAST\nsize_opt=z\nrust_memory_trim_threshold_mb=99999\n\
             commit=68a2c4dd1b9a9e511ad3758a79ab772b6f9e5b29\n",
        );
        assert_eq!(cfg.profile, "fast");
        assert_eq!(cfg.size_opt, "z");
        assert_eq!(cfg.rust_memory_trim_threshold_mb, 4096);
        assert!(!cfg.can_build_from_source());

        let reparsed = HorizonAssetsConfig::parse(&cfg.to_properties());
        assert_eq!(cfg, reparsed);
    }

    #[test]
    fn minecraft_options_roundtrips_real_keys() {
        let mut opts = MinecraftOptions::parse("renderDistance:2\nmaxFps:260\nenableVsync:false\n");
        assert_eq!(opts.get("renderDistance"), Some("2"));
        opts.set("ao", "0");
        let ser = opts.serialize();
        assert!(ser.contains("ao:0\n"));
        assert!(ser.contains("maxFps:260\n"));
    }
}
