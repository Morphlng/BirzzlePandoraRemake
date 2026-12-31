# 0011 — Classic opening, pressure, pause checkpoints and rendering

- **Status** Partially superseded by [0012](0012-classic-recordings.md) for Classic opening, scoring, timing, presentation and saves.

## Context

An adjacent swap can be a false positive for a stacking game. In a 1,000-seed simulation of
the previous Classic opening, only 380 boards offered an immediate scoring throw. The reference
session also showed an isolated full column surviving through a refill. The exact loss condition
and high-level pacing remain unknown.

## Decision

Classic starts with four colors. Before the first ranking, the opening has a scoring
throw and no automatic clear. For ranked players the first candidate may have up to
two simultaneous groups of 3–7 birds. Later rolls allow one group of 3–5 birds.
Candidate boards are checked after compaction. If twelve rolls
fail, reserve an exposed pair and a donor, then fill around them without triples. A hint
tries one throw, then a setup throw. The search compacts the donor column and restores both
columns after every probe. Repeated automatic refills avoid matching the left and upper
neighbors to let the board settle. Classic level progress counts cleared groups.

The current tuning reserves three free cells during incoming rows. A warning begins at ten
free cells. Five or fewer start a four-second rescue period. Pending matches and cascades
pause that timer. Making six free cells cancels it. Before a preview row starts a rescue,
simulate its landings. If neither a clear nor a two-throw escape exists, omit the last
landing and retry. A completely blocked row refreshes the preview without a false impact.
Hints appear after 4.5 seconds normally, 1.8 in warning and 0.55 in rescue.
These are design choices for playtesting.

Pausing or backgrounding Classic queues a local checkpoint. The save projects already-scored
clears to their compacted cells, including newly created powers. Resume continues resolution
without replaying those points. A new run ID is assigned on re-entry so intervening scores in
other modes cannot invalidate settlement. Restart discards the checkpoint. Successful settlement
removes it with the ranking update. Version 2 stores the next row seed and whether a clear
has already scored during resolution. Preview and refill draws share that seed sequence,
independent of visual randomness. Version 1 still loads using a seed derived from the board.
Version 3 records all released throws in order and accepts versions 1 and 2.
Particles and in-flight sprite positions restart locally.

GLES2 groups consecutive sprites by texture and blend mode. Each group uses one indexed draw
with per-vertex tint. Submission order is preserved. The particle pool is limited to 256.

## Consequences

The score curve changes. Old local records remain available. Opening, color, hint and save
checks run in `checkBoardRules`. For gameplay acceptance, also test one full column, a rescue
on the last valid throw, pausing during a power cascade, restarting, switching modes before
resuming, and timing the GLSurfaceView during large clears on physical devices.

## Resume verification

On 2026-12-30 a temporary headless JVM harness compared 250 runs with a reloaded scene
using a different initial RNG. Seeds 0–249 covered entry, a pending throw match, clearing
and falling. At the next stable board, 165 runs originally differed in board or progress
and 142 differed in score. Both counts fell to zero with version 2. The harness stubs
Android services and rendering, so this checks gameplay state only. The repository's
rule tests cover the codec, older saves and rejection of unknown layouts.

The permanent `checkClassicScene` task runs as part of `checkBoardRules`. It compiles
against the installed Android SDK and runs the scene on the JVM with an in-memory
preferences adapter, a synchronous writer and no textures. It compares 100 opening
checkpoints against continued play, including subsequent refill seeds. It also exercises
queued throws, a rescue just before timeout, pause and re-entry, and settlement after
an intervening score from another mode. It does not measure hardware or storage latency.

## Rescue verification

A headless simulation started at levels 2, 6 and 10 with seeds 0–499, advanced at 20 Hz,
and waited up to 260 seconds for the first rescue. Of 1,288 rescues, 103 initially had
no two-throw escape and none showed a hint before time expired. With the preview check
and shorter hint delay, all 1,288 could be saved by immediately following the hints.
This checks availability, not human reaction times. The rule suite separately exercises
500 dense layouts and verifies that preview probes leave the live board unchanged.

## Spring update check

The spring integrator visits the grid once per frame and applies the same substeps to
each moving bird. A temporary JVM harness compared position, velocity, pop and flash
over 720 frames, varying the timestep from 0 to 50 ms and including a held bird.
The combined float-bit fingerprint was identical. With 56 stationary birds at a
simulated 60 Hz, the median update took 391 ns before and 182–197 ns after in two
local runs. The moving-board result varied from 656 to 904 ns after the change.
Each median used seven batches of 40,000 updates after two warmups. This isolates
CPU motion work and does not measure frame rate on Android.

