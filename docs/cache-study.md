# Reference HMI cache and offline tests · 24 December 2026

This pass supersedes the unknown fluid labels and timeout status in the
[first reference review](reference-54.md). Input provenance and hashes are there.
Only SMEG5.4.B.R8 AUDIO_BT code was emulated. SMEG5.1.F.R4 CD 25583 evidence
is limited to the owner's export. The private file inventory matched throughout.

## What the eight bytes mean

The in-memory HMI snapshot uses PowerPC big-endian order. Offsets below
are relative to the snapshot. They do not describe a D-Bus packet or CAN frame.

| Bytes | Interpretation | Evidence |
|---|---|---|
| 0–1 | Signed oil temperature value | Temperature/level message getter and oil diagnostic label |
| 2 | Oil validity, 1 valid and 0 invalid | Comparison result stored separately |
| 3 | Unassigned padding | Setter skips it, getter copies it |
| 4–5 | Signed water temperature value, interpreted as engine coolant | Slow BSI message getter and water diagnostic label |
| 6 | Water validity, same convention | Independent comparison |
| 7 | Unassigned padding | Setter skips it, getter copies it |

The two data sources use the same conversion. Subtract 40 from an unsigned
input byte. Values 0 through 254 yield −40 through 214 with flag 1. Input 255
yields 215 with flag 0. Suppress the value on an invalid flag. The vehicle
abstraction also initializes both fields to 255 with cleared flags before
obtaining readings. There is no freshness timestamp in these eight bytes.
Do not infer synchronized sampling, sensor availability or degrees Celsius on
the owner's car. The precise oil sensor location remains unknown.

The diagnostic string references were independently located in all three
reference branches. Their French field labels distinguish oil from water.
The original maps share the named getters, but cannot prove identical layout.

## Data path and emulation boundary

1. BSI temperature/level and slow-message getters have separate change checks.
   The vehicle abstraction references both getters. The D-Bus server copies
   signed short, boolean, signed short, boolean into its result.
2. Change notification code references client collection and locking. The HMI
   setter stores those four fields and references a message dispatch routine.
   The separate received-state getter copies four halfwords and returns zero.
   The active getter also references service lookup and locks. Prefer a local
   snapshot only after proving lifecycle, threading and freshness semantics.
3. Ghidra tested both arithmetic blocks, the server field transfer, the HMI
   setter stores and the complete received-state getter including return.
   The harness supplies synthetic memory between stages. It does not emulate
   the network, locks, D-Bus transport, dispatch, scheduling or hardware.
   No existing display subscriber to this cache was proven.
4. The fast-message speed getter with a flag combines two bytes and performs
   unsigned integer division by 100. Its flag follows a separate input bit
   except that 65535 forces zero. A synthetic arithmetic check over all 65,536
   inputs agreed with integer division. Sixteen emulated cases covered both
   bit states and boundary values. The physical unit and flag semantics need
   independent validation. The simulator still generates its own speed.

Searches of installed text names and reference strings found reverse detection
and engine status. No reliable RPM, boost, current forward ratio, steering angle
or acceleration getter emerged. Turbo file search and geometric angles were
false matches. Drive temperature signatures also include outside temperature,
which should not be substituted for either fluid channel.

## Page and standalone feasibility

Reference address pairs suggest trip-computer page constructors add text via
the HMI panel item API. Parent assignment references registration. Panel refresh
references touch messages. The OSD text list points to a renderer using GL
vertices and texture coordinates. Qt application and widget symbols coexist,
but no evidence shows that these OEM panels are ordinary Qt widgets.

The most promising design is an OEM-managed, dismissible trip-style panel
reading an immutable snapshot. Keep paint independent of acquisition. Require
warning priority, immediate return to climate/radio, bounded work and explicit
stale states. No panel registration changes were made. A separate application
would need a documented loader, ABI, resource limits, display arbitration,
input ownership and clean shutdown. Module loader symbols alone establish none
of these guarantees. A host-side simulator remains the only tested standalone
implementation. Ghidra's instruction emulator was sufficient for local tests.
No qemu-ppc executable was available and no VxWorks boot was attempted.

## Backup follow-up

Reference backup-directory candidates occur in database path and configuration
CRC handling. The refresh copy path references calibration storage and file
copying. Several partition recovery routines reference reboot handling. These
are unsuitable as read-only export candidates. No verified path from stock
SPYSTORE to complete raw storage acquisition emerged. The reference scan can
miss indirect calls. Keep the [recovery gate](firmware.md) closed.

## Reproduction and limits

Ghidra 11.4.2, OpenJDK 21, LLVM 23.1.6, Python 3.12.3, Node 24.15.0 and
Chromium 153. From the repository with the existing private projects, run

```bash
source tools/ghidra-env.sh
headless="$GHIDRA_HOME/support/analyzeHeadless"
project="$PWD/private/gh"
review="$PWD/private/ref-review"
"$headless" "$project" Raw -process AUDIO_BT0 -readOnly -noanalysis \
  -scriptPath "$PWD/tools/ghidra" -postScript FluidCheck.java "$review/AUDIO_BTabs_symbols_base.txt"
python3 -m unittest discover -s tests
node --test tests/telemetry.test.js
```

Check all three PASS lines and the log for script errors. The test pins the program
and map hashes and assumes the original import base. Results were 512 conversions,
256 paired server/setter/getter checks and 16 speed checks. Seven Python and
five Node tests passed. Chromium rendered oil and coolant in simulation.

The following operations update only the private Ghidra analysis database.
The three previously interrupted analyses succeeded with a 900-second limit.

```bash
for module in db_dwnl_gl.out upgrade.out upgrade_256.out; do
  "$headless" "$project" Reference -process "$module" -analysisTimeoutPerFile 900
done
"$headless" "$project" Reference -process db_dwnl_gl.out -noanalysis \
  -scriptPath "$PWD/tools/ghidra" -postScript NavReferences.java "$review"
```

GNU readelf 2.42 identified three external PowerPC absolute data relocations
with addend 8 into two C++ RTTI tables. The pinned NAV BSP map and image
resolve the table starts and show in-range first function pointers. The script
verified and saved three primary analysis references to the computed targets.
These targets are in the separate BSP image. No ELF bytes were patched.
Original loader diagnostics remain. This is a static resolution only. Ghidra
reported 105 unresolved external symbols in the NAV database module and 189
per updater without external libraries. Full runtime linking remains untested.
