# Development constraints
- Read docs/vehicle-baseline.md and docs/firmware.md before work.
- Work on the local, legally obtained, immutable target image and record SHA-256, variant and provenance. Do not mix addresses from versions.
- Offline analysis only for V0.1. No vehicle communications, flash, coding, actuator tests, DTC clearing, sensor spoofing or autonomous hardware tests.
- Do not use any existing patch until exact build and call sites have been independently validated.
- Prefer read-only interfaces to existing cached signal data; mark unknown, stale and invalid signals explicitly. Do not assume values accessible by Delphi are present on Comfort CAN.
- Preserve OEM functions. Keep all private files and vendor code outside tracked files. Do not distribute proprietary firmware/symbol maps or identifiers. Review git diff and list of staged files before commit.
- No claims of successful flashing, recovery, hardware support or signal scaling without evidence. Maintain separate fields for observed, inferred, and verified.
- Use synthetic fixtures for tests. Report tool versions, test results, and blockers. Do not run downloaded code automatically.
