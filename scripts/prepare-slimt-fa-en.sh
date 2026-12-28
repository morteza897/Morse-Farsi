#!/usr/bin/env bash
set -euo pipefail

DEST="morse-farsi-32/app/src/main/assets/slimt-fa-en"
mkdir -p "$DEST"

BASE="https://offline-translator.davidv.dev/translation/1/models/fa-en/h1-2025_dyvKzoMQToKWHx7bbP-TtQ/exported"
fetch_model() {
  local source="$1" target="$2" expected_size="${3:-}" expected_sha256="${4:-}"
  curl --fail --location --retry 3 --silent --show-error "$BASE/$source.gz" -o "$DEST/$source.gz"
  gzip --test "$DEST/$source.gz"
  gzip --decompress --force "$DEST/$source.gz"
  test -s "$DEST/$target"
  if [[ -n "$expected_size" ]]; then
    actual_size="$(wc -c < "$DEST/$target" | tr -d ' ')"
    if [[ "$actual_size" != "$expected_size" ]]; then
      echo "::error::Unexpected size for $target: $actual_size (expected $expected_size)"
      exit 1
    fi
  fi
  if [[ -n "$expected_sha256" ]]; then
    echo "$expected_sha256  $DEST/$target" | sha256sum --check --status || {
      echo "::error::SHA-256 mismatch for $target"
      exit 1
    }
  fi
  sha256sum "$DEST/$target"
  rm -f "$DEST/$source.gz"
}

# Model size and SHA-256 are taken from the upstream Firefox Translations model catalog.
fetch_model "model.faen.intgemm.alphas.bin" "model.faen.intgemm.alphas.bin" "17141051" "aa326306c177e11129de5bfeba518abc499c0b6005492766748a9c9ea6f4c712"
# The upstream catalog does not publish uncompressed sizes/hashes for these two assets.
# Validate gzip integrity and non-empty extracted output instead of stale hard-coded sizes.
fetch_model "lex.50.50.faen.s2t.bin" "lex.50.50.faen.s2t.bin"
fetch_model "vocab.faen.spm" "vocab.faen.spm"


# Separate Mozilla Firefox English -> Persian model, used by the receive screen.
EN_FA_DEST="morse-farsi-32/app/src/main/assets/en-fa"
EN_FA_BASE="https://storage.googleapis.com/moz-fx-translations-data--303e-prod-translations-data/models/en-fa/h1-2025_c_TYU1BOTByxOnnkAunO7g/exported"
mkdir -p "$EN_FA_DEST"
fetch_reverse_model() {
  local name="$1"
  curl --fail --location --retry 3 --silent --show-error "$EN_FA_BASE/$name.gz" -o "$EN_FA_DEST/$name.gz"
  gzip --test "$EN_FA_DEST/$name.gz"
  gzip --decompress --force "$EN_FA_DEST/$name.gz"
  test -s "$EN_FA_DEST/$name"
  rm -f "$EN_FA_DEST/$name.gz"
  sha256sum "$EN_FA_DEST/$name"
}
fetch_reverse_model "lex.50.50.enfa.s2t.bin"
fetch_reverse_model "model.enfa.intgemm.alphas.bin"
echo "456ad3952bcc59d208c76baba4dcef340ee4239416bd760d6fec27f9a16228f8  $EN_FA_DEST/model.enfa.intgemm.alphas.bin" | sha256sum --check
fetch_reverse_model "vocab.enfa.spm"
