# SMEG5.4.B.R8 comparative pass · 2026-12-24

See the [follow-up cache study](cache-study.md) for updated fluid identities, analysis results and limitations.

Installed target remains SMEG5.1.F.R4 CD 25583. All binary observations below are
from the owner's separate Windows desktop download. Source URL, publisher attestation
and independent digest unavailable. Keep this reference out of the vehicle.

## Media verification

SHA-256 of both the unchanged desktop ZIP and the read-only local copy
`745cc4422d7b5057ad38afd1d09fa1e473f13e705511c493e86b54dc7db32c07`.
All 165 ZIP entries passed reading and CRC checks. All 33 matching plain CRC32
sidecars agree with the corresponding ZIP data after unsigned conversion. This
excludes header-only checks and other checksum formats. No authenticity verdict.

The three branch manifests agree on SMEG5.4.B.R8 and GUI 32.00. The media
version field gives 26378 (probable CD identifier, no independent CD label).
All three base images contain a 201512011425 timestamp and December 1, 2015
date, consistent with control file dates. Component versions vary independently.
AUDIO_BT and NAV link by BSP CRC to the 512 package, AUDIO_BT_256 to 256.
This establishes package associations only. Exact board, installed branch and
compatibility with the owner's equipment remain open.

| Layer | Direct observations |
|---|---|
| ZIP | Stored and Deflate entries, root and branch controls, media and flasher manifests, contract, Harmony resources, guides and NAV speech data |
| System | gzip TAR per branch with 29 SQLite files, 25 diagnostic modules, maps, graphics and audio. Separate system data TAR includes a startup module |
| Application | Two zlib streams per container. Audio base 30,175,852 bytes and secondary 15,143,036. NAV base 37,407,968 and secondary 15,165,788 |
| BSP | Two raw OS images of 6,709,616 and 6,709,696 bytes with VxWorks 6.7 strings and matching descriptor files |
| Updater | 32-bit big-endian PowerPC relocatable ELF modules. Main updater has text, initialized data and BSS, zero ELF entry. Loader must resolve imports. Boot ROM handling and SD partition preparation are visible in strings |

Ghidra 11.4.2 on OpenJDK 21 imported eight raw images with generic 32-bit
big-endian PowerPC and eight ELF files with auto-selected e500 language.
CPU subtype remains unverified. Separate private projects hold raw and ELF files.
Raw imports used each image's own lowest global text label, consistent with
branch initialization, secondary initialization and BSP text start respectively.
These candidate bases are recorded privately. They do not establish reset vectors,
full runtime layout or RAM size. Raw autoanalysis disabled. Three ELF analyses
hit the 30-second limit (NAV database module and both main updaters). Three
external data relocation errors remain. All 16 imports saved. No firmware executed.

## Cross-build evidence

Unique exact global text names shared with the owner's corresponding table,
compared without addresses, followed by total reference global text rows.

| Branch | Base | Secondary | BSP |
|---|---:|---:|---:|
| AUDIO_BT | 53,219 / 53,411 | 4,187 / 4,195 | 11,048 / 11,072 |
| AUDIO_BT_256 | 53,219 / 53,411 | 4,187 / 4,195 | 11,048 / 11,069 |
| NAV | 53,218 / 63,258 | 4,187 / 4,195 | 11,048 / 11,072 |

Matches support identity by name only. The comparison scans intervals between
global labels for relative branches and nearby high/low address construction.
These can include local functions, constants, register reuse and aliases.
The secondary scan found no direct in-image branch matches. Confidence there
is limited. Do not infer branch identity from counts or transfer addresses.

- Speed has a BSI fast-message getter, vehicle abstraction and audio server
  candidate chain. Browser D-Bus read and change methods exist in original maps.
  Reference disassembly shows byte combination and arithmetic, with a second
  overload returning a flag. Units, timeouts and passive access remain unknown.
