#!/usr/bin/env bash
# Generates fresh, categorized Vietnamese release notes from real git history
# and optional APK build metadata for GitHub Releases.
#
# Usage:
#   bash scripts/generate-release-notes.sh \
#     --tag v2.3.0 --version 2.3.0 --out notes.md \
#     [--mode release|prerelease] [--repo owner/repo] \
#     [--apk-name file.apk] [--apk-mib 163.33] [--apk-sha <sha256>] \
#     [--mem-status PRESENT] [--horizon-status ABSENT] [--horizon-detail "..."] \
#     [--prev-tag v2.2.0] [--target-sha <sha>]

set -euo pipefail

TAG=""
VERSION=""
OUT=""
MODE="release"
REPO="${GITHUB_REPOSITORY:-}"
APK_NAME=""
APK_MIB=""
APK_SHA=""
MEM_STATUS=""
ASSETS_STATUS=""
HORIZON_STATUS=""
HORIZON_DETAIL=""
PREV_TAG=""
TARGET_SHA="${GITHUB_SHA:-}"

while [ $# -gt 0 ]; do
  case "$1" in
    --tag) TAG="${2:-}"; shift 2 ;;
    --version) VERSION="${2:-}"; shift 2 ;;
    --out) OUT="${2:-}"; shift 2 ;;
    --mode) MODE="${2:-release}"; shift 2 ;;
    --repo) REPO="${2:-}"; shift 2 ;;
    --apk-name) APK_NAME="${2:-}"; shift 2 ;;
    --apk-mib) APK_MIB="${2:-}"; shift 2 ;;
    --apk-sha) APK_SHA="${2:-}"; shift 2 ;;
    --mem-status) MEM_STATUS="${2:-}"; shift 2 ;;
    --assets-status) ASSETS_STATUS="${2:-}"; shift 2 ;;
    --horizon-status) HORIZON_STATUS="${2:-}"; shift 2 ;;
    --horizon-detail) HORIZON_DETAIL="${2:-}"; shift 2 ;;
    --prev-tag) PREV_TAG="${2:-}"; shift 2 ;;
    --target-sha) TARGET_SHA="${2:-}"; shift 2 ;;
    -h | --help)
      awk 'NR > 1 && /^#/ { sub(/^# ?/, ""); print; next } NR > 1 { exit }' "$0"
      exit 0
      ;;
    *)
      echo "generate-release-notes: unknown argument: $1" >&2
      exit 1
      ;;
  esac
done

if [ -z "$TAG" ]; then
  if [ -n "$VERSION" ]; then
    TAG="v${VERSION}"
  elif [ -f VERSION ]; then
    TAG="v$(tr -d '[:space:]' < VERSION)"
  else
    TAG="v2.3.0"
  fi
fi

if [ -z "$VERSION" ]; then
  VERSION="${TAG#v}"
fi

if [ -z "$OUT" ]; then
  echo "generate-release-notes: --out <path> is required." >&2
  exit 1
fi

NOW_UTC="$(date -u '+%Y-%m-%d %H:%M UTC')"
NOW_VN="$(TZ='Asia/Ho_Chi_Minh' date '+%d/%m/%Y %H:%M ICT' 2>/dev/null || echo "$NOW_UTC")"

HAS_GIT=false
if command -v git >/dev/null 2>&1 && git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  HAS_GIT=true
fi

HEAD_REF="HEAD"
if [ "$HAS_GIT" = true ] && [ -n "$TARGET_SHA" ] && git rev-parse -q --verify "${TARGET_SHA}^{commit}" >/dev/null 2>&1; then
  HEAD_REF="$TARGET_SHA"
fi

SHORT_HEAD="local"
if [ "$HAS_GIT" = true ]; then
  SHORT_HEAD="$(git rev-parse --short "$HEAD_REF" 2>/dev/null || echo "local")"
fi

if [ "$HAS_GIT" = true ] && [ -z "$PREV_TAG" ]; then
  PREV_TAG="$(git tag --sort=-creatordate | grep -E '^v[0-9]' | grep -Fxv "$TAG" | head -n 1 || true)"
fi

RANGE_ARGS=()
RANGE_LABEL=""
if [ "$HAS_GIT" = true ]; then
  if [ -n "$PREV_TAG" ] && git rev-parse -q --verify "${PREV_TAG}^{commit}" >/dev/null 2>&1; then
    RANGE_ARGS=("${PREV_TAG}..${HEAD_REF}")
    RANGE_LABEL="${PREV_TAG} → ${TAG}"
  else
    RANGE_ARGS=("-n" "25" "$HEAD_REF")
    RANGE_LABEL="25 commit gần nhất"
  fi
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

