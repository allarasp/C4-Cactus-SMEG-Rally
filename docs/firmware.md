# Stock firmware acquisition
Target: SMEG5.1.F.R4 (CD 25583, 21 Feb 2014), hardware variant and navigation status to be confirmed. Status: **not obtained**.

Research leads checked 2026-12-24:
- https://www.mittns.de/thread/29-smeg-software-update-faq/ — lists exact version/date in the release history; does not provide a verified exact package in that listing.
- https://c4atreros.es/foro/viewtopic.php?start=50&t=58304 — old forum references a shortlink labelled 5.1.F.R4; destination, authenticity, availability and integrity unverified. Do not use an unknown redirect as a trusted firmware source.
- https://gpsmyway.pro-forum.fr/t2515-comment-mettre-a-jour-le-fimrwear-de-ma-peugeot-208-annee-2014 — independently reports exact build/date and Bluetooth/display versions, not a confirmed package.
- https://smeg.kroper.uk/ — tooling explicitly does not distribute firmware. Upstream developed on 5.43.A.R2; not interchangeable with 5.1.F.R4.

Preferred: obtain original archive from Citroën/Stellantis support or authorized service, or use an owner-authorized and independently verified read-only acquisition from the installed unit. Do not update the car to obtain an analysis image. A diagnostic export is not a backup.

## Intake
Keep archive and extracted copy under private/. Preserve original bytes; record source, original filename, acquisition date, SHA-256 and size. List contents offline, without executing anything. Check manifest/build, branch (AUDIO_BT or NAV), hardware support, image headers and integrity. Cross-check with independent provenance/documentation and the owner's symptom-free version info. Hash alone does not establish authenticity. Do not assume a download labeled 5.1.F.R4 is genuine.

Only then use a reviewed unpacking tool offline. Validate symbol addresses against binary section mapping and known functions. Never assume upstream addresses or load offsets fit this build. Record failures.

## Recovery gate (not yet satisfied)
Obtain unit-specific configuration, stock firmware, flash/partition and bootloader recovery evidence. Keep independent backup copies; establish tested restoration on controlled bench hardware and power supply. Until this gate passes: no flash, no vehicle-side code, no bootloader changes.

## December follow-up
[Contemporary owner reports](https://www.forum-peugeot.com/Forum/threads/smeg-quelle-version-avez-vous.9206/page-2)
corroborate the release ID. [Citroën's VIN portal](https://www.citroen.co.uk/buy/map-update.vin.html)
covers map updates. Neither establishes access to an authenticated historical firmware
package. No VIN submitted. Ask an authorized Citroën retailer for the original
SMEG5.1.F.R4 CD 25583 package, matching hardware/branch applicability, release
manifest and independent integrity evidence. Request media only, without installation.
Provide the unchanged archive under private/ with a private source and date record.
See [backup evidence and open questions](progress.md).
