# `novacraft_rust_assets` (`rust/assets_core`)

Zero-dependency Rust crate compiled into `libnovacraft_rust_assets.so` (ABI v4). Mirrors **all 72
files** inside `app/src/main/assets/` in pure Rust — including embedded APK config, Minecraft Java
runtime selection, `skinview` 3D animation/camera math, and non-destructive APK recovery — while
keeping every Java binary, JAR, and skin file **100% intact** on disk.

## Modules
- `build.rs` — Bakes `app/src/main/assets/horizon-engine.properties` (fallback `horizon-engine.properties`) plus `NOVACRAFT_*` / `HORIZON_ENGINE_*` / `GITHUB_*` env vars into `embedded_config`.
- `src/lib.rs` — Catalog, FNV-1a digest helper, non-destructive audit, ABI version `4`.
- `src/manifest.rs` — Exact 72-file manifest mirroring every real entry in `app/src/main/assets/` (byte sizes, Java/skin/config flags, and version markers).
- `src/config.rs` — Round-trip parser/sanitizer/serializer for `horizon-engine.properties` and Minecraft `options.txt` defaults.
- `src/runtime.rs` — Minecraft version parser plus JRE (`8`/`17`/`21`/`25`), LWJGL (`3.3.3`/`3.4.1`), and auth-agent selector.
- `src/skinview.rs` — Pure Rust rewrite of `skinview/skinview.html` & `skinview/skinview.js` idle cape/breathing math, camera orbit, exponential reset decay, and Steve fallback URL.
- `src/recovery.rs` — Reconstructs missing `horizon-engine.properties`, default `options.txt`, and `version` markers from `.so` embedded config without ever deleting Java or skin files.
- `src/jni_bridge.rs` — Safe `extern "C"` JNI exports for `com.aistudio.novacraft.launcher.core.utils.RustAssetsBridge`.

## Protected files kept intact in `app/src/main/assets/`
Prebuilt JVM bytecode, OpenJDK/LWJGL archives, Horizon data, and 3D skin assets are never deleted:
- `runtimes/jre-8|17|21|25/*.tar.xz` and `runtimes/jna/jna-arm64.zip`
- `app_runtime/lwjgl/3.3.3|3.4.1/*`
- `components/auth_libs/*.jar` and `components/launcher/*.jar`
- `engine-data.zip`, `horizon-engine.properties`
- `skinview/*` and `steve.png`

## Verify / recover APK config without touching Java or skins
```bash
bash scripts/restore-apk-config.sh --check
bash scripts/restore-apk-config.sh
```

## Build via GitHub Actions
Run **Actions → Build libnovacraft_rust_assets.so** (`.github/workflows/build-rust-assets.yml`).