## Queued throw verification

During a clear, preview and release count the survivors and pending power birds in
the target stack. A headless input test threw into a previously full column during
a three-bird clear and a four-bird clear creating one power. Both used to reject
the throw. Both now preview and land at row index 2, leaving six birds underneath.
Saving after release but before compaction also preserved both boards, consumed the
queued throw once, and retained the original scores of 200 and 300 respectively.

## Touch targeting

Classic hit testing uses the visible center of each moving bird, then checks pickup
legality at its current logical cell. Two frames after a high release, the scene test
can catch that bird again in flight and cannot grab it from its empty-looking future
slot. Before the change the same test failed. After selecting a destination, the
preview and release keep that column for up to 8% of a cell beyond a shared edge.
Returning to the source column or leaving the board horizontally cancels the throw.
The player can catch a bird released above the top row while it is still visible.
`checkClassicScene` covers release offsets of 2 and 15 virtual pixels.

## Match and combo timing

Only birds in a pending Classic match need to settle for its 0.85-second countdown.
At 60 Hz, a high throw elsewhere on frame 35 now leaves exactly the same time on
frame 47 as waiting. Adding a fourth bird still refreshes the countdown and earns 300.
Moving a bird from one triple to another also refreshes the countdown. Membership
follows individual birds through compaction. The three-second cap still applies.

The 2.5-second combo window closes at zero, including on the first frame after
loading a checkpoint. Before the fix, an expired combo could still earn 600 total
points for two triples. The scene regression now verifies 600 just before expiry
and 400 just after, with a reload before release and another during the flight.
The offline rules, scene checks, debug build and lint passed at 04:21 on 2026-12-30
with seven existing lint warnings.

## Failed writes

The scene fixture now delays or rejects preference commits. Previously, Back
could exit after a failed result write and restart could replace the board before
the old checkpoint was removed. Classic now offers a retry or an explicit exit
without saving the result. Restart keeps the current run until deletion succeeds.
Backgrounding during deletion pauses and checkpoints the new run on success.

At 04:40 the offline scene and board checks, debug build and lint passed. The
fixture verified one ranking entry after a double-tap on retry, no extra entry on
discard, and a new paused game at zero elapsed time. The mock cannot simulate
Android process death or guarantee storage recovery on a full device.

## Opening guidance

Before the first Classic ranking, the guide appears after 0.12 idle seconds on the
settled board. A dotted path connects a suggested bird and a stationary star.
The guide ends at the first player clear. It also runs after loading a level-one
save with zero points. A blocked pickup briefly marks legal alternatives at any
level, using the same occupancy and lift checks as touch input.

Fresh games start immediately. A restored checkpoint shows Saved Game and waits
for Continue. Returning from the background keeps play paused for a deliberate
Resume, so a rescue countdown cannot expire before the player is ready.

The scene tests check 1,000 guided and 1,000 ranked openings separately. Every
guided opening has a scoring first throw. The tests play through 100 first moves,
hold the suggested bird for 190 frames at 60 Hz and check that tips retire after
scoring. They also cover a blocked pickup after ranking and a full destination.

## Match scans and overlapping powers

The resolver now records cell indices in one scratch array per scan and builds
objects only for groups of at least three. A temporary JDK 21 harness used
`ThreadMXBean` allocation counters and `System.nanoTime` with a 128 MB heap.
Each median used seven passes of 40,960 calls to `BoardRules.matches` after four
warmups, cycling through seeds 0–4095. Per-scan results were as follows.

| Board | Bytes before / after | Nanoseconds before / after |
| --- | ---: | ---: |
| 7×9, four occupied rows, four colors | 2391 / 839 | 1191 / 904 |
| 7×9, eight occupied rows, eight colors and powers | 5204 / 768 | 2047 / 1529 |
| 6×6, five occupied rows including obstacles | 2497 / 373 | 1186 / 854 |

Group counts, sizes and ordered coordinates produced identical fingerprints
across all 12,288 boards. These measurements isolate JVM scans, not Android FPS.

Overlapping powers share the removal mask and queue each newly reached power
once. In the 63-power stress case, the old loop would enqueue 2,620 entries
including duplicates. The rule test verifies 63 activations. The scene test
recorded the same 6,200 points, 63 removals and one group before and after
the change. Offline scene and rule checks, debug build and lint passed at 05:20.

## Android smoke test

