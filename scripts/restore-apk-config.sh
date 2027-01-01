#!/usr/bin/env bash
# Non-destructive APK configuration & assets recovery helper.
# Verifies all Java runtimes, LWJGL libs, auth JARs, launcher wrappers, Horizon data,
# and the 3D skin system. Restores ONLY missing config / version marker files.
# NEVER deletes any Java, runtime, or skin file.
#
# Usage:
#   bash scripts/restore-apk-config.sh           # Verify and restore missing config/markers
#   bash scripts/restore-apk-config.sh --check   # Read-only audit (exit 1 if critical files missing)

set -euo pipefail

CHECK_ONLY=0
if [ "${1:-}" = "--check" ]; then CHECK_ONLY=1; fi

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ASSETS="$ROOT/app/src/main/assets"
APK_CFG="$ASSETS/horizon-engine.properties"
ROOT_CFG="$ROOT/horizon-engine.properties"

RESTORED=0
MISSING_JAVA=0
MISSING_SKIN=0
MISSING_CFG=0

restore_if_missing() {
  local target="$1"
  local content="$2"
  local label="$3"
  if [ -f "$target" ]; then
    return 0
  fi
  if [ "$CHECK_ONLY" -eq 1 ]; then
    echo "MISSING [$label]: $target"
    return 1
  fi
  mkdir -p "$(dirname "$target")"
  printf '%s' "$content" > "$target"
  echo "RESTORED [$label]: $target"
  RESTORED=$((RESTORED + 1))
  return 0
}

write_default_props() {
  cat <<'EOF'
# Cấu hình chính của Horizon Engine (Rust) nằm bên trong APK tại assets/horizon-engine.properties.
# Giá trị được nhúng vào libnovacraft_rust_assets.so khi biên dịch bằng Rust/GitHub Actions.
source_repo=https://github.com/Vasysik/horizon-android
commit=68a2c4dd1b9a9e511ad3758a79ab772b6f9e5b29
profile=release
size_opt=s
ndk=28.2.13676358
patch_set=amber3
release_repo=
rust_memory_saver_enabled=true
rust_memory_trim_threshold_mb=1024
rust_low_end_aggressive_trim=true
rust_waiting_screen_enabled=true
rust_waiting_log_cap=24
rust_waiting_tick_ms=350
rust_mem_poll_ms=1500
rust_java_gc_cooldown_ms=6000
rust_java_fast_boot=true
rust_skip_sync_gc_on_wait=true
rust_gc_on_critical_trim=true
rust_disable_backdrop_blur_on_wait=true
rust_install_max_concurrency=16
rust_mod_max_concurrency=4
rust_download_max_retries=4
unified_ui_style=default
EOF
}

# 1. Restore missing APK config seed without overwriting existing edits.
if [ ! -f "$APK_CFG" ]; then
  if [ -f "$ROOT_CFG" ] && [ "$CHECK_ONLY" -eq 0 ]; then
    mkdir -p "$(dirname "$APK_CFG")"
    cp "$ROOT_CFG" "$APK_CFG"
    echo "RESTORED [config] from root horizon-engine.properties -> $APK_CFG"
    RESTORED=$((RESTORED + 1))
  elif [ "$CHECK_ONLY" -eq 0 ]; then
    mkdir -p "$(dirname "$APK_CFG")"
    write_default_props > "$APK_CFG"
    echo "RESTORED [config] defaults -> $APK_CFG"
    RESTORED=$((RESTORED + 1))
  else
    echo "MISSING [config]: $APK_CFG"
    MISSING_CFG=$((MISSING_CFG + 1))
  fi
fi

# 1b. Restore missing game/options.txt with exact requested defaults without overwriting edits.
OPTIONS_CFG="$ASSETS/game/options.txt"
DEFAULT_OPTIONS=$'fov:0.0\nrenderDistance:2\nsimulationDistance:2\nparticles:2\nbobView:true\nanaglyph3d:false\nadvancedOpengl:false\nmaxFps:260\nfboEnable:true\nfancyGraphics:false\nao:0\nclouds:false\nrenderClouds:false\nentityShadows:false\nsnooperEnabled:true\nenableVsync:false\npauseOnLostFocus:true\ntouchscreen:false\nheldItemTooltips:true\nshowInventoryAchievementHint:false\nmipmapLevels:0\nanisotropicFiltering:1\nnarrator:0\noptions.narrator:0\nfullscreen:false\n'
restore_if_missing "$OPTIONS_CFG" "$DEFAULT_OPTIONS" "config" || MISSING_CFG=$((MISSING_CFG + 1))

# 2. Restore missing version marker files matching app/src/main/assets/ exactly.
restore_if_missing "$ASSETS/app_runtime/lwjgl/3.3.3/version" "71efd60210a0e82bf6a96de8e97ff0fa3aeae2db" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/app_runtime/lwjgl/3.4.1/version" "b2d161835099869488525419e5c9f8c6a808e321" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/components/auth_libs/version" "4" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/components/launcher/version" "2026/09/27 03:30:00" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/runtimes/jna/version" "2" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/runtimes/jre-8/version" "1" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/runtimes/jre-17/version" "1" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/runtimes/jre-21/version" "1" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))
restore_if_missing "$ASSETS/runtimes/jre-25/version" "7a0266e745d9b4acf400afa189b58e672900f710" "java-marker" || MISSING_JAVA=$((MISSING_JAVA + 1))

# 3. Verify critical Java binaries (read-only; never deleted or altered).
for req in \
  "components/auth_libs/authlib-injector.jar" \
  "components/auth_libs/nide8auth.jar" \
  "components/launcher/MioLaunchWrapper.jar" \
  "components/launcher/MioLibPatcher.jar" \
  "components/launcher/AWTBlockerAgent.jar" \
  "runtimes/jna/jna-arm64.zip" \
  "runtimes/jre-8/universal.tar.xz" \
  "runtimes/jre-17/universal.tar.xz" \
  "runtimes/jre-21/universal.tar.xz" \
  "runtimes/jre-25/universal.tar.xz" \
  "app_runtime/lwjgl/3.3.3/lwjgl.jar" \
  "app_runtime/lwjgl/3.4.1/lwjgl.jar"; do
  if [ ! -s "$ASSETS/$req" ]; then
    echo "MISSING [java]: $ASSETS/$req"
    MISSING_JAVA=$((MISSING_JAVA + 1))
  fi
done

# 4. Verify protected 3D skin system assets (read-only; never deleted or altered).
for sk in \
  "skinview/skinview.html" \
  "skinview/skinview.js" \
  "skinview/skinview3d.bundle.js" \
  "steve.png"; do
  if [ ! -s "$ASSETS/$sk" ]; then
    echo "MISSING [skin]: $ASSETS/$sk"
    MISSING_SKIN=$((MISSING_SKIN + 1))
  fi
done

TOTAL_PRESENT="$(find "$ASSETS" -type f 2>/dev/null | wc -l | tr -d ' ')"
echo "restore-apk-config: present=${TOTAL_PRESENT} restored=${RESTORED} missing_java=${MISSING_JAVA} missing_skin=${MISSING_SKIN} missing_cfg=${MISSING_CFG}"

if [ "$MISSING_JAVA" -gt 0 ] || [ "$MISSING_SKIN" -gt 0 ] || [ "$MISSING_CFG" -gt 0 ]; then
  exit 1
fi
