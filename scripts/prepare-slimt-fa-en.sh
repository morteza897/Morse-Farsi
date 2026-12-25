#!/usr/bin/env bash
set -euo pipefail

DEST="morse-farsi-32/app/src/main/assets/slimt-fa-en"
mkdir -p "$DEST"

BASE="https://offline-translator.davidv.dev/translation/1/models/fa-en/h1-2025_dyvKzoMQToKWHx7bbP-TtQ/exported"
fetch_model() {
  local source="$1" target="$2" expected_size="$3"
  curl --fail --location --retry 3 --silent --show-error "$BASE/$source.gz" -o "$DEST/$source.gz"
  gzip --decompress --force "$DEST/$source.gz"
  test -s "$DEST/$target"
  actual_size="$(wc -c < "$DEST/$target" | tr -d ' ')"
  if [[ "$actual_size" != "$expected_size" ]]; then
    echo "::error::Unexpected size for $target: $actual_size (expected $expected_size)"
    exit 1
  fi
  sha256sum "$DEST/$target"
  rm "$DEST/$source.gz"
}

# Exact uncompressed sizes from the upstream fa-en model-pack index.
fetch_model "model.faen.intgemm.alphas.bin" "model.faen.intgemm.alphas.bin" "13071390"
fetch_model "lex.50.50.faen.s2t.bin" "lex.50.50.faen.s2t.bin" "1939291"
fetch_model "vocab.faen.spm" "vocab.faen.spm" "416123"
