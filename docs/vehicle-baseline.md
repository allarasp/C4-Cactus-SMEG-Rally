# Vehicle baseline — 2026-12-24
Source: owner photographs, registration details, read-only Delphi and SPYSTORE inspection. No VIN, serial number, raw dumps or personal data included. Diagnostic observations are not service specifications.

| Component | Recorded identification | Evidence / confidence |
|---|---|---|
| Vehicle | Citroën C4 Cactus 2014, 1.6 e-HDi 92, 68 kW, 6-speed ETG6 | owner; exact engine code needs confirmation |
| Infotainment | SMEG5.1.F.R4, CD 25583, 2014-02-21; BT 1.2.0; GUI 30.10 | system info and SPYSTORE report |
| UI | ESSENTIEL; Harmony version 10 | SWINFO |
| Navigation | likely absent | owner; GPSINFO unsupported, not proof |
| Engine ECU | Bosch EDC17C10; 9666077280 / 9666729580; SW ref 918458; DE.02; family Branche 3 | Delphi part refs; model cross-reference |
| Transmission | Magneti Marelli CFC300P, 9666883580, SW ref 918879, 02.06 | Delphi |
| ABS/ESP | 9810293280 / 9805709680, SW ref 918117, diag 0B, manufactured 2014-09-22 | Delphi; parts cross-reference suggests ATE MK100 rather than reported Bosch 8.1 |
| Climate / cluster | Valeo ACC / Continental | Delphi C4 profile, provisional |
| BSI | exact variant unknown | Delphi C4 profile, provisional |

Hardware: VxWorks and PowerPC indicators, Qt and D-Bus symbols observed in the owner's export. MPC5121e and 512 MB are plausible from independent platform documentation and memory readings, not confirmed by board inspection. HWINFO voltage ~11.6 V (earlier), fan PWM 0, board temp 7 C. SYSMON: CPU RAM 359452 KB free (78%, 7% fragmented), GPU RAM 19956 KB free (81%). Four displayed load values 28/9/14/49% are not four cores; intervals not confirmed. NAND and SDCard counters are displayed; card presence unconfirmed.

## Read-only export
SPYSTORE worked, four compressed symbol files (counts from prior local inspection: 69,314 base; 6,755 application; 22,441 BSP; 14 light, total 98,524 lines, not necessarily unique functions). Also logs, traces and diagnostic TAR archives. This is NOT a complete flash or configuration backup. HWINFO/SWINFO/SYSMON worked; ZAINFO/GPSINFO did not. No raw names or addresses are published here; inspect local maps in private storage.

## Delphi observations
Delphi DS150E 2014 Release 2 (2.14.2.2), selected C4 [11-] profile, NOT Cactus. Some plausible readings, but decoding must be independently validated. Snapshot values from different moments, not synchronous.

| Signal | Example reading | Delphi group | Status |
|---|---:|---|---|
| RPM | 793 rpm | engine 3 | candidate |
| Rail pressure target / actual | 300 / 302 bar | engine 5 | candidate |
| Injection quantity | 8.10 mg/injection | engine 5 | candidate |
| Fuel temperature | 7 C | engine 5 | candidate |
| Coolant | 44 C | engine 6 | candidate |
| MAP-like pressure target / actual / atmospheric | 1000 / 764 / 1005 mbar | engine 14 | scaling/type unverified |
| Intake / MAF temperature | 15 / 12 C | engine 15 | candidate |
| Turbo solenoid | 92% | engine 17 | candidate |
| Battery | 14.6 V | engine 33 | candidate |
| Accelerator pedal | 0% | engine 38 | candidate |
| Actual gear / vehicle speed | N / 0 km/h | engine 40 | candidate |
| Oil pressure / level signal | OK / 0 mV | engine 44 | status only; level unknown |
| Front wheels average | 0 km/h | gearbox 8 | candidate |
| Auto mode | Yes | gearbox 9 | candidate |
| Torque / driver requested | -2 / -42 Nm | gearbox 11 | signed semantics unverified |
| Clutch state / hydraulic pressure | Clutched / 41 bar | gearbox 15 | candidate |
| Gear selection axis target / actual | 39 / 39 deg | gearbox 16 | candidate |
| Clutch biting/open position | 5.94 / 10.17 mm | gearbox 19 | candidate; not wear diagnosis |
| Gear selector / engaged | N / intermediate | gearbox 21 | candidate |
| Four wheel speeds | 0 km/h | ABS 4 | candidate |
| Lateral / longitudinal acceleration | -0.4 / 0 m/s² | ABS 6 | unverified |
| Yaw rate | -27 with displayed deg/s² | ABS 6 | suspect units/value |
| Brake pressure | 0 bar | ABS 7 | unverified |
| ABS supply voltage | 25.5 V | ABS 3 | implausible |
| Clutch pedal | 255% | ABS 8 | invalid |
| Steering angle | 5773.5 deg; faulty/not calibrated | ABS 16–19 | invalid/unconfirmed; don't calibrate with wrong profile |

ISS indicated no engine, gearbox, brake, instrument or climate DTCs but reported BSI and SRS faults. Given incorrect profile, retain originals privately and recheck with correct diagnostic equipment; do not clear them or treat this as proof of safety. No on-road test until safety issues assessed.

## Signal availability tiers
1. Local symbol evidence: vehicle speed, fluid temperature/level, consumption/trip, start-stop status, voltage-related functions. Symbol names alone do not prove live availability or scaling.
2. Delphi candidates above: ECU diagnostic access does not prove passive Comfort CAN access.
3. Not verified: oil temperature, numeric oil pressure, all steering/acceleration/torque scaling, engine load, DPF, actual gear during driving, CAN identifiers and refresh rate.
4. Planned: read existing cached data if validated; never send control frames. Separate source, validity and age for each signal, label estimated power (torque × RPM / 9550 kW) as estimate. Use synthetic data for prototypes.

Part evidence: https://originalecu.com/file/1a0bwif-citroen-berlingo-1-6-90hp-bosch-edc17c10-9666077280-9666729580 and https://ecu.eu/citroen/abs-asr-esp-control-unit/esp-mk100/citroen-9810293280-ate-10091539713-10022004544-150279.html (third-party cross-references, not firmware authorization).
