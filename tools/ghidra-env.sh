# Source from Bash. Does not launch Ghidra.
export GHIDRA_HOME="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/vendor/ghidra_11.4.2_PUBLIC"
if [[ -x "$GHIDRA_HOME/../java/usr/lib/jvm/java-21-openjdk-amd64/bin/javac" ]]; then
    export JAVA_HOME="$GHIDRA_HOME/../java/usr/lib/jvm/java-21-openjdk-amd64"
    export PATH="$JAVA_HOME/bin:$PATH"
fi
test -x "$GHIDRA_HOME/support/analyzeHeadless" && command -v javac >/dev/null
