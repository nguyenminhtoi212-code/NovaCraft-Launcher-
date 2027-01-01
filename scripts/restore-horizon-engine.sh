#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BK_DIR="$ROOT/backups/horizon"
GZ="$BK_DIR/libhorizon_android.so.gz"
SHA="$BK_DIR/libhorizon_android.so.sha256"
DEST="$ROOT/app/src/main/jniLibs/arm64-v8a/libhorizon_android.so"
TMP="$DEST.tmp"

if [ ! -f "$GZ" ] || [ ! -f "$SHA" ]; then
  echo "Backup not found: $GZ or $SHA" >&2
  exit 1
fi

mkdir -p "$(dirname "$DEST")"
gzip -dc "$GZ" > "$TMP"

EXPECTED="$(awk '{print $1}' "$SHA")"
ACTUAL="$(sha256sum "$TMP" | awk '{print $1}')"
if [ "$EXPECTED" != "$ACTUAL" ]; then
  rm -f "$TMP"
  echo "SHA-256 verification failed! Expected $EXPECTED, got $ACTUAL" >&2
  exit 1
fi

mv "$TMP" "$DEST"
echo "Restored libhorizon_android.so ($(wc -c < "$DEST" | tr -d ' ') bytes, SHA-256 verified)."