- Fluid getters point toward two BSI message sources through the vehicle layer
  and a vehicle information D-Bus server. The HMI received-state getter has the
  same 40 bytes across all three reference branches. LLVM disassembly shows
  four halfword loads, four output stores, a status return and no calls.
  This is the best local cache candidate. Validate initialization, locking,
  freshness, field packing and the two fluid identities on the exact build.
- Gear hits concern reverse detection. No confirmed current forward gear,
  engine RPM, boost, steering angle or acceleration source. Turbo-named file
  operations and incidental RPM substrings are false leads.
- OSD draw references include variable text, GL matrices, texture binding and
  blending. Qt widgets exist separately. No verified generic panel registration
  or diagnostic-to-widget path. Prefer a passive page rendering a copied snapshot
  on the UI thread after validating navigation and warning priority. Never poll
  the bus from the paint path. Simulator channels A/B remain synthetic.

## Acquisition and recovery

Original ZIP digest rechecked against the prior inventory. Its three nested
diagnostic TARs contain 149, 6 and 6 entries totaling 2,452,915 bytes of member
data. No demonstrated complete boot, OS, partition or configuration capture.
Original symbols cover NAND reads, RAM disks, SDHC mounts, USB, microSD refresh,
backup partition checks and recovery. No clear eMMC evidence. Interfaces alone
do not establish populated hardware or callable manufacturer diagnostics.

All three reference SPYSTORE modules are byte-identical. Their activation code
has relocations for the spy copy routine. Reference address pairs suggest a
callback resolving removable storage, checking space, making a capture folder,
then copying traces, spy data, application files and calibration-related data.
This agrees with the original export. No full-device read established. The
diagnostic module inventory also suggests log export and database operations.
No supported complete read-only export identified. Side effects remain unknown.

BSP strings reference ROM filesystem, removable media and multiple SDHC paths.
Updater strings distinguish SYSTEM, SYSTEM_DATA, SYSTEM_TMP_DATA, USER_DATA
and USER_DATA_BACKUP including live and backup SQLite paths. Physical NAND
placement, bootloader type, flash geometry and SD layout remain unresolved.
An internal backup volume may mirror selected settings. It cannot independently
protect against storage failure. Update media is insufficient for unit recovery.

| Candidate | Coverage gap or prerequisite |
|---|---|
| Existing SPYSTORE | Retain privately for diagnosis and comparison only |
| Authorized service export | Require written coverage of boot, OS, all persistent stores and configuration, plus documented no-write behavior |
| Specialist acquisition on matching spare hardware | Require board revision, storage chip identification, supported read-only equipment, independent reads, geometry, ECC, spare area and bad-block policy |
| Recovery | Require independent boot path, matched original media, unit-specific provisioning and configuration, separate copies and witnessed restore on a matching spare |

Do not attempt a vehicle test. No method qualifies for an owner test plan yet.
See [recovery criteria](progress.md). Original media and service documentation
remain the most useful next inputs.

## Reproduction on trusted local copies

Use Python 3.12 from the repository root. Start with a new archive basename.
The reader creates a private directory and refuses to replace an existing one.
Check the report for expected members and failed CRC checks before comparison.
The reader targets this layout and is unsuitable for untrusted or hostile inputs.
Verify the BSP associations and stream order separately for every new release.

```bash
python3 -m tools.reference private/ref.zip
python3 -m tools.index_symbols
python3 -m tools.compare_maps private/ref-review
python3 -m tools.verify_backup private/ref-review private/review.json --record
python3 -m tools.verify_backup private/ref-review private/review.json
python3 -m unittest discover -s tests
node --test tests/telemetry.test.js
```

Record only a known baseline and retain its inventory independently. The verifier
checks relative file paths, sizes and SHA-256, rejects links and empty captures,
and reports missing, extra and changed files. It cannot detect omissions already
present at recording, prove authenticity, preserve filesystem metadata or certify
restorability. A second extraction reproduced all selected hashes. Local inventory
comparison returned zero differences. Seven Python and four Node tests passed.
Chromium rendered both revised channels. No hardware testing performed.
