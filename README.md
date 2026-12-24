# C4 Cactus SMEG Rally
Offline-first research for integrating rally telemetry into the original 2014 C4 Cactus SMEG+ iV1 head unit, retaining climate, radio and vehicle settings.

**V0.4 partial HMI emulator — no flashable release.** Target SMEG5.1.F.R4, CD 25583, 2014-02-21. The exact stock archive is not yet available or authenticated.

## Documentation
- [Interactive PowerPC HMI emulator and execution boundaries](docs/hmi.md)
- [Original Qt execution, full-system limitations and Windows resource viewer](docs/emulation.md)
- [Native PowerPC prototype, emulation and compatibility limits](docs/native.md)
- [Start & Stop evidence and offline preference simulator](docs/start-stop.md)
- [Fluid cache, Ghidra emulation and panel feasibility](docs/cache-study.md)
- [5.4.B.R8 reference analysis and backup findings](docs/reference-54.md)
- [December results, backup evidence and open questions](docs/progress.md)
- [Vehicle baseline and signals](docs/vehicle-baseline.md)
- [Firmware provenance and acceptance](docs/firmware.md)
- [Toolchain and local setup](docs/toolchain.md)
- [Development rules](AGENTS.md)

## Offline preview
Run `bash tools/resource-viewer.sh` to inspect the private 5.4 reference graphics, themes and illustrated owner guides. This opens a local resource browser. See [setup and execution boundaries](docs/emulation.md).

Run `bash tools/native-test.sh` for the native PowerPC simulation. View the five rendered PNGs in `work/native/`. See [native setup](docs/native.md) for prerequisites.

Open [prototype/index.html](prototype/index.html) from a local checkout. Use Pause and Simulate faults to inspect synthetic data. No server or vehicle required.

## Local start
```bash
bash tools/bootstrap.sh
mkdir -p private
python3 tools/inspect_spystore.py private/autorun.zip
python3 -m unittest discover -s tests -v
```
Copy your original SPYSTORE export to private/ yourself. Never commit it, firmware, raw symbols, VINs, screenshots or calibration files. The bootstrap only clones research sources; it does not install or execute their code.

## Roadmap
V0.1 analysis; V0.2 minimal offline UI modification; V0.3 standalone telemetry prototype; V0.4 validated read-only signals; V0.5 logs and USB export; V0.6 warnings and configuration; V0.8 bench; V0.9 vehicle validation; V1.0 stable. Rally Settings remembers a simulated Start & Stop preference only. The vehicle remains unchanged.

No changes to safety-critical ECUs. Never rely on the display in place of OEM warnings. No flashing or live-control code until verified backup, recovery, hardware compatibility and supervised offline tests exist.
