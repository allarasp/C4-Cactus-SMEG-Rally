#!/usr/bin/env bash
# Requires the previously imported, unmodified AUDIO_BT0 reference program.
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/ghidra-env.sh
umask 077
python3 - <<'PYTHON'
from tools.viewer.build import ROOT, embedded_pngs
folder = ROOT / "private"
icon = next(embedded_pngs((folder/"ref-review/AUDIO_BT0").read_bytes()))
(folder/"qt-input.png").write_bytes(icon)
PYTHON
"$GHIDRA_HOME/support/analyzeHeadless" "$PWD/private/gh" Raw \
    -process AUDIO_BT0 -readOnly -noanalysis -scriptPath "$PWD/tools/ghidra" \
    -postScript QtProbe.java "$PWD/private/ref-review/AUDIO_BTabs_symbols_base.txt" \
    "$PWD/private/qt-input.png" "$PWD/private/qt-output.png" \
    >private/qtcheck.log 2>&1
grep 'PASS 4 Qt colors, 16 Qt hit tests, 3 HMI time getters' private/qtcheck.log
grep 'PASS 256 Qt pixel reads' private/qtcheck.log
