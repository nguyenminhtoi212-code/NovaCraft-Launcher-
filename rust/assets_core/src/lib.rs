//! Zero-dependency Rust core mirroring `app/src/main/assets/`.
//!
//! IMPORTANT: Prebuilt Java/JVM bytecode and native ABI artifacts inside `app/src/main/assets/`
//! (`runtimes/jre-*`, `app_runtime/lwjgl/*`, `components/auth_libs/*`, `components/launcher/*`,
//! `engine-data.zip`, `skinview/*`, `steve.png`) are intentionally preserved intact so Minecraft
//! Java, Forge/Fabric loaders, Ely.by auth, and Horizon engine data continue to function.
//!
//! This crate rewrites all **configuration parsing, runtime selection, asset catalog indexing,
//! and checksum verification** logic in pure `std` Rust with safe `extern "C"` JNI bindings for
//! `com.aistudio.novacraft.launcher.core.utils.RustAssetsBridge`.

pub mod config;
pub mod embedded_config {
    include!(concat!(env!("OUT_DIR"), "/embedded_config.rs"));
}
pub mod jni_bridge;
pub mod manifest;
pub mod recovery;
pub mod runtime;
pub mod skinview;

/// ABI version reported to Kotlin (`RustAssetsBridge.nativeVersion()`).
pub const ASSETS_ENGINE_VERSION: i32 = 4;

/// Logical category of an entry under `app/src/main/assets/`.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AssetKind {
    LwjglRuntime,
    AuthAgent,
    LauncherAgent,
    JreRuntime,
    JnaRuntime,
    HorizonData,
    EngineConfig,
    GameOptions,
    SkinViewerWeb,
    DefaultSkinPng,
}

/// Immutable catalog entry describing an asset shipped in `app/src/main/assets/`.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct AssetSpec {
    pub path: &'static str,
    pub kind: AssetKind,
    pub required_for_java: bool,
    pub version_marker: &'static str,
}

/// Real asset inventory grounded 1:1 in `app/src/main/assets/` (version markers verified on disk).
pub const ASSET_CATALOG: &[AssetSpec] = &[
    AssetSpec {
        path: "app_runtime/lwjgl/3.3.3/version",
        kind: AssetKind::LwjglRuntime,
        required_for_java: true,
        version_marker: "71efd60210a0e82bf6a96de8e97ff0fa3aeae2db",
    },
    AssetSpec {
        path: "app_runtime/lwjgl/3.4.1/version",
        kind: AssetKind::LwjglRuntime,
        required_for_java: true,
        version_marker: "b2d161835099869488525419e5c9f8c6a808e321",
    },
    AssetSpec {
        path: "components/auth_libs/version",
        kind: AssetKind::AuthAgent,
        required_for_java: true,
        version_marker: "4",
    },
    AssetSpec {
        path: "components/launcher/version",
        kind: AssetKind::LauncherAgent,
        required_for_java: true,
        version_marker: "2026/09/27 03:30:00",
    },
    AssetSpec {
        path: "runtimes/jna/version",
        kind: AssetKind::JnaRuntime,
        required_for_java: true,
        version_marker: "2",
    },
    AssetSpec {
        path: "runtimes/jre-8/version",
        kind: AssetKind::JreRuntime,
        required_for_java: true,
        version_marker: "1",
    },
    AssetSpec {
        path: "runtimes/jre-17/version",
        kind: AssetKind::JreRuntime,
        required_for_java: true,
        version_marker: "1",
    },
    AssetSpec {
        path: "runtimes/jre-21/version",
        kind: AssetKind::JreRuntime,
        required_for_java: true,
        version_marker: "1",
    },
    AssetSpec {
        path: "runtimes/jre-25/version",
        kind: AssetKind::JreRuntime,
        required_for_java: true,
        version_marker: "7a0266e745d9b4acf400afa189b58e672900f710",
    },
    AssetSpec {
        path: "engine-data.zip",
        kind: AssetKind::HorizonData,
        required_for_java: false,
        version_marker: "zip",
    },
    AssetSpec {
        path: "horizon-engine.properties",
        kind: AssetKind::EngineConfig,
        required_for_java: false,
        version_marker: "properties",
    },
    AssetSpec {
        path: "game/options.txt",
        kind: AssetKind::GameOptions,
        required_for_java: false,
        version_marker: "options-txt",
    },
    AssetSpec {
        path: "skinview/skinview.html",
        kind: AssetKind::SkinViewerWeb,
        required_for_java: false,
        version_marker: "web-3d",
    },
    AssetSpec {
        path: "steve.png",
        kind: AssetKind::DefaultSkinPng,
        required_for_java: false,
        version_marker: "png",
    },
];

