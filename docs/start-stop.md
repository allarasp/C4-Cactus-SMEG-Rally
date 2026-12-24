# Start & Stop preference study · 24 December 2026

**No supported way to retain ECO OFF across ignition cycles was identified.**
The local E3 guide documents manual deactivation. It gives no evidence that
the selection persists. Neither automatic reset nor retention on this particular
vehicle can be concluded from the available material. No live feature is proposed.

## Evidence and scope

The owner archive digest matched the private 5.1.F.R4 CD 25583 index. The
[reference inventory](reference-54.md) passed verification with no differences.
Comparisons below use exact unique global text names within corresponding
base maps. Only 5.4.B.R8 AUDIO_BT supplied binary evidence. No address transfer.

- **Owner guidance.** The reference package contains an E3 Audio BT Qt resource.
  Its English and French Start & Stop topic 419367, revision 4, describes the
  Driving assistance button and its confirmation lamp. English warning-lamp
  topic 407431 distinguishes the cluster ECO lamp during engine standby from
  brief flashing in special cases. A flashing lamp alone cannot diagnose a fault.
  The trip section 54533 says the elapsed STOP timer resets at ignition.
  That sentence covers the counter only. No reactivation sequence or persistent
  default is established by these pages. They may differ from the installed guide.
- **Status and display.** The two maps share nine Stop & Start data functions,
  eleven timer proxy functions and nineteen dedicated LED state functions.
  Reference getter names, diagnostic strings and candidate address pairs link
  the combined Stop & Start/hybrid message to a vehicle abstraction, vehicle
  information D-Bus service and HMI client. Data includes availability and
  elapsed hours, minutes and seconds. The trip proxy reads these values.
  Elapsed time, availability, engine standby and deactivation are distinct.
- **Indicator and ignition.** The drive indicator logic references network
  LED status, validity and key state. The display listener references a system
  proxy's ignition-off check, vehicle information and ECO display eligibility.
  The drive network separately updates vehicle status from a getter. These
  are static associations. The exact upstream ignition source, signal values
  and event ordering remain unresolved. Screen startup cannot establish ignition.
- **Loss of status.** Indicator transitions include off, on, blinking and
  degraded states. Missing-message and degraded-timer handlers reference
  state changes. No precise lamp mapping to fault codes was verified.
  Preserve the manufacturer's warnings and diagnosis. Never treat missing,
  invalid or delayed status as permission to act.
- **Preference search.** Reference strings describe switch presence, family
  and priority. A feature-allowed check gates availability. None proves a
  saved driver preference. A byte-string search for STT, StopAndStart,
  ECO_OFF and STOP_START key variants found no matching keys in the 29 SQLite
  seeds per branch. No obvious save, restore or default function surfaced
  among STT text labels. This limited search can miss encoded or numeric keys,
  live configuration and settings held elsewhere.

## Ownership and feasibility

Local PSA-RE checkout b4f092cd, AEE2010.full HS.HS1 descriptions, attributes
engine stopping and restart information to the engine ECU and coordination
with the gearbox to the BSI. This supports a distributed powertrain function.
It does not establish the exact architecture on the owner's ETG6. Some network
variants have inconsistent sender descriptions. SMEG appears to present the
driver interface and reflect network feedback. Which ECU arbitrates a driver
inhibit request, stores a latch or clears it at ignition remains unknown.

The supported option evidenced here is the original manual interface.
A browser reminder can retain a preference without touching any ECU. An actual
persistent vehicle setting would require manufacturer documentation for the
specific vehicle and software, including permitted defaults, fault handling,
manual override, and confirmation that normal restart and inhibition rules
are preserved. A simulated button press at startup would amount to automatic
control and is outside the prototype. No engine firmware change, coding,
diagnostic action, bus connection or automatic retry is included.

## Regulatory scope

The bundled guide relates the feature to fuel use and emissions. No applicable
approval record or current jurisdiction-specific legal text was available
offline. No conclusion about legality, inspection or approval follows from the
presence of a factory button. Before any live proposal, verify local modification
and inspection rules and the manufacturer's applicable emissions approval
conditions, particularly whether a retained default is covered. Separate owner
approval would still be required. No vehicle test is needed for this study.

## Simulator and checks

Open prototype/index.html locally. Rally Settings stores only a reminder in
browser storage when permitted. File URL persistence depends on the browser.
Selecting No reminder removes the stored choice when storage is available.
No preference is read into the simulated vehicle state.

1. Choose ECO OFF and load the enabled sample. A difference is displayed.
2. Simulate manual deactivation and reactivation. Neither changes the preference.
3. Start a new ignition cycle. Status becomes unknown until a sample is loaded.
4. Load a fault. Manual simulation is disabled. A new sample replaces the
   fixture only. No real fault can be read, hidden or cleared.

The enabled sample is an example, not a claim about the ignition default.
Run `node --test tests/*.test.js` and `python3 -m unittest discover -s tests`.
Node 24.15.0 passed eight tests and Python 3.12.3 passed seven. Chromium 153
exercised preference storage, manual selection, ignition reset and fault display.
