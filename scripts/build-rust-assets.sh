#!/usr/bin/env bash
# Builds libnovacraft_rust_assets.so (crate: novacraft_rust_assets in rust/assets_core)
# with embedded APK/Horizon/GitHub configuration compiled directly into the .so.
#
# Usage:
#   bash scripts/build-rust-assets.sh                                  # Build arm64-v8a (skip safely if cargo/NDK missing)
#   bash scripts/build-rust-assets.sh --abis arm64-v8a,armeabi-v7a     # Build multiple ABIs
#   bash scripts/build-rust-assets.sh --require                        # Fail (exit 1) if cargo/NDK missing
#   bash scripts/build-rust-assets.sh --test                           # Run unit tests first
#   bash scripts/build-rust-assets.sh --profile dev                    # Build dev profile
#   bash scripts/build-rust-assets.sh --config-file <path>             # Override properties seed file
#   bash scripts/build-rust-assets.sh --github-repo owner/repo         # Stamp GitHub repository into .so
#   bash scripts/build-rust-assets.sh --github-sha <40-hex-sha>        # Stamp GitHub commit SHA into .so
#   bash scripts/build-rust-assets.sh --print-config                   # Print resolved config without building

set -euo pipefail

REQUIRE=0
RUN_TESTS=0
PRINT_CONFIG=0
PROFILE="release"
ABIS_RAW="${NOVACRAFT_ABIS:-arm64-v8a}"
CUSTOM_CONFIG="${NOVACRAFT_CONFIG_FILE:-}"
GH_REPO_ARG="${NOVACRAFT_GITHUB_REPO:-}"
GH_SHA_ARG="${NOVACRAFT_GITHUB_SHA:-}"

while [ $# -gt 0 ]; do
  case "$1" in
    --require) REQUIRE=1; shift ;;
    --test) RUN_TESTS=1; shift ;;
    --print-config) PRINT_CONFIG=1; shift ;;
    --abis)
      [ $# -ge 2 ] || { echo "build-rust-assets: --abis requires comma-separated ABIs" >&2; exit 2; }
      ABIS_RAW="$2"
      shift 2
      ;;
    --profile)
      [ $# -ge 2 ] || { echo "build-rust-assets: --profile requires release or dev" >&2; exit 2; }
      PROFILE="$2"
      shift 2
      ;;
    --config-file)
      [ $# -ge 2 ] || { echo "build-rust-assets: --config-file requires a path" >&2; exit 2; }
      CUSTOM_CONFIG="$2"
      shift 2
      ;;
    --github-repo)
      [ $# -ge 2 ] || { echo "build-rust-assets: --github-repo requires owner/repo" >&2; exit 2; }
      GH_REPO_ARG="$2"
      shift 2
      ;;
    --github-sha)
      [ $# -ge 2 ] || { echo "build-rust-assets: --github-sha requires a commit SHA" >&2; exit 2; }
      GH_SHA_ARG="$2"
      shift 2
      ;;
    *)
      echo "build-rust-assets: unknown argument: $1" >&2
      exit 2
      ;;
  esac
done

case "$PROFILE" in
  release|debug|dev)
    [ "$PROFILE" = "debug" ] && PROFILE="dev"
    ;;
  *)
    echo "build-rust-assets: unsupported profile '$PROFILE'" >&2
    exit 2
    ;;
esac

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MANIFEST="$ROOT/Cargo.toml"
APK_CONFIG="$ROOT/app/src/main/assets/horizon-engine.properties"
ROOT_CONFIG="$ROOT/horizon-engine.properties"
if [ -n "$CUSTOM_CONFIG" ] && [ -f "$CUSTOM_CONFIG" ]; then
  CONFIG="$CUSTOM_CONFIG"
elif [ -f "$APK_CONFIG" ]; then
  CONFIG="$APK_CONFIG"
else
  CONFIG="$ROOT_CONFIG"
fi
PACKAGE="novacraft_rust_assets"

