#!/usr/bin/env bash
# Builds the lightweight Rust memory-saving library (libnovacraft_rust_mem.so)
# from the root Cargo workspace for one or more Android ABIs (default: arm64-v8a)
# into app/src/main/jniLibs/<abi>/libnovacraft_rust_mem.so.
#
# Usage:
#   bash scripts/build-rust-mem.sh                                # Build arm64-v8a (skip safely if cargo/NDK missing)
#   bash scripts/build-rust-mem.sh --abis arm64-v8a,armeabi-v7a   # Build multiple ABIs
#   bash scripts/build-rust-mem.sh --require                      # Fail (exit 1) if cargo/NDK missing (for CI)
#   bash scripts/build-rust-mem.sh --test                         # Run workspace unit tests first
#   bash scripts/build-rust-mem.sh --profile dev                  # Build debug/dev profile instead of release

set -euo pipefail

REQUIRE=0
RUN_TESTS=0
PROFILE="release"
ABIS_RAW="${NOVACRAFT_ABIS:-arm64-v8a}"

while [ $# -gt 0 ]; do
  case "$1" in
    --require) REQUIRE=1; shift ;;
    --test) RUN_TESTS=1; shift ;;
    --abis)
      [ $# -ge 2 ] || { echo "build-rust-mem: --abis requires comma-separated ABIs" >&2; exit 2; }
      ABIS_RAW="$2"
      shift 2
      ;;
    --profile)
      [ $# -ge 2 ] || { echo "build-rust-mem: --profile requires release or dev" >&2; exit 2; }
      PROFILE="$2"
      shift 2
      ;;
    *)
      echo "build-rust-mem: unknown argument: $1" >&2
      exit 2
      ;;
  esac
done

case "$PROFILE" in
  release|debug|dev)
    [ "$PROFILE" = "debug" ] && PROFILE="dev"
    ;;
  *)
    echo "build-rust-mem: unsupported profile '$PROFILE' (expected release or dev)" >&2
    exit 2
    ;;
esac

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MANIFEST="$ROOT/Cargo.toml"
CONFIG="$ROOT/horizon-engine.properties"
PACKAGE="novacraft_rust_mem"

# Ensure ~/.cargo/bin is discoverable in non-login shells (Gradle, Android Studio, CI).
CARGO_BIN="${CARGO_HOME:-$HOME/.cargo}/bin"
if [ -d "$CARGO_BIN" ]; then
  export PATH="$CARGO_BIN:$PATH"
fi

fail_or_skip() {
  echo "build-rust-mem: $1"
  if [ "$REQUIRE" -eq 1 ]; then
    exit 1
  fi
  exit 0
}

if [ ! -f "$MANIFEST" ]; then
  fail_or_skip "workspace Cargo.toml not found at $MANIFEST"
fi

if ! command -v cargo >/dev/null 2>&1; then
  fail_or_skip "cargo not installed; skipping native build (Kotlin fallback active)."
fi

prop() {
  [ -f "$CONFIG" ] || return 0
  { tr -d '\r' < "$CONFIG" | grep -E "^[[:space:]]*$1[[:space:]]*=" || true; } \
    | tail -n 1 | sed -E 's/^[^=]*=[[:space:]]*//; s/[[:space:]]+$//'
}

detect_host_tags() {
  local os arch
  os="$(uname -s)"
  arch="$(uname -m)"
  case "$os" in
    Darwin)
      if [ "$arch" = "arm64" ] || [ "$arch" = "aarch64" ]; then
        echo "darwin-arm64 darwin-x86_64"
      else
        echo "darwin-x86_64"
      fi
      ;;
    *)
      if [ "$arch" = "arm64" ] || [ "$arch" = "aarch64" ]; then
        echo "linux-arm64 linux-x86_64"
      else
        echo "linux-x86_64"
      fi
      ;;
  esac
}

detect_ndk_bin() {
  local requested_ver="$1"
  local sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
  local candidates=()

  [ -n "${ANDROID_NDK_HOME:-}" ] && candidates+=("$ANDROID_NDK_HOME")
  [ -n "${ANDROID_NDK_ROOT:-}" ] && candidates+=("$ANDROID_NDK_ROOT")
  [ -n "${ANDROID_NDK_LATEST_HOME:-}" ] && candidates+=("$ANDROID_NDK_LATEST_HOME")
  [ -n "$requested_ver" ] && candidates+=("$sdk_root/ndk/$requested_ver")

  if [ -d "$sdk_root/ndk" ]; then
    while IFS= read -r dir; do
      [ -n "$dir" ] && candidates+=("$dir")
    done < <(ls -1d "$sdk_root/ndk/"* 2>/dev/null | sort -Vr)
  fi

  local host_tag root
  for root in "${candidates[@]}"; do
    [ -d "$root" ] || continue
    for host_tag in $(detect_host_tags); do
      local bin="$root/toolchains/llvm/prebuilt/$host_tag/bin"
      if [ -x "$bin/aarch64-linux-android26-clang" ]; then
        echo "$bin"
        return 0
      fi
    done
  done
  return 1
}

