#!/usr/bin/env bash
# No network or vehicle interfaces. Use only the verified private Raw project.
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
source tools/ghidra-env.sh
out="$PWD/private/hmi"
mkdir -p "$out"
exec 9>"$out/session.lock"
flock -n 9 || { echo "Another emulator session is active." >&2; exit 1; }
log="$out/session.log"
mode=${1:---desktop}
case "$mode" in --desktop|--test|--smoke) ;; *) exit 2 ;; esac
mkdir -p work/hmi
if [[ $mode != --test ]]; then
    "$JAVA_HOME/bin/javac" -d work/hmi tools/desktop/SmegDesktop.java
fi
bash tools/native-test.sh --compile-only >"$out/build.log" 2>&1
echo "Starting Ghidra. Private trace: $log"
"$GHIDRA_HOME/support/analyzeHeadless" "$PWD/private/gh" Raw -process AUDIO_BT0 \
    -readOnly -noanalysis -scriptPath "$PWD/tools/ghidra" -postScript HmiSession.java \
    "$PWD/private/ref-review" "$out" "$PWD/work/native" "$PWD/work/hmi" "$mode" >"$log" 2>&1
grep 'PASS original OSD and Qt frame' "$log"
