# V0.2 investigation · 24 December 2026

## Verified locally

The owner-provided Desktop C4 export and read-only working copy have identical SHA-256
(recorded in the private index). The owner's baseline associates it with SMEG5.1.F.R4,
CD 25583. The archive alone cannot authenticate that association or resolve NAV vs AUDIO_BT.
Ten SPY files include four maps, three diagnostic archives, two logs and one trace.
Only the symbol tables were decompressed for analysis. No installed-build image supplied. See [later reference pass](reference-54.md).

All 98,524 rows parsed. GNU c++filt changed 71,932 spellings. Overlapping keyword matches
among T/t/W/w rows were UI 1,562, CAN 881, D-Bus 1,426, diagnostics 1,752,
filesystem 1,467 and telemetry 551. These include aliases, weak symbols and unrelated
matches such as animation speed. They are search aids, not counts of callable functions.
The following observations come from inspecting demangled names and signatures.
No addresses, raw maps or target code are included.

| Observed in owner maps | Inference | Verification still needed |
|---|---|---|
| OSD font metrics, text and box lists, variable text, print, draw-all, hide and clear operations | A shared overlay could render diagnostic text | Trace callers from a known diagnostic screen, ownership, clipping, priority and lifetime |
| Panel creation/show/hide timing, Qt widget painting and painter primitives | A separate panel may reuse an OEM drawing surface | No unambiguous basic panel entry identified. Check resource registration, focus, back navigation and UI thread |
| CAN message classes for BSI temperature/level and slow data, fluid getters and change tests | Candidate upstream cached data | Determine variant, update cadence and invalid sentinels |
| Vehicle info D-Bus server getter with paired short/boolean fields and change notification, HMI client received-state and getter methods | Inspect the client cache first | Prove absence of requests or writes, field order, units, validity, age and availability. Boolean meaning unknown |
| Spy copy callback, removable directory resolution, USB and NAND storage classes | Selective USB export plausible | Exact source list, side effects and mount layout require target binary |

No proof of engine RPM, oil temperature, vehicle speed scaling or battery voltage from
this pass. The earlier baseline's voltage lead remains unresolved.

## Backup decision

**No complete stock read-only backup method verified.** On [5.43 NAV](https://github.com/KRoperUK/smeg-plus-patches/blob/2ec92a1c8fa98ec1f3303b059e4fda33f3f37e91/docs/CHEATCODES.md)
the spy callback resolves removable storage, creates a timestamped SPY directory and
copies selected traces, temporary spy files, packaged maps and calibration-related files.
This fits the observed export shape. The export provides no evidence of raw flash coverage.
There is no basis to treat another build's extended export as stock functionality.

[Platform notes](https://github.com/bousqi/SMEG_PLUS/blob/079407c9a693a3363c190492993ae39c41d0cf99/README.md)
and [VxWorks notes](https://github.com/bousqi/SMEG_PLUS/blob/079407c9a693a3363c190492993ae39c41d0cf99/VXWORKS.md)
suggest raw bootloader (U-Boot candidate) and OS regions outside mounted filesystems,
plus /romfs, /SYSTEM, /SYSTEM_DATA, /SYSTEM_TMP_DATA, /USER_DATA and /USER_DATA_BACKUP.
These are candidate mounts only. Physical NAND boundaries, SD placement, redundancy,
ECC and bad-block handling are unknown. [Later database research](https://github.com/KRoperUK/smeg-plus-patches/blob/2ec92a1c8fa98ec1f3303b059e4fda33f3f37e91/docs/DATABASES.md)
distinguishes system SQLite defaults from live user databases. A stock package cannot
be presumed to restore pairing, calibration, configuration or personal settings.

1. Request authorized service documentation for read-only acquisition, original media,
   configuration export and recovery independent of a functioning application.
2. Require coverage of boot, OS, persistent volumes, unit-specific data and any separate
   nonvolatile storage. For raw captures document geometry, spare area and ECC policy.
3. Compare independent reads under stable conditions, account for mutable regions,
   hash each component and retain two separately stored private copies.
4. Require a qualified bench restoration report for matching hardware, with boot,
   configuration and OEM function checks. No recovery procedure has been exercised.
   Do not rely on USB update detection after boot failure.

## Display decision and tests

Use one passive page with a snapshot adapter and an explicit exit via OEM navigation
if validated later. Prefer a panel over modifying shared diagnostic state. A future adapter
must preserve warnings and release the display immediately when preempted. No overlay
hooks, IPC, bus access or firmware changes in the prototype.

Open prototype/index.html locally. Pause freezes simulated time. Simulate faults changes
speed to stale and Fluid A to invalid. Fluid B remains unknown. Limits and the two-second
freshness threshold are illustrative. No physical dimensions or OEM compatibility implied.

WSL Python 3.12.3 and binutils 2.42 passed three synthetic tests including duplicate
addresses and failed rebuild preservation. LLVM 23.1.6 decoded synthetic big-endian
PowerPC nop and blr. Node 24.15.0 passed three simulator tests. Headless Chromium
153 rendered four cards after 500 ms. No target execution, vehicle or bench tests.