NDK_VERSION="$(prop ndk)"
NDK_VERSION="${NDK_VERSION:-28.2.13676358}"
NDK_BIN="$(detect_ndk_bin "$NDK_VERSION" || true)"

if [ -z "$NDK_BIN" ]; then
  fail_or_skip "Android NDK clang (aarch64-linux-android26-clang) not found; skipping native build."
fi

echo "build-rust-mem: cargo $(cargo --version) | NDK bin: $NDK_BIN | profile: $PROFILE | abis: $ABIS_RAW"

if [ "$RUN_TESTS" -eq 1 ]; then
  echo "build-rust-mem: running Cargo workspace unit tests..."
  cargo test --manifest-path "$MANIFEST" --package "$PACKAGE" --lib
fi

build_one_abi() {
  local abi="$1"
  local triple clang_name env_suffix linker_var
  case "$abi" in
    arm64-v8a)
      triple="aarch64-linux-android"
      clang_name="aarch64-linux-android26-clang"
      env_suffix="aarch64_linux_android"
      linker_var="CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER"
      ;;
    armeabi-v7a)
      triple="armv7-linux-androideabi"
      clang_name="armv7a-linux-androideabi26-clang"
      env_suffix="armv7_linux_androideabi"
      linker_var="CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER"
      ;;
    x86_64)
      triple="x86_64-linux-android"
      clang_name="x86_64-linux-android26-clang"
      env_suffix="x86_64_linux_android"
      linker_var="CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER"
      ;;
    x86)
      triple="i686-linux-android"
      clang_name="i686-linux-android26-clang"
      env_suffix="i686_linux_android"
      linker_var="CARGO_TARGET_I686_LINUX_ANDROID_LINKER"
      ;;
    *)
      echo "build-rust-mem: skipping unsupported ABI '$abi'"
      return 0
      ;;
  esac

  local clang_path="$NDK_BIN/$clang_name"
  if [ ! -x "$clang_path" ]; then
    echo "build-rust-mem: NDK clang missing for $abi ($clang_name); skipping $abi."
    [ "$REQUIRE" -eq 1 ] && [ "$abi" = "arm64-v8a" ] && exit 1
    return 0
  fi

  if command -v rustup >/dev/null 2>&1; then
    if ! rustup target list --installed | grep -qx "$triple"; then
      rustup target add "$triple"
    fi
  fi

  export "CC_${env_suffix}=$clang_path"
  export "AR_${env_suffix}=$NDK_BIN/llvm-ar"
  export "${linker_var}=$clang_path"

  local build_args=(build --manifest-path "$MANIFEST" --package "$PACKAGE" --target "$triple" --lib)
  local out_subdir="debug"
  if [ "$PROFILE" = "release" ]; then
    build_args+=(--release)
    out_subdir="release"
  fi

  cargo "${build_args[@]}"

  local target_dir="${CARGO_TARGET_DIR:-$ROOT/target}"
  local so_src="$target_dir/$triple/$out_subdir/libnovacraft_rust_mem.so"
  if [ ! -f "$so_src" ]; then
    local alt_src="$ROOT/rust/mem_saver/target/$triple/$out_subdir/libnovacraft_rust_mem.so"
    if [ -f "$alt_src" ]; then
      so_src="$alt_src"
    else
      echo "build-rust-mem: expected output missing for $abi: $so_src" >&2
      return 1
    fi
  fi

  local out_dir="$ROOT/app/src/main/jniLibs/$abi"
  local so_dst="$out_dir/libnovacraft_rust_mem.so"
  mkdir -p "$out_dir"
  cp "$so_src" "$so_dst"
  if [ "$PROFILE" = "release" ] && [ -x "$NDK_BIN/llvm-strip" ]; then
    "$NDK_BIN/llvm-strip" --strip-unneeded "$so_dst"
  fi

  local size_bytes
  size_bytes="$(wc -c < "$so_dst" | tr -d ' ')"
  echo "build-rust-mem: built $so_dst ($size_bytes bytes)"

  if [ -x "$NDK_BIN/llvm-nm" ]; then
    local jni_count
    jni_count="$("$NDK_BIN/llvm-nm" -D --defined-only "$so_dst" | grep -c 'Java_com_aistudio_novacraft_launcher_core_utils_RustMemoryBridge_' || true)"
    echo "build-rust-mem: [$abi] exported RustMemoryBridge JNI symbols: $jni_count"
    if [ "$jni_count" -lt 1 ]; then
      echo "build-rust-mem: ERROR no RustMemoryBridge JNI symbols found in $so_dst" >&2
      return 1
    fi
  fi
}

BUILT_ANY=0
IFS=',' read -r -a ABI_LIST <<< "$(printf '%s' "$ABIS_RAW" | tr '; ' ',,')"
for raw_abi in "${ABI_LIST[@]}"; do
  abi="$(printf '%s' "$raw_abi" | tr -d '[:space:]')"
  [ -n "$abi" ] || continue
  build_one_abi "$abi"
  BUILT_ANY=1
done

if [ "$BUILT_ANY" -eq 0 ]; then
  fail_or_skip "no valid ABIs requested ($ABIS_RAW)."
fi
