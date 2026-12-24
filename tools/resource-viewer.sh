#!/usr/bin/env bash
# Open a local HTML file, never a network listener.
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
open=1
for arg in "$@"; do
    case "$arg" in
        --rebuild) rebuild=1 ;;
        --probe) bash tools/qt-probe.sh ;;
        --no-open) open=0 ;;
        *) echo "Use --rebuild, --probe or --no-open" >&2; exit 2 ;;
    esac
done
if [[ ! -s private/viewer/catalog.json || ${rebuild:-0} == 1 ]]; then
    mkdir -p work
    gcc -O3 -Wall -Wextra -Werror -fPIC -shared tools/viewer/texture.c -o work/texture.so
    python3 tools/viewer/build.py
fi
python3 - <<'PY'
import json
from pathlib import Path
folder = Path("private/viewer")
catalog = (folder/"catalog.json").read_text(encoding="utf8").replace("<", "\\u003c")
probe = Path("private/qt-output.png")
log = Path("private/qtcheck.log")
if probe.exists() and log.exists() and "PASS 256 Qt pixel reads" in log.read_text():
    (folder/"qt-output.png").write_bytes(probe.read_bytes())
    entry = ["Qt execution","AUDIO_BT","QImage · 16 × 16","qt-output.png",""]
    catalog = "[" + json.dumps(entry) + "," + catalog[1:]
template = Path("tools/viewer/index.html").read_text(encoding="utf8")
(folder/"index.html").write_text(template.replace("CATALOG_JSON",catalog),encoding="utf8")
PY
page="$PWD/private/viewer/index.html"
printf 'Local viewer: %s\n' "$page"
if (( open )); then
    if command -v powershell.exe >/dev/null && command -v wslpath >/dev/null; then
        winpath=$(wslpath -w "$page")
        powershell.exe -NoProfile -NonInteractive -Command "Start-Process -FilePath '${winpath//\'/\'\'}'"
    else
        xdg-open "$page"
    fi
fi