/// Fast, deterministic 64-bit FNV-1a digest for lightweight asset verification without external crates.
#[inline]
pub fn fnv1a_64(bytes: &[u8]) -> u64 {
    let mut hash: u64 = 0xcbf2_9ce4_8422_2325;
    for &b in bytes {
        hash ^= b as u64;
        hash = hash.wrapping_mul(0x0100_0000_01b3);
    }
    hash
}

/// Look up an asset specification by its APK-relative path (`app/src/main/assets/<path>`).
pub fn find_asset(rel_path: &str) -> Option<&'static AssetSpec> {
    ASSET_CATALOG.iter().find(|spec| spec.path == rel_path)
}

/// Verify whether a trimmed `version` marker file matches the expected catalog entry.
pub fn verify_version_marker(rel_path: &str, actual_text: &str) -> bool {
    match find_asset(rel_path) {
        Some(spec) => spec.version_marker == actual_text.trim(),
        None => false,
    }
}

/// Count how many entries in `ASSET_CATALOG` are strictly required for Java runtime launch.
pub fn required_java_asset_count() -> usize {
    ASSET_CATALOG.iter().filter(|s| s.required_for_java).count()
}

/// Verify the presence of catalog entries under a given root directory (e.g. `app/src/main/assets`).
pub fn audit_asset_dir(assets_root: &std::path::Path) -> AssetAuditReport {
    let mut present = 0usize;
    let mut missing_java = 0usize;
    let mut missing_optional = 0usize;
    let mut version_mismatches = 0usize;

    for spec in ASSET_CATALOG {
        let full = assets_root.join(spec.path);
        if full.is_file() {
            present += 1;
            if spec.path.ends_with("/version") {
                if let Ok(content) = std::fs::read_to_string(&full) {
                    if content.trim() != spec.version_marker {
                        version_mismatches += 1;
                    }
                }
            }
        } else if spec.required_for_java {
            missing_java += 1;
        } else {
            missing_optional += 1;
        }
    }

    AssetAuditReport {
        total: ASSET_CATALOG.len(),
        present,
        missing_java,
        missing_optional,
        version_mismatches,
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct AssetAuditReport {
    pub total: usize,
    pub present: usize,
    pub missing_java: usize,
    pub missing_optional: usize,
    pub version_mismatches: usize,
}

impl AssetAuditReport {
    pub fn java_ready(&self) -> bool {
        self.missing_java == 0
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn catalog_contains_all_real_java_runtimes() {
        assert!(required_java_asset_count() >= 9);
        assert!(find_asset("runtimes/jre-8/version").is_some());
        assert!(find_asset("runtimes/jre-17/version").is_some());
        assert!(find_asset("runtimes/jre-21/version").is_some());
        assert!(find_asset("runtimes/jre-25/version").is_some());
        assert!(find_asset("app_runtime/lwjgl/3.3.3/version").is_some());
        assert!(find_asset("app_runtime/lwjgl/3.4.1/version").is_some());
    }

    #[test]
    fn version_marker_verification_and_hash_work() {
        assert!(verify_version_marker(
            "components/auth_libs/version",
            "4\n"
        ));
        assert!(!verify_version_marker(
            "components/auth_libs/version",
            "99"
        ));
        assert_eq!(fnv1a_64(b""), 0xcbf2_9ce4_8422_2325);
        assert_ne!(fnv1a_64(b"jre-21"), fnv1a_64(b"jre-25"));
    }

    #[test]
    fn embedded_config_values_are_clamped() {
        assert!((256..=4096).contains(&embedded_config::EMB_RUST_MEMORY_TRIM_THRESHOLD_MB));
        assert!((12..=200).contains(&embedded_config::EMB_RUST_WAITING_LOG_CAP));
        assert!((160..=2000).contains(&embedded_config::EMB_RUST_WAITING_TICK_MS));
        assert!((1000..=10000).contains(&embedded_config::EMB_RUST_MEM_POLL_MS));
        assert!((3000..=60000).contains(&embedded_config::EMB_RUST_JAVA_GC_COOLDOWN_MS));
        assert!((4..=32).contains(&embedded_config::EMB_RUST_INSTALL_MAX_CONCURRENCY));
        assert!((2..=10).contains(&embedded_config::EMB_RUST_MOD_MAX_CONCURRENCY));
        assert!((1..=6).contains(&embedded_config::EMB_RUST_DOWNLOAD_MAX_RETRIES));
    }
}