prop() {
  [ -f "$CONFIG" ] || return 0
  { tr -d '\r' < "$CONFIG" | grep -E "^[[:space:]]*$1[[:space:]]*=" || true; } \
    | tail -n 1 | sed -E 's/^[^=]*=[[:space:]]*//; s/[[:space:]]+$//'
}

# Resolve GitHub connection metadata automatically when available.
RESOLVED_GH_REPO="${GH_REPO_ARG:-${GITHUB_REPOSITORY:-}}"
if [ -z "$RESOLVED_GH_REPO" ] && command -v git >/dev/null 2>&1 && git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  REMOTE_URL="$(git -C "$ROOT" remote get-url origin 2>/dev/null || true)"
  if [ -n "$REMOTE_URL" ]; then
    RESOLVED_GH_REPO="$(printf '%s' "$REMOTE_URL" | sed -E 's#^(https://github\.com/|git@github\.com:)##; s#\.git$##')"
  fi
fi
RESOLVED_GH_SHA="${GH_SHA_ARG:-${GITHUB_SHA:-}}"
if [ -z "$RESOLVED_GH_SHA" ] && command -v git >/dev/null 2>&1 && git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  RESOLVED_GH_SHA="$(git -C "$ROOT" rev-parse HEAD 2>/dev/null || true)"
fi

export NOVACRAFT_CONFIG_FILE="$CONFIG"
if [ -n "$RESOLVED_GH_REPO" ]; then export NOVACRAFT_GITHUB_REPO="$RESOLVED_GH_REPO"; fi
if [ -n "$RESOLVED_GH_SHA" ]; then export NOVACRAFT_GITHUB_SHA="$RESOLVED_GH_SHA"; fi

if [ "$PRINT_CONFIG" -eq 1 ]; then
  echo "package=$PACKAGE"
  echo "config_file=$CONFIG"
  echo "profile=${HORIZON_ENGINE_PROFILE:-$(prop profile)}"
  echo "size_opt=${HORIZON_ENGINE_SIZE_OPT:-$(prop size_opt)}"
  echo "patch_set=${HORIZON_ENGINE_PATCH_SET:-$(prop patch_set)}"
  echo "ndk=${NOVACRAFT_NDK_VERSION:-$(prop ndk)}"
  echo "trim_mb=${NOVACRAFT_RUST_TRIM_MB:-$(prop rust_memory_trim_threshold_mb)}"
  echo "ui_style=${NOVACRAFT_UNIFIED_UI_STYLE:-$(prop unified_ui_style)}"
  echo "github_repo=${RESOLVED_GH_REPO:-<unset>}"
  echo "github_sha=${RESOLVED_GH_SHA:-<unset>}"
  echo "abis=$ABIS_RAW"
  exit 0
fi

CARGO_BIN="${CARGO_HOME:-$HOME/.cargo}/bin"
if [ -d "$CARGO_BIN" ]; then
  export PATH="$CARGO_BIN:$PATH"
fi

fail_or_skip() {
  echo "build-rust-assets: $1"
  if [ "$REQUIRE" -eq 1 ]; then
    exit 1
  fi
  exit 0
}

[ -f "$MANIFEST" ] || fail_or_skip "workspace Cargo.toml not found at $MANIFEST"
command -v cargo >/dev/null 2>&1 || fail_or_skip "cargo not installed; skipping native build (BuildConfig fallback active)."

if [ "$RUN_TESTS" -eq 1 ]; then
  echo "build-rust-assets: running cargo test -p $PACKAGE --lib"
  cargo test --manifest-path "$MANIFEST" --package "$PACKAGE" --lib
fi

detect_host_tags() {
  local os arch
  os="$(uname -s)"
  arch="$(uname -m)"
  case "$os" in
    Darwin)
      if [ "$arch" = "arm64" ] || [ "$arch" = "aarch64" ]; then echo "darwin-arm64 darwin-x86_64"; else echo "darwin-x86_64"; fi
      ;;
    *)
      if [ "$arch" = "arm64" ] || [ "$arch" = "aarch64" ]; then echo "linux-arm64 linux-x86_64"; else echo "linux-x86_64"; fi
      ;;
  esac
}

