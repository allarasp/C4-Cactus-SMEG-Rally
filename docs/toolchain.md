# Toolchain (WSL)
Install Git, Python 3, binutils (c++filt), Java/Ghidra separately from trusted official sources. Python inspector needs only standard library.

Run from repository:
```bash
bash tools/bootstrap.sh
python3 -m unittest discover -s tests -v
python3 tools/inspect_spystore.py private/autorun.zip
sha256sum private/autorun.zip
```
The bootstrap clones research repositories into ignored vendor/ and prints exact HEADs. It never executes upstream code, installs dependencies or updates existing checkouts. Inspect licenses, README and dependencies before use; pin reviewed commit IDs in future work. Clone was not executed in this session because GitHub HTTPS validation failed in the execution environment.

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
4. Create local mapping of symbols and classes by analyzing gz text; use c++filt locally. Inspect the base and BSP separately, cross-check address ranges. Keep generated Ghidra project private.
5. Find read-only cached vehicle state and validity flags; determine how the diagnostic OSD and basic panel draw. Test synthetic UI fixture first. No on-car flash.
