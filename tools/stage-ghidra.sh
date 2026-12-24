#!/usr/bin/env bash
# Stage a pinned upstream release locally. No installation scripts or launch.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p vendor work
archive=work/ghidra_11.4.2_PUBLIC_20250826.zip
test ! -e vendor/ghidra_11.4.2_PUBLIC
if [[ ! -f $archive ]]; then
    curl --proto '=https' --proto-redir '=https' -fLsS --retry 2 \
        "https://github.com/NationalSecurityAgency/ghidra/releases/download/Ghidra_11.4.2_build/${archive##*/}" -o "$archive.part"
    mv "$archive.part" "$archive"
fi
echo "795a02076af16257bd6f3f4736c4fc152ce9ff1f95df35cd47e2adc086e037a6  $archive" | sha256sum -c -
python3 - "$archive" <<'PY'
from pathlib import Path
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as archive:
    for item in archive.infolist():
        path = Path(archive.extract(item, "vendor"))
        if item.external_attr >> 16 & 0o111:
            path.chmod(0o755)
PY
grep -q 'PowerPC:BE:32:default' vendor/ghidra_11.4.2_PUBLIC/Ghidra/Processors/PowerPC/data/languages/*.ldefs
