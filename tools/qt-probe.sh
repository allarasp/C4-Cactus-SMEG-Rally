#!/usr/bin/env bash
# Requires the previously imported, unmodified AUDIO_BT0 reference program.
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/ghidra-env.sh
umask 077
"$GHIDRA_HOME/support/analyzeHeadless" "$PWD/private/gh" Raw \
    -process AUDIO_BT0 -readOnly -noanalysis -scriptPath "$PWD/tools/ghidra" \
    -postScript QtProbe.java "$PWD/private/ref-review/AUDIO_BTabs_symbols_base.txt" \
    >private/qtcheck.log 2>&1
grep 'PASS 4 Qt colors, 16 Qt hit tests, 3 HMI time getters' private/qtcheck.log