touch "$TMP_DIR/feat.md" "$TMP_DIR/fix.md" "$TMP_DIR/perf.md" "$TMP_DIR/rust.md" "$TMP_DIR/ci.md" "$TMP_DIR/other.md"
COMMIT_COUNT=0
DIFF_STAT=""

if [ "$HAS_GIT" = true ]; then
  while IFS=$'\x1f' read -r hash subject author; do
    [ -n "${hash:-}" ] || continue
    case "$subject" in
      *"[skip ci]"* | "Merge pull request "* | "Merge branch "*)
        continue
        ;;
    esac
    COMMIT_COUNT=$((COMMIT_COUNT + 1))

    SHORT_SHA="$(printf '%s' "$hash" | cut -c1-7)"
    REF_TEXT="\`${SHORT_SHA}\`"
    if [ -n "$REPO" ]; then
      REF_TEXT="[\`${SHORT_SHA}\`](https://github.com/${REPO}/commit/${hash})"
    fi

    CLEAN_SUBJ="$(printf '%s' "$subject" | sed -E 's/^[[:space:]]+//; s/[[:space:]]+$//')"
    LOWER="$(printf '%s' "$CLEAN_SUBJ" | tr 'A-Z' 'a-z')"
    LINE="- ${CLEAN_SUBJ} (${REF_TEXT})"

    case "$LOWER" in
      feat* | "add "* | "thêm "* | "tích hợp "* | "implement "* | "enhance "*)
        echo "$LINE" >> "$TMP_DIR/feat.md"
        ;;
      fix* | "bug"* | "sửa "* | "khắc phục "* | "hotfix"* | "repair "*)
        echo "$LINE" >> "$TMP_DIR/fix.md"
        ;;
      perf* | "opt"* | "tối ưu"* | "giảm "* | "strip"* | "compact"* | "shrink"*)
        echo "$LINE" >> "$TMP_DIR/perf.md"
        ;;
      rust* | horizon* | engine* | jni* | cargo* | "libhorizon"* | "libnovacraft"*)
        echo "$LINE" >> "$TMP_DIR/rust.md"
        ;;
      ci* | build* | chore* | workflow* | refactor* | docs* | "cập nhật workflow"* | "viết lại"*)
        echo "$LINE" >> "$TMP_DIR/ci.md"
        ;;
      *)
        echo "$LINE" >> "$TMP_DIR/other.md"
        ;;
    esac
  done < <(git log --no-merges --pretty=format:'%H%x1f%s%x1f%an' "${RANGE_ARGS[@]}" 2>/dev/null || true)

  if [ -n "$PREV_TAG" ] && git rev-parse -q --verify "${PREV_TAG}^{commit}" >/dev/null 2>&1; then
    DIFF_STAT="$(git diff --shortstat "${PREV_TAG}" "${HEAD_REF}" 2>/dev/null | sed -E 's/^[[:space:]]+//' || true)"
  fi
fi

FEAT_N="$(wc -l < "$TMP_DIR/feat.md" | tr -d '[:space:]')"
FIX_N="$(wc -l < "$TMP_DIR/fix.md" | tr -d '[:space:]')"
PERF_N="$(wc -l < "$TMP_DIR/perf.md" | tr -d '[:space:]')"
RUST_N="$(wc -l < "$TMP_DIR/rust.md" | tr -d '[:space:]')"
CI_N="$(wc -l < "$TMP_DIR/ci.md" | tr -d '[:space:]')"
OTHER_N="$(wc -l < "$TMP_DIR/other.md" | tr -d '[:space:]')"

# Build a fresh, varied headline reflecting what actually changed in this release.
PARTS=()
if [ "$FEAT_N" -gt 0 ]; then PARTS+=("${FEAT_N} tính năng"); fi
if [ "$FIX_N" -gt 0 ]; then PARTS+=("${FIX_N} sửa lỗi"); fi
if [ "$PERF_N" -gt 0 ]; then PARTS+=("${PERF_N} tối ưu"); fi
if [ "$RUST_N" -gt 0 ]; then PARTS+=("${RUST_N} cập nhật Rust/Engine"); fi
if [ "$CI_N" -gt 0 ]; then PARTS+=("${CI_N} cải tiến CI/build"); fi