The 05:20 debug APK ran on a separate headless API 30 x86 emulator at 1080×1920,
60 Hz, two virtual CPUs and host GPU. A blocked pickup displayed the gap prompt.
Two swipes moved a green power bird into position and completed a match, raising
the score from 1,800 to 2,600. Save & Quit and re-entry showed the same score
on the paused board. The Android crash buffer was empty.

For each sample, read the game's SurfaceView with `dumpsys SurfaceFlinger --latency`
and take differences of successive valid presentation timestamps in column two.
Each window contained 127 timestamps. The opening measured 60.0 FPS with a
95th-percentile interval of 18.5 ms. The overlapping windows during the power
clear and refill measured 60.1 and 59.9 FPS, with p95 intervals of 19.3 and
19.1 ms. Neither had a gap over 25 ms. These short windows exclude cold loading
and do not establish sustained physical-device performance. Audio was disabled.

## Opening pacing after the Android test

The 1,800 points seen before the first swipe prompted a 1,000-seed scene check.
The last random roll could bypass the opening limits. A single accepted group
could also trigger a long cascade after compaction. At 60 Hz without input,
the revised generator changed these results for seeds 0–999.

| Opening measure | Before | After |
| --- | ---: | ---: |
| More than one automatic group | 541 | 0 |
| Maximum automatic score | 12,200 | 500 |
| Latest first guidance | 456 frames | 141 frames |
| One-throw scoring opportunities | 966 | 975 |

The remaining 25 boards offered a two-throw solution. The rule test forces a
fallback with a constant random source. The 05:59 offline build, scene and rule
tests passed, with zero lint errors and seven warnings. These opening numbers
come from JVM tests, separate from the preceding Android sample.

## Incoming-row feedback

From level two, the stable board uses the same column mask for preview brightness
and placement. Moves, clears and new rows invalidate the cached result. During
resolution or rescue the timer stops and all preview birds dim. The rescue label
shows the shortfall to six spaces and seconds remaining, above the top row.

At 06:20, on 100 boards with one gap per column, 513 of 700 preview birds had
to be withheld. All 100 actual drops matched their cues. The scene regression
also moves a full column's top bird just before a drop, saves and reloads, and
checks the newly available landing. A repeat of the headless rescue simulation
with the new openings reached 1,274 rescues, all solvable within two throws.
The offline build and checks passed.

## Android rescue and results

A separate 720×1080 API 30 x86 emulator loaded a synthetic level-two checkpoint
with 5,200 points. The first pass revealed that the warning tint washed out the
top row. Classic now draws the alert behind the birds. The help panel also leaves
more space between the power effects and their labels.

With the 06:40 debug APK the same four birds landed, leaving three gaps. The
countdown appeared above the board, and the suggested swipe from column six to
five raised the score to 5,400 and cleared the alert. After a further automatic
clear and timeout, local storage contained one 5,600-point result and no active
save. Restart opened level one and left that ranking intact. The 127-timestamp
rescue sample measured 60.0 FPS and 18.8 ms p95. Restart measured 60.0 FPS
and 19.5 ms p95. Neither sample had a gap over 25 ms. Both were short emulator
runs with audio disabled. The crash buffer was empty.

## Local verification on 2026-12-30

With generated assets already present, run the following from the project root.

```powershell
.\gradlew.bat --offline -x fetchAssets checkBoardRules assembleDebug lintDebug
```

The final debug APK for `com.birzzle.remake` 0.9.0 passed `apksigner verify`
and `zipalign -c -P 16 4` with SDK build tools 37.0.0. It uses the Android
debug certificate. Lint reported zero errors and seven warnings. Physical phone
and tablet testing, sound and haptic checks, and long gameplay runs remain open.

## Merge and drag follow-up

Classic keeps the surviving bird visible during a merge and draws its birth flame
at the same center as the bird, including under the finger. In a headless draw
probe, a vertical four-bird group fell three cells and was dragged across the
board. At 30, 60 and 120 Hz, the flame and body centers agreed on all 71 sampled
flame frames. Previously the flame stayed at its original position for 0.55 s.

Classic samples the latest position per gesture before a frame and again before
release. A queued bird begins moving on release. Its board move commits as soon
as the columns compact unless a natural cascade must resolve first. The next drag
can start and finish while earlier moves are pending. Each release reserves its
landing, counting future power birds. If a cascade consumes a queued bird its
reservation disappears. A batch updates the match timer once. Scene checks cover
four releases before a frame, resuming mid-cascade and a full destination.

On an isolated API 30 emulator, three swipes produced a four-bird power for
300 points and placed the next bird on the right stack. The 127 SurfaceView
timestamps measured 60.1 FPS, 18.9 ms p95 and 21.9 ms maximum frame interval.
This sample measures presentation cadence, not finger-to-screen latency.

