#!/usr/bin/env bash
# Clone research source only; don't execute or install upstream code.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
mkdir -p vendor private work
clone() {
  local url="$1" dest="$2"
  if [[ -d "$dest/.git" ]]; then
    [[ "$(git -C "$dest" remote get-url origin)" == "$url" ]] || { echo "Unexpected remote: $dest" >&2; return 1; }
  elif [[ -e "$dest" ]]; then
    echo "Refusing to overwrite: $dest" >&2; return 1
  else
    git clone -- "$url" "$dest"
  fi
  printf '%s %s\n' "$dest" "$(git -C "$dest" rev-parse HEAD)"
}
clone https://github.com/KRoperUK/smeg-plus-patches.git vendor/smeg-plus-patches
clone https://github.com/bousqi/SMEG_PLUS.git vendor/SMEG_PLUS
clone https://github.com/vidarrt9/smeg-rce.git vendor/smeg-rce
clone https://github.com/prototux/PSA-RE.git vendor/PSA-RE
echo 'Review source and licenses before running; no code was run from these repos.'
