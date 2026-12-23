#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LIBS="$ROOT/app/libs"
ASSETS="$ROOT/app/src/main/assets/fa-en"
mkdir -p "$LIBS" "$ASSETS"

fetch_verified() {
  local url="$1" destination="$2" expected_sha="$3"
  local temporary="${destination}.download"
  echo "Preparing $(basename "$destination")"
  curl --fail --location --silent --show-error --retry 3 "$url" -o "$temporary"
  echo "$expected_sha  $temporary" | sha256sum --check --status
  mv "$temporary" "$destination"
}

fetch_verified \
  "https://github.com/yinvoke/foxlet-translate/releases/download/v0.5.0/foxlet-v0.5.0.aar" \
  "$LIBS/foxlet-v0.5.0.aar" \
  "5dbb384907d69c2aba129fd15dba30dda94ede0fa556dc6a167d041ee479ec0e"

BASE="https://firefox-settings-attachments.cdn.mozilla.net/main-workspace/translations-models"
fetch_verified "$BASE/7b4ebd8f-771e-4324-86b4-17c6fb7d34fc.bin" "$ASSETS/lex.50.50.faen.s2t.bin" "4828cb060bd4375f8aabb85fed39c18aca52b738838394546f2ddbf707a6f28e"
fetch_verified "$BASE/f4aff749-de66-43df-864e-0593eb932a5a.bin" "$ASSETS/model.faen.intgemm.alphas.bin" "aa326306c177e11129de5bfeba518abc499c0b6005492766748a9c9ea6f4c712"
fetch_verified "$BASE/b6d1420e-9622-4f1f-8997-6731d8a9fd73.spm" "$ASSETS/vocab.faen.spm" "bf36943053883d6c0fc98c2985f676a0a37042e796bad0e3df0a813d9d5393f4"

echo "Offline translation engine and Persian→English model are ready."