## Classic pacing and effects

The first level requires 14 clears, followed by 20 and then six more per level
up to 80. Level two starts with 12 seconds between rows. Adding a color shortens
the interval by only 0.5 seconds. The interval reaches four seconds at level 12.

The Classic spring eases into a faster long drop and compresses the bird briefly
on contact. In a JVM simulation at 60 Hz, drops from rest across one, four and
eight rows settled in 200, 317 and 483 ms. The earlier spring took 250, 500 and
833 ms. The first two frames still allow a quick grab near the release point.

Power propagation and scoring run before cosmetic limits. A wave shares beams
by row and column, sweeps by column and sounds by cue. A synthetic board with
63 identical powers removed every bird for each of the four kinds. The wave
created at most 16 beams, 70 sweep sprites, eight ember bursts or three vortices.

In a temporary randomized JVM probe at 30, 60 and 120 Hz, 420,000 frames
included 74,033 attempted throws and 3,210 checkpoint reloads. Grid coordinates,
queued identities and destination bounds stayed consistent. The final debug build
ran three repeated swipe sequences on an API 30 emulator. The 127-timestamp samples
averaged 59.9–60.2 FPS during play with p95 intervals of 25.2–26.6 ms. Idle samples
also varied (p95 29.1–29.6 ms). These short runs cannot establish real-device latency.

## Classic animation playtest

The supplied 94.9 s Classic recording runs at 24 fps. The following times are approximate.
The two Android builds used the same checkpoint and refill seed for each comparison.
For the opening and vortex tests we transcribed the visible colors and powers. Later refills,
survivor positions and scores can diverge. The other tests use equivalent events on different
boards. Restoring a checkpoint skips the introductory title, so a fresh launch was also checked.

| Time in recording | Observation | Test or tuning decision |
| --- | --- | --- |
| 3.9–7.0 s | Level title enters, six pink and seven green appear together, both groups burst, then START exits. | Use separate counts and point popups. Check for both survivors in a checkpoint during the merge. |
| 23.2–24.5 s | A blue five leaves a bird ringed by flame. | Keep the existing downward sweep. Overlapping effects later in the clip do not establish the isolated blast range. |
| 29.9–34.2 s | The green dark spiral in column 5 pulls birds in. A flash on the right precedes a cross centered on the pink white halo in column 2. | Delay a secondary cross by 2.25 s during a vortex, then display it for 0.84 s. A directly matched prism still fires immediately. A vortex alone creates no cross. |
| 37.5–38.7 s and 60.7–61.5 s | A pink four leaves a bright rim. Another match involving that bird shows nearby sparks. | Keep the glow on the surviving sprite and emit local particles. Exact blast boundaries remain uncertain. |
| 76.5–80.1 s | Gauge wraps while level 3 enters. Clears continue through the title and START. | Compare against a level 1 to 2 transition. Animate gauge changes over 180 ms. Allow input during the 2.55 s title and hide it while dragging. |

The simultaneous opening fixture reads `0322011 / 3330101 / 3302111` from top to bottom.
The linked power fixture reads `0P0---- / 212---S / 3031V13 / 1223120`. Digits 0 through 3
denote blue, green, orange and pink. P is a pink prism, S a blue sweep, V a green vortex
and a dash is empty. Both layouts are bottom aligned on a 7 by 9 grid.

Automatic groups of four or more get 740 ms of anticipation before the award. The scene
records the logical clear once, independently of particle limits and delayed sound cues.
The reference mix has transients near 4.75 and 5.70 s, 23.50 and 24.45 s, and 30.05,
30.95 and 33.10 s. These suggest rhythmic accents but cannot isolate individual effects.
The game uses its own existing cues. The comparison video is silent. Listening tests on
hardware are still needed.

In the final API 30 emulator comparison, the cross first became visible about 3.2 s
into the source segment and 4.0 s into the tuned segment. Both clips play at their
recorded speed. The emulator recorded about 25 frames per second and the renderer
caps each simulation step at 50 ms. Allow for dropped frames, clock drift and the
difference between restoring a checkpoint and making a live throw.

With recording off, a 127-timestamp SurfaceView sample during a vortex measured
49.4 FPS with a 33.9 ms p95 interval. A later sample on the settled board measured
43.8 FPS and 37.5 ms p95. These samples do not establish a speedup or a stable
60 FPS on hardware. The offline board checks, debug build, APK signature and
alignment checks passed. Lint reported zero errors and seven warnings.
