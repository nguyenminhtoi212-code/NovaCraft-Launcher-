# Cấu hình Cargo Workspace & Rust Native (`libnovacraft_rust_mem.so` & `libhorizon_android.so`)

Cargo đã được tích hợp trực tiếp ở gốc dự án:

- `/Cargo.toml`: Cargo workspace (`members = ["rust/mem_saver"]`, profile `release` tối ưu kích thước `opt-level = "z"`, `lto = true`, `panic = "abort"`, `strip = true`).
- `/.cargo/config.toml`: cấu hình `aarch64-linux-android` (căn trang 16 KB Android 15+, `--as-needed`, `--gc-sections`).
- `/rust-toolchain.toml`: ghim `stable` kèm target `aarch64-linux-android`.
- `app/build.gradle.kts`: tự đọc `name`/`version` từ Cargo vào `BuildConfig.RUST_CARGO_CRATE` & `BuildConfig.RUST_CARGO_VERSION`, kèm task `buildRustMemLib` (tự bỏ qua an toàn nếu chưa cài `cargo`) và `testRustMemLib`.

## Lệnh Cargo từ thư mục gốc

```bash
cargo test --workspace --lib
bash scripts/build-rust-mem.sh --test
bash scripts/build-rust-mem.sh --profile dev
```

## GitHub Actions (`.github/workflows/`)

- **`build-rust-mem.yml` (`Build libnovacraft_rust_mem.so`)**: chạy test workspace, biên dịch `.so` `arm64-v8a`, kiểm tra JNI, tải Artifact và tự commit vào `app/src/main/jniLibs/arm64-v8a/`.
- **`build-horizon-engine.yml` (`Bangun mesin Rust (Horizon)`)**: biên dịch `libhorizon_android.so` + `engine-data.zip` kèm bản vá `amber3`, đăng Release và tùy chọn commit.
- **`build-apk.yml` (`Build APK`)**: kết hợp cả hai thư viện và xác minh chúng có mặt trong APK.