SUMMARY_LINE="Bản đóng gói mới từ commit \`${SHORT_HEAD}\` lúc **${NOW_VN}**."
if [ "${#PARTS[@]}" -gt 0 ]; then
  JOINED="$(printf '%s, ' "${PARTS[@]}")"
  JOINED="${JOINED%, }"
  SUMMARY_LINE="Tổng cộng **${COMMIT_COUNT} thay đổi** (${JOINED}) từ commit \`${SHORT_HEAD}\` (${NOW_VN})."
elif [ "$COMMIT_COUNT" -gt 0 ]; then
  SUMMARY_LINE="Tổng cộng **${COMMIT_COUNT} thay đổi** kể từ phiên bản trước (\`${SHORT_HEAD}\`, ${NOW_VN})."
fi

HEADER_BADGE="🚀 Bản phát hành chính thức"
if [ "$MODE" = "prerelease" ] || [ "$TAG" = "uji" ]; then
  HEADER_BADGE="🧪 Bản build thử nghiệm (Pre-release)"
fi

mkdir -p "$(dirname "$OUT")"
{
  echo "## ${HEADER_BADGE} — NovaCraft \`${TAG}\`"
  echo ""
  echo "> ${SUMMARY_LINE}"
  echo ""
  echo "### Thông tin bản dựng"
  echo ""
  echo "| Mục | Giá trị |"
  echo "| --- | --- |"
  echo "| Phiên bản / Tag | \`${VERSION}\` (\`${TAG}\`) |"
  echo "| Commit | \`${SHORT_HEAD}\` |"
  echo "| Thời điểm tạo | ${NOW_VN} (\`${NOW_UTC}\`) |"
  if [ -n "$APK_NAME" ]; then echo "| Tệp APK | \`${APK_NAME}\` |"; fi
  if [ -n "$APK_MIB" ]; then echo "| Dung lượng APK | \`${APK_MIB} MiB\` |"; fi
  if [ -n "$APK_SHA" ]; then echo "| SHA-256 | \`${APK_SHA}\` |"; fi
  if [ -n "$MEM_STATUS" ]; then echo "| \`libnovacraft_rust_mem.so\` | \`${MEM_STATUS}\` |"; fi
  if [ -n "$ASSETS_STATUS" ]; then echo "| \`libnovacraft_rust_assets.so\` | \`${ASSETS_STATUS}\` |"; fi
  if [ -n "$HORIZON_STATUS" ]; then
    if [ -n "$HORIZON_DETAIL" ] && [ "$HORIZON_DETAIL" != "n/a" ]; then
      echo "| \`libhorizon_android.so\` | \`${HORIZON_STATUS}\` (${HORIZON_DETAIL}) |"
    else
      echo "| \`libhorizon_android.so\` | \`${HORIZON_STATUS}\` |"
    fi
  fi
  if [ -n "$DIFF_STAT" ]; then echo "| Thống kê diff | ${DIFF_STAT} |"; fi
  echo ""

  write_section() {
    local title="$1"
    local file="$2"
    if [ -s "$file" ]; then
      echo "### ${title}"
      echo ""
      cat "$file"
      echo ""
    fi
  }

  if [ "$COMMIT_COUNT" -gt 0 ]; then
    echo "## Chi tiết thay đổi (${RANGE_LABEL})"
    echo ""
    write_section "✨ Tính năng mới" "$TMP_DIR/feat.md"
    write_section "🐛 Sửa lỗi & ổn định" "$TMP_DIR/fix.md"
    write_section "⚡ Tối ưu & giảm dung lượng" "$TMP_DIR/perf.md"
    write_section "🦀 Rust & Engine" "$TMP_DIR/rust.md"
    write_section "🔧 CI/CD & cấu trúc" "$TMP_DIR/ci.md"
    write_section "📦 Thay đổi khác" "$TMP_DIR/other.md"
  else
    echo "## Ghi chú thay đổi"
    echo ""
    echo "- Bản build làm mới từ trạng thái mã nguồn hiện tại (\`${SHORT_HEAD}\`)."
    echo ""
  fi

  if [ -n "$REPO" ] && [ -n "$PREV_TAG" ] && [ "$PREV_TAG" != "$TAG" ]; then
    echo "**So sánh đầy đủ:** [\`${PREV_TAG}...${TAG}\`](https://github.com/${REPO}/compare/${PREV_TAG}...${TAG})"
    echo ""
  fi

  echo "---"
  echo "_Ghi chú phát hành được tạo tự động bởi NovaCraft Release Notes Bot._"
  echo "<!-- novacraft-auto-notes -->"
} > "$OUT"
