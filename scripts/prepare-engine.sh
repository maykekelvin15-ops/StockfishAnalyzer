#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/app/src/main/jniLibs/arm64-v8a/libstockfish.so"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
URL="https://github.com/official-stockfish/Stockfish/releases/download/sf_19/stockfish-android-arm64-universal.tar.gz"
curl -fL "$URL" -o "$TMP/stockfish.tar.gz"
tar -xzf "$TMP/stockfish.tar.gz" -C "$TMP"
BIN="$(find "$TMP" -type f -name 'stockfish-android-arm64-universal' | head -n 1)"
if [[ -z "$BIN" ]]; then echo "Não encontrei o executável stockfish no arquivo baixado." >&2; exit 1; fi
mkdir -p "$(dirname "$DEST")"
cp "$BIN" "$DEST"
chmod 755 "$DEST"
echo "Stockfish ARM64 preparado em: $DEST"
