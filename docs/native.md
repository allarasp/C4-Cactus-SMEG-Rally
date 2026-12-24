# V0.3 offline PowerPC prototype

The first native milestone is a freestanding renderer with a C calling
interface. It runs under instruction emulation on synthetic snapshots.
It has no VxWorks task entry, loader integration, Qt dependencies, CAN,
IPC, filesystem access or vehicle adapter. Keep both generated binaries on
the development host. No VxWorks 6.7 compatibility or hardware test is claimed.

## Reproduce

From the checkout on WSL x86-64, use the [local Ghidra setup](toolchain.md)
and an installed Rust nightly with rust-src, Cargo, LLVM tools, rust-lld and
GNU readelf. The test needs no firmware files and no network access.

```bash
bash tools/native-test.sh
```

Open work/native/frame-0.png through frame-4.png or read work/native/frames.txt.
The PowerPC code formats the text and rasterizes 120 × 48 monochrome pixels.
The Java harness scales the rows and adds color for desktop inspection.
No browser is required. The HTML simulator remains available for interaction.

Tested on rustc 1.102.0-nightly (852931e6d), LLVM 23.1.6, binutils 2.42,
Ghidra 11.4.2 and OpenJDK 21. The Rust powerpc-wrs-vxworks tier-3 target uses
a 32-bit big-endian layout. Cargo's build-std resolution required uncached
packages. The script instead compiles core and compiler builtins directly
from the installed compiler's matching source and caches them by compiler
revision. Host Cargo tests run locked and offline. No downloaded crate runs.

## Mock interface

The caller supplies an immutable 11-byte snapshot, a disjoint 128-byte text
buffer and a per-frame display grant. The renderer returns the number of ASCII
bytes written. The raster stage takes that text buffer, a separate 720-byte
output and another grant. Each stage returns zero without writing unless its
grant equals one. The caller must discard old frames on revocation.

| Mock bytes | Meaning |
|---|---|
| 0, 1 | Oil quality and synthetic raw temperature |
| 2, 3 | Coolant quality and synthetic raw temperature |
| 4, 5–6 | Speed quality and big-endian hundredths |
| 7, 8 | Reverse quality and boolean |
| 9, 10 | ECO quality and display scenario |

Quality 0 means unknown, 1 usable, 2 stale and all others invalid. The fixture
producer supplies quality. The renderer has no clock. For temperatures, subtract
40 and reject 255. Speed uses integer division by 100 and rejects 65535.
The 655 km/h edge fixture exercises arithmetic only. Physical units are
illustrative. Reverse inactive says nothing about a particular forward gear.

ECO scenarios 0–3 mean off, enabled, standby and fault **only in this mock**.
No vehicle code mapping is assumed. The [Start & Stop reminder](start-stop.md)
remains independent. No automatic control, setting replay or fault clearing.
The fixtures describe only the simulator. They are neither bus
packets nor an OEM memory layout.

## Tests and evidence

- Two host tests check expected text, layout, glyph coverage, quality handling
  and grants. Ghidra ran the arithmetic probe plus five text and bitmap fixtures.
  The harness checked return via link register, stack restoration, read-only
  inputs, output boundaries, exact text, 3,600 bitmap bytes against host output
  and withheld grants. The host raster oracle shares source with PowerPC.
  Independent expected text and glyph tests complement that comparison.
- A separate read-only [reference harness](cache-study.md) reran 512 fluid
  conversions, 256 paired cache checks and 16 speed cases and now also checks
  256 synthetic inputs each for reverse detection and Start & Stop availability.
  The AUDIO_BT 5.4 extraction blocks yield one bit and two bits respectively.
  The latter cannot by itself establish the button state or engine standby.
  No original code or labels are linked into the prototype.
- Python 3.12.3 passed seven tests and Node 24.15.0 passed eight. The LLVM
  PowerPC smoke test passed. The private review inventory had zero differences.

## Format and loader comparison

The native object is System V ELF32 MSB PowerPC ET_REL with zero undefined
symbols. rust-lld links a separate ET_EXEC solely for Ghidra. The probe entry
expects a harness caller. The test sets an aligned stack, passes arguments
in r3 through r5 and checks the result in r3. No Wind River SDK, wr-c++
linker, target startup routines or VxWorks 6.7 runtime were used.

The reference modules are also ELF32 MSB PowerPC relocatables. The combined
sample uses ADDR16_HA, ADDR16_LO, ADDR32, REL24 and REL32 PowerPC relocations.
The native object uses the first four. Similar ELF metadata cannot verify
calling conventions across compilers, small-data registers, floating-point
ABI, C++ object layout, exceptions, runtime initialization or loader policy.

Run `python3 -m tools.module_audit private/ref-review` on the existing local
inventory. The counts below exclude the anonymous ELF null entry and compare
distinct undefined names with the same package branch's maps.

| Reference module | Unique imports | BSP matches | Base matches |
|---|---:|---:|---:|
| Diagnostic export, each branch | 9 | 7 | 2 |
| Update plugin | 140 | 77 | 63 |
| Update library | 34 | 34 | 0 |
| Main updater, both variants | 230 | 230 | 0 |
| NAV database module | 111 | 111 | 0 |

All names matched somewhere. This does not resolve the actual runtime bindings
or supersede Ghidra's unresolved import reports. The export module references
memory and string routines, C++ allocation and application services. A match
in a map does not prove a symbol is exported at the right time.

## UI coexistence and simulation limits

Reference address-pair scans associate both trip-only and hybrid/trip manager
constructors with parent thread assignment, secondary view listeners, layouts,
buttons, pictures and text. Destructors reference the common manager. Panel
message checks separate public and private handling. Widget registration,
state switching and refresh are present. Qt event, visibility, paint and close
methods coexist with these classes. No direct QWidget inheritance or supported
extension point was established. The diagnostic OSD uses shared GL state.

Prefer a future OEM-managed trip page with explicit acquisition and loss of
display ownership. Create and release UI resources on the verified owner thread,
take a bounded snapshot, yield to warnings, climate, radio and reverse views,
and stop updates on exit. The mock grant tests only refusal to draw. It cannot
establish actual focus, priority, latency, thread affinity or resource cleanup.

A fuller offline model can replay snapshots and lifecycle events. Whole-unit
emulation still lacks a validated board model, boot and device initialization,
interrupt and scheduler behavior, D-Bus peers and graphics stack. Instruction
tests isolate the renderer without claiming to reproduce those systems.

## Open research

Further searches across the original maps for engine speed, gearbox ratio,
boost pressure, steering and acceleration terms returned no reliable getters.
Engine status, reverse and graphical angles are inadequate substitutes.
The backup search again found partition handling and partial database services.
A full-device export was not established by the module import evidence.
Retain the [recovery gate](firmware.md). No installation or hardware test is proposed.
