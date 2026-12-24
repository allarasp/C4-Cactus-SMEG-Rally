# Original SMEG+ execution and resource viewer

## Opening the local viewer

On this Windows setup double-click **SMEG-Viewer.cmd** in the Desktop C4
folder. It uses the Ubuntu WSL checkout at ~/C4-Cactus-SMEG-Rally. The
equivalent command from the repository is

```bash
bash tools/resource-viewer.sh
```

The launcher opens private/viewer/index.html in the default browser. If the
browser rejects WSL paths, open that file from Windows Explorer via the
Ubuntu share. Keep the whole viewer directory together. No web server,
network connection, vehicle, browser extension or firmware installation is
required. Do not share that directory, its screenshots or the private logs.

- Start with **Skin previews**. Harmony 10 comes first because of the recorded
  installed harmony ID. This is a comparison lead, not proof of variant.
- Choose **Owner guides**, AudioBT_E3 or NAV_E3 and a language. Clear the
  search, select **Menu · functions**, then click an illustrated topic. Use
  **Guide menus** to return. Try English searches for climate, trip computer
  or Stop & Start. The guide menus follow local document references, not
  the operating system's menus. Some image-only entries have no local target.
- **Texture previews** starts on Harmony 10. Browse with arrow keys, change
  contrast or zoom to inspect small icons. Some entries are composite sheets.
  **Theme PNGs**, **Application PNGs** and **System images** contain original
  images. **Fonts** uses a synthetic sample. XML and **Layout tables** are
  text inspection views. The table fields are not a validated widget layout.
- **Qt execution** appears after a successful probe. This is a recorded
  16 × 16 pixel test result. It does not start the head unit.

The launcher reuses a private catalog. Use `--rebuild` for fresh extraction
from private/ref.zip and `--no-open` to skip browser startup. Extraction
requires Python 3.12 and GCC, takes roughly 615 MiB here and checks the
[reviewed archive hash](reference-54.md). Rebuilds assume trusted private
storage. Only the pinned version is supported. Newer or older firmware needs
a separate format review. The original and WSL archive hashes matched again.

## What actually ran

| Component | Executed | Supplied by host |
|---|---|---|
| Original Qt color and rectangle methods | 4 RGB round trips and 16 hit tests | Object memory, coordinates, registers, stack and return |
| Original Qt image code | 256 pixel reads including height and const scan-line paths | PNG decode, ARGB32 memory layout and PNG output |
| Original trip display logic | 3 Start & Stop time proxy getters | Synthetic timer fields |
| Resource browser | Project HTML and JavaScript | Navigation, text reflow, images, fonts and texture previews |
| OS boot, real touch menus, Qt event loop and graphics driver | Not run | No simulated head-unit session |

Run `bash tools/qt-probe.sh` or `bash tools/resource-viewer.sh --probe`
with the existing private Raw project and extracted AUDIO_BT base and map
from the [reference pass](reference-54.md). Ghidra 11.4.2 and OpenJDK 21
ran the PowerPC instructions read-only. The probe checks the program, map
and icon digests. Execution is bounded to reviewed function ranges with an
instruction limit. No imported firmware scripts, system startup or hardware
access are needed. The image reads reproduced every host-decoded pixel.
These calls do not exercise Qt painting, scheduling, touch handling or IPC.
See also the [synthetic cache experiments](cache-study.md).

## Full-system feasibility

The 5.4 BSP identifies Freescale MPC5121E ADS, an e300 core and VxWorks 6.7.
The application identifies PowerVR MBX Lite with VGP Lite. Display interface,
I²C, SDHC, NAND, USB and timer evidence is present. GUI configuration specifies
800 × 480. The BSP target string does not identify a production board revision.
The archive includes 256 and 512 BSP packages. Physical memory size on the
owner's unit remains uncertain.

| Candidate range | Evidence and limitation |
|---|---|
| OS starting at 2 MiB | BSP text labels and PowerPC instructions |
| Base application at 16 MiB | Per-branch initialization labels and emulated code |
| Secondary application at 76 MiB | Own text labels, less cross-reference evidence |

These are candidate image bases for this reference. Flash placement, reset
vector, MMU mappings, RAM boundaries and peripheral addresses remain unknown.
The package includes relocatable update modules, raw OS images and compressed
application streams. It does not provide a verified complete boot medium.
The bootloader version references suggest U-Boot. Early BSP disassembly
shows privileged machine-state, segment and address translation setup.
Hardware initialization, kernel startup and root task symbols are present.
The likely subsequent chain is storage mounting, application initialization,
service startup and display initialization. Actual startup order is unverified.

Only x86 QEMU executables were found locally. Installed QEMU 8.2.2 documentation
under system/ppc/embedded.html and ppce500.html describes boards including
MPC8544DS, generic e500, Bamboo and Virtex ML507. None of those supplies the
identified board. No matching MPC5121E machine or MBX implementation was
found locally. An e500 CPU selection alone cannot reproduce e300 MMU behavior,
board initialization or the display pipeline. No QEMU boot was attempted.
This is a local feasibility finding, not a claim about all QEMU releases.

Further boot work would require a verified launch context and models for the
memory controller, clocks, interrupts, timers, storage geometry and drivers.
Interactive graphics additionally require display buffers and timing, GL/EGL
services or a compatible software implementation, touch input, the embedded
Qt event loop, filesystem resources, runtime bindings and simulated service
peers. Loading a desktop Qt library cannot directly satisfy the PowerPC C++
ABI. No CAN connection belongs in this environment.

## Extraction evidence

- Twelve Harmony payloads passed packed CRC checks. Their length-prefixed zlib
  streams yielded image pools and candidate layout directories. The local
  5.43 research notes provided outer container leads only. The reviewed 5.4
  archive established its own stream and length checks.
- 27,676 texture entries across 12 themes produced software previews. The
  decoder infers row-major 4 bpp blocks, interpolates endpoints and applies
  modulation. Color, edge padding, alpha and atlas placement may differ from
  real PowerVR output. No encryption or access controls were circumvented.
- 24 packaged skin previews, 212 theme PNG entries, 759 CRC-checked application
  PNGs, 1,302 system image entries, 21 font entries (7 distinct files), 12 XML
  entries and 12 inferred layout directories. Some entries are duplicates.
- Eight Qt resource packages yielded 10,304 grouped guide entries and 5,304
  guide image entries across 14 language codes. Text and local image references
  are parsed as data. Original JavaScript, styles, animation logic and external
  links are not executed. The viewer contains no remote assets.
- The installed 5.1 export has no comparable complete skin or UI archive.
  Compare against observations from the owner baseline. Do not infer the
  installed menu tree or feature availability from reference illustrations.

## Validation

Python 3.12.3 with GCC 13.3 passed ten tests including synthetic RCC traversal,
guide filtering, texture bounds and PNG CRCs. Node 24.15 passed eight existing
tests. Chromium 153 opened the static viewer, loaded a font, decoded previews,
followed an English E3 menu link and found the Stop & Start article with five
illustrations. All 27,379 distinct referenced image paths existed. The Windows
path check and Windows-to-WSL startup with opening disabled passed. Default
Windows browser rendering and every individual asset remain unverified.
