# Toolchain (WSL)
Install Git, Python 3, binutils (c++filt), Java/Ghidra separately from trusted official sources. Python inspector needs only standard library.

Run from repository:
```bash
bash tools/bootstrap.sh
python3 -m unittest discover -s tests -v
python3 tools/inspect_spystore.py private/autorun.zip
sha256sum private/autorun.zip
```
The bootstrap clones research repositories into ignored vendor/ and prints exact HEADs. It never executes upstream code, installs dependencies or updates existing checkouts. Inspect licenses, README and dependencies before use; pin reviewed commit IDs in future work. Reviewed checkout revisions are listed below.

## Sources
- https://github.com/KRoperUK/smeg-plus-patches — primary research tooling, developed against 5.43.A.R2; documentation https://smeg.kroper.uk/ ; offline unpack/disassembly/individual function emulation references.
- https://github.com/bousqi/SMEG_PLUS — BSP, partition and image mapping references.
- https://github.com/vidarrt9/smeg-rce — architectural research; inspect locally as a reference only.
- https://github.com/NationalSecurityAgency/ghidra — disassembler/decompiler. Obtain official release.
- https://github.com/prototux/PSA-RE — PSA signal/diagnostic descriptions; applicability must be verified per ECU and bus.
- https://github.com/ludwig-v/arduino-psa-comfort-can-adapter — prior CAN work; not vehicle-ready code.

Upstream tooling (e.g. unpack.py, ppcdis.py, ppcemu.py) is only a candidate, not validated on target. Read actual checked-out documentation for command syntax. Individual function emulation does not boot VxWorks or reproduce display, D-Bus or CAN timing. No re-sealing or flash tools are required for V0.1.

## Next offline analysis
1. Obtain verified stock firmware (see firmware.md).
2. Inspect archive and find actual image layout; record file hashes.
3. Determine CPU endianness and confirmed load address before importing as raw image in Ghidra.
4. Compare the private index against confirmed section ranges per module before applying any labels.
5. Find read-only cached vehicle state and validity flags; determine how the diagnostic OSD and basic panel draw. Test synthetic UI fixture first. No on-car flash.

## Reproducing the December pass

Use Ubuntu 24.04 WSL with Python 3, GNU binutils, curl, LLVM tools, Node 24 and a
full JDK 21. The local machine had a system OpenJDK 21 runtime only. We staged
matching Ubuntu 21.0.13.1 packages with apt-get download (openjdk-21-jdk-headless
and openjdk-21-jre-headless) and dpkg-deb -x into vendor/java without installation.
This fallback relies on the system runtime's /etc/java-21-openjdk configuration.

```bash
python3 -m tools.index_symbols
bash tools/check-ppc.sh
node --test tests/telemetry.test.js
bash tools/stage-ghidra.sh   # once, pinned official ZIP and SHA-256
source tools/ghidra-env.sh
```

The index replaces private/symbols.sqlite after successful parsing. Query symbols by
member, kind, display and tags locally. Preserve raw names and member boundaries.
The source table stores the archive digest. Never paste results into public issues.
Only use trusted owner exports. The checker uses LLVM on PATH or the WSL Rust
nightly llvm-tools directory. Ghidra 11.4.2 staged and PowerPC:BE:32:default
definition checked statically. See [reference imports](reference-54.md) for subsequent headless testing. Keep projects under
private/ and choose the language and base only after image verification.

| Checkout reviewed | Revision | Scope and root license |
|---|---|---|
| smeg-plus-patches | 2ec92a1c8fa98ec1f3303b059e4fda33f3f37e91 | 5.43 NAV export and database documentation, MIT, check NOTICE |
| SMEG_PLUS | 079407c9a693a3363c190492993ae39c41d0cf99 | partition and BSP notes, no root license found |
| smeg-rce | e0a1d968ad18c2f6f4d6e85d8b8a9c9cc72f90a4 | iV1 terminology only, Unlicense, separate third-party rights |
| PSA-RE | b4f092cdd1f8001bb20d1d11861ddaf6c6c76ef2 | network reference, Apache 2.0 |

Compare bootstrap HEADs to this table before relying on findings. No vendor
code executed or incorporated. Root licenses do not grant rights to OEM assets.
