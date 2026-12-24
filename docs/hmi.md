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
eleven-request interaction test. The last leaves the desktop open. Allow time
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
| Qt frame | QFrame paintEvent, drawFrame, frameRect and QWidget contentsRect. Original qDrawPlainRect emits outlines. Qt memory fill writes each span. | Original QFrame and QFramePrivate constructors with synthetic QWidget storage, style option, painter state and style dispatch. Host selects a plain border, splits outlines into spans and copies pixels. |
| Rally PPC | Ignition proxy and eight-byte fluid cache getter read fixtures. Original OSD lays out and submits the text. | Project Rust ELF formats six lines on emulated PowerPC. The host adds a simulated RPM and gear row. |

All inputs are synthetic. The immutable snapshot substitutes for read-only
service values after delivery. There is no D-Bus transport, CAN decoding,
vehicle adapter or proof of physical scaling. Warning priority or ignition
off withdraws the native display grant and clears the surface. This only
tests host ownership. The [Start & Stop preference](start-stop.md) remains
isolated in the simulator. The desktop changes status fixtures only.

## Widget and trip scenes

The Qt frame test deliberately paints an empty frame. Its paint event handles
the outline. The original harness never constructed a child or scheduled a
child paint. A second scene now invokes child painting explicitly.

- **Qt image button** displays a static blue spinner inside the frame. Click
  the center to toggle the simulated down flag. The original QPushButton
  constructor receives the frame as parent. Its paint event and style-option
  initialization derive the pressed state. The host chooses the rectangle
  and maps that state to one or three outline pixels. Qt draws the outlines
  through the same primitive adapter as the frame. This tests style dispatch,
  without reproducing the vehicle's button style or sending a click to it.
- **Image clip** moves the same image to x = −40. The SMEG image subwidget
  constructor, base initialization, all-state position setter, draw path and
  Qt pixmap dimension queries execute. The setter controls the origin in
  this path. Passing offsets to draw alone yielded (0, 0). The host supplies
  a pixmap handle and metrics, services the draw request, clips to the inner
  frame and applies source-over alpha. The two objects are composed by the
  harness. No Qt child traversal, rotation or scaled transform is claimed.
- **OSD grid** aligns the glyphs in 16 columns using host positions. In
  the original diagnostic, x is twice the code modulo 64 and y increments
  every 16 codes. The alternating halves match all 255 observed placements.
  Both views use the original atlas and draw calls. Nearest-neighbor sampling
  at 1.5× can still affect individual strokes.
- **Trip fields** runs the original trip popup screen-data initializer.
  Speed supplies the first synthetic value. The next two inputs are fixed
  consumption and distance fixtures. Click the central 160 × 120 area to
  toggle availability. The host routes the three text outputs to the original
  OSD in that order. The OEM field layout and unit graphics remain unresolved.

The image test requires the private [viewer](emulation.md) export from
this build. A pinned Harmony 10 preview from entry 0002 is decoded by the
host. Original QImage construction, scan-line addressing and diagonal pixel
checks exercise a synthetic 80 × 80 ARGB32 buffer. The original QPixmap
backend, palette and texture decoding remain unverified. A missing or
changed preview stops startup. No external files are fetched.

QLabel construction ran through the private frame and frame constructors.
Cursor setup and label-private initialization were stubbed. Text layout,
palette, clipping, document drawing and pixmap scaling are still dependencies
of label painting. The harness also substitutes QObject, QWidget and abstract
button base services, style and cursor setup, repaint scheduling and selected
painter operations. Ghidra lacks the conditional store used in Qt reference
counting. A single-thread adapter checks paired reservations and updates
shadow counters for shared empty data or a scratch temporary. No shared
firmware data is modified. Session teardown releases the simulated arena.
Full widget destruction and concurrency remain untested.

Both trip and instantaneous trip popup default constructors and their state
base executed. Only the former ran screen initialization. A missing drive
instance produced three blank strings. Mock units and a 20-byte trip response
with clear availability bytes produced placeholders. With flags set, raw
inputs 72, 53 and 123 yielded 72, 5.3 and 12 under the tested unit fixture.
The original speed, consumption and distance formatters ran with host decimal
formatting and character widening. Four numeric and three text updates were
intercepted per initialization. These are fixture observations only. They
do not establish vehicle signal scaling or a complete trip panel.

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
image.png, button.png, clip.png, grid.png, trip.png, manual captures and build, session and desktop logs. Keep the entire folder
private. The logs include simulation inputs and may include private addresses.

Next trace the seven trip update calls into the desktop field dispatcher
and identify their layout, units and resource ownership. Validate timer and
event dependencies before attempting panel transitions. Check actual
OEM warning arbitration independently. No in-vehicle installation is implied.
