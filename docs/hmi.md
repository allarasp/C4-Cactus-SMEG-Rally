# V0.4 partial HMI execution

On this Windows installation open Desktop → C4 → SMEG-Emulator.cmd.
The launcher expects Ubuntu WSLg and the checkout under the Linux home directory.
From WSL run these commands individually.

```bash
bash tools/hmi.sh --test
bash tools/hmi.sh --smoke
bash tools/hmi.sh
```

The first runs headless checks. The second briefly opens the desktop for a
five-request interaction test. The last leaves the desktop open. Allow time
for compilation and the initial PowerPC rendering checks. Close the window
to end the session. A lock prevents two sessions sharing output.

Use the scene selector or click the left or right half of the 800 × 480
surface. The firmware Qt rectangle test determines which half was hit.
The host chooses previous or next. No touchscreen driver or OEM menu
navigation runs. Pause holds the current image until resume. Reset restores
simulation defaults and the font scene. Restart for a fresh emulator.
The tuner scene prints an original diagnostic message. No tuner test runs.

## What executes

| Scene | Original 5.4.B.R8 PowerPC execution | Host or project contribution |
| --- | --- | --- |
| Font | Diagnostic loop places 255 characters. Font initialization exposes the atlas. String construction, geometry, box and text draw submissions and destruction run for each placement. | Mock display queue, allocation and string services. Nearest-neighbor monochrome rasterization from vertex and texture arrays. Cached after startup. |
| Label | Diagnostic display routine selects text and coordinates through a display instance. Original string drawing runs again on selection. | Instance, clear, visibility and print callbacks. No radio service. |
| Qt frame | QFrame paintEvent, drawFrame, frameRect and QWidget contentsRect. Original qDrawPlainRect emits outlines. Qt memory fill writes each span. | Synthetic widget data, style option, painter state and style dispatch. Host selects a plain border, splits outlines into spans and copies pixels. |
| Rally PPC | Ignition proxy and eight-byte fluid cache getter read fixtures. Original OSD lays out and submits the text. | Project Rust ELF formats six lines on emulated PowerPC. The host adds a simulated RPM and gear row. |

All inputs are synthetic. The immutable snapshot substitutes for read-only
service values after delivery. There is no D-Bus transport, CAN decoding,
vehicle adapter or proof of physical scaling. Warning priority or ignition
off withdraws the native display grant and clears the surface. This only
tests host ownership. The [Start & Stop preference](start-stop.md) remains
isolated in the simulator. The desktop changes status fixtures only.

## Application boundaries

The private application image contains middleware, HMI and Qt code together.
Static references suggest a global initializer for boot, middleware and HMI
components, a desktop state machine registering menus and handling readiness,
and separate application managers. Drive initialization references a client
factory, subscriptions, configuration and degraded operation. These references
do not establish execution order or identify a standalone desktop executable.
The harness enters selected functions directly. It does not start VxWorks,
create a QApplication, instantiate a complete trip panel or run an event loop
inside the guest. Full menus remain unavailable.

Ghidra 11.4.2 executes the required big-endian integer, branch, floating-point
and indirect-call paths with bounded stepping. Local QEMU lacks a PowerPC
target and Unicorn was unavailable offline. Neither was benchmarked.
See [system limitations](emulation.md) and [native build prerequisites](native.md).
The desktop also needs a graphical OpenJDK 21 at /usr/bin/java. The script
uses the existing read-only Raw project, its recorded application SHA-256
and two hash-checked private maps under private/ref-review. This checks
input identity against local research records, without authenticating the
vendor or establishing compatibility with 5.1.F.R4.

The guest uses a 128 KiB scratch arena with stack, heap, objects and span
buffers. The project ELF occupies a separate emulated range. This is a test
budget, not an estimate of complete system RAM. Calls outside reviewed
ranges and missing service adapters stop the session. Guest memory writes
are audited after execution. This is not a security sandbox for arbitrary
images. The host handles files, PNG encoding and local process pipes.
No guest filesystem, scheduler, real PowerVR driver or bus is exposed.

## Validation and next work

The checks exercise small and full-size Qt frames, pixel spans, glyph counts,
string cleanup, synthetic reverse and fault states, signed temperature,
touch boundaries, display revocation and unchanged snapshot bytes.
The desktop test exercises a mouse press, warning, pause/resume, changed
gear and RPM, and reset. Private outputs in private/hmi include font.png,
tuner.png, frame.png, rally.png, desktop.png from smoke testing, live.png,
manual captures and build, session and desktop logs. Keep the entire folder
private. The logs include simulation inputs and may include private addresses.

The next execution target is a concrete panel paint path with a validated
widget constructor and style dispatch. Establish resource ownership, timer
and event dependencies before attempting panel transitions. Check actual
OEM warning arbitration independently. No in-vehicle installation is implied.
