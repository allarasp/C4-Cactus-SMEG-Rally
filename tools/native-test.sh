#!/usr/bin/env bash
# Build from local Rust sources only. No target SDK, deployment or device access.
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/ghidra-env.sh
out="$PWD/work/native"
mkdir -p "$out"
export CARGO_TARGET_DIR="$out/host"
cargo test --locked --offline --manifest-path native/Cargo.toml
cargo run --quiet --locked --offline --manifest-path native/Cargo.toml --bin fixture_pixels > "$out/host.bin"
sysroot=$(rustc --print sysroot)
src="$sysroot/lib/rustlib/src/rust/library"
host=$(rustc -vV | sed -n 's/^host: //p')
bin="$sysroot/lib/rustlib/$host/bin"
target=powerpc-wrs-vxworks
support="$out/$(rustc -vV | sed -n 's/^commit-hash: //p')"
mkdir -p "$support"
flags=(--target "$target" --crate-type rlib --edition 2024 -Cpanic=abort -Copt-level=1)
if [[ ! -f "$support/libcore.rlib" || ! -f "$support/libcompiler_builtins.rlib" ]]; then
    rustc "${flags[@]}" --crate-name core "$src/core/src/lib.rs" -o "$support/libcore.rlib"
    rustc "${flags[@]}" --crate-name compiler_builtins --extern core="$support/libcore.rlib" \
        --cfg 'feature="compiler-builtins"' "$src/compiler-builtins/compiler-builtins/src/lib.rs" \
        -o "$support/libcompiler_builtins.rlib"
fi
rustc --edition 2021 --target "$target" --crate-type lib -L "$support" \
    -Cpanic=abort -Crelocation-model=static -Copt-level=s --emit=obj native/panel.rs -o "$out/panel.o"
"$bin/llvm-nm" -u "$out/panel.o" > "$out/undefined.txt"
if [[ -s "$out/undefined.txt" ]]; then
    cat "$out/undefined.txt" >&2
    exit 1
fi
"$bin/rust-lld" -flavor gnu -m elf32ppc -e rally_probe -o "$out/panel.elf" "$out/panel.o"
readelf -hWr "$out/panel.o" > "$out/object.txt"
if [[ ${1:-} == --compile-only ]]; then
    "$bin/llvm-nm" --defined-only "$out/panel.elf" > "$out/exports.txt"
    exit 0
fi
"$GHIDRA_HOME/support/analyzeHeadless" "$out" Native -readOnly \
    -import "$out/panel.elf" -processor PowerPC:BE:32:default -noanalysis \
    -scriptPath "$PWD/tools/ghidra" -postScript RallyTest.java \
    "$PWD/native/frames.txt" "$out/frames.txt" "$out/host.bin" > "$out/emulation.log" 2>&1
grep 'PASS native probe' "$out/emulation.log"
cat "$out/frames.txt"
