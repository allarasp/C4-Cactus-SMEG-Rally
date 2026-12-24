#!/usr/bin/env bash
set -euo pipefail
if command -v llvm-objdump >/dev/null; then
    bindir=$(dirname "$(command -v llvm-objdump)")
else
    bindir="$HOME/.rustup/toolchains/nightly-x86_64-unknown-linux-gnu/lib/rustlib/x86_64-unknown-linux-gnu/bin"
fi
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
printf '\x60\0\0\0\x4e\x80\0\x20' > "$tmp/test.raw"
"$bindir/llvm-objcopy" -I binary -O elf32-powerpc --rename-section .data=.text,alloc,code,contents "$tmp/test.raw" "$tmp/test.o"
"$bindir/llvm-objdump" -d "$tmp/test.o" | tee "$tmp/result"
grep -qw nop "$tmp/result"
grep -qw blr "$tmp/result"