detect_ndk_bin() {
  local requested_ver="$1"
  local sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
  local candidates=()
  if [ -n "${ANDROID_NDK_HOME:-}" ]; then candidates+=("$ANDROID_NDK_HOME"); fi
  if [ -n "${ANDROID_NDK_ROOT:-}" ]; then candidates+=("$ANDROID_NDK_ROOT"); fi
  if [ -n "$requested_ver" ]; then candidates+=("$sdk_root/ndk/$requested_ver"); fi
  if [ -d "$sdk_root/ndk" ]; then
    while IFS= read -r d; do
      [ -n "$d" ] && candidates+=("$d")
    done < <(find "$sdk_root/ndk" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -Vr)
  fi
  local host_tags
  read -r -a host_tags <<< "$(detect_host_tags)"
  for ndk_dir in "${candidates[@]}"; do
    for tag in "${host_tags[@]}"; do
      local bin_dir="$ndk_dir/toolchains/llvm/prebuilt/$tag/bin"
      if [ -d "$bin_dir" ]; then
        echo "$bin_dir"
        return 0
      fi
    done
  done
  return 1
}

NDK_VERSION="${NOVACRAFT_NDK_VERSION:-$(prop ndk)}"
NDK_BIN="$(detect_ndk_bin "${NDK_VERSION:-}" || true)"
[ -n "$NDK_BIN" ] || fail_or_skip "Android NDK not found; skipping native build (BuildConfig fallback active)."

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
    *)
      echo "build-rust-assets: skipping unsupported ABI '$abi'"
      return 0
      ;;
  esac

  local clang_path="$NDK_BIN/$clang_name"
  if [ ! -x "$clang_path" ]; then
    echo "build-rust-assets: NDK clang missing for $abi ($clang_name); skipping."
    if [ "$REQUIRE" -eq 1 ] && [ "$abi" = "arm64-v8a" ]; then exit 1; fi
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
  local so_src="$target_dir/$triple/$out_subdir/libnovacraft_rust_assets.so"
  if [ ! -f "$so_src" ]; then
    local alt_src="$ROOT/rust/assets_core/target/$triple/$out_subdir/libnovacraft_rust_assets.so"
    if [ -f "$alt_src" ]; then
      so_src="$alt_src"
    else
      echo "build-rust-assets: expected output missing for $abi: $so_src" >&2
      return 1
    fi
  fi

  local out_dir="$ROOT/app/src/main/jniLibs/$abi"
  local so_dst="$out_dir/libnovacraft_rust_assets.so"
  mkdir -p "$out_dir"
  cp "$so_src" "$so_dst"
  if [ "$PROFILE" = "release" ] && [ -x "$NDK_BIN/llvm-strip" ]; then
    "$NDK_BIN/llvm-strip" --strip-unneeded "$so_dst"
  fi

  local size_bytes
  size_bytes="$(wc -c < "$so_dst" | tr -d ' ')"
  echo "build-rust-assets: built $so_dst ($size_bytes bytes, github=${RESOLVED_GH_REPO:-local})"

  if [ -x "$NDK_BIN/llvm-nm" ]; then
    local jni_syms jni_count
    jni_syms="$("$NDK_BIN/llvm-nm" -D --defined-only "$so_dst" | grep 'Java_com_aistudio_novacraft_launcher_core_utils_RustAssetsBridge_' || true)"
    jni_count="$(printf '%s\n' "$jni_syms" | sed '/^$/d' | wc -l | tr -d ' ')"
    echo "build-rust-assets: [$abi] exported RustAssetsBridge JNI symbols: $jni_count"
    if [ "$jni_count" -lt 1 ]; then
      echo "build-rust-assets: ERROR no RustAssetsBridge JNI symbols found in $so_dst" >&2
      return 1
    fi
    if ! printf '%s\n' "$jni_syms" | grep -q 'nativeGetConfigInt'; then
      echo "build-rust-assets: ERROR nativeGetConfigInt export missing in $so_dst" >&2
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
