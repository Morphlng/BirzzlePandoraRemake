# 0002 — 640×960 virtual canvas, y-down, letterboxed, 60 fps

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

The original renders at a 640×960 design resolution using the `@2x` assets one-to-one. All of
its layout numbers (board rects, HUD anchors, gauge slots) are only meaningful in that space,
so reproducing them requires drawing in the same space rather than in screen pixels.

## Decision

- Every scene draws in **640×960 virtual units**. `Gfx.VW/VH` are the canvas.
- The **Y axis points down**; `Gfx.ortho(0, VW, VH, 0)` flips the projection so `(0,0)` is the
  top-left corner, matching how the original's coordinates read.
- `GameRenderer` maps the canvas with `scale = min(width / 640, height / 960)` and centres it,
  so a **3:2 tablet fills the screen** and a 16:9 phone gets top/bottom bars.
- Touch events are inverted through the same transform, so scenes only ever see virtual units.
- `Scene.onTouch` returns the next `Scene` (or `null` to stay). `GameRenderer` performs the
  switch and calls `enter()` — scenes never talk to the view.
- The frame loop is capped at **60 fps** with `SystemClock.sleep` on the remaining budget.
  `GLSurfaceView` otherwise spins `RENDERMODE_CONTINUOUSLY` as fast as the GPU allows, which
  pegs a core for no visual benefit.

## Consequences

- One set of layout constants for every device; no density buckets, no `dp`.
- Non-3:2 screens keep the bars. That is deliberate: stretching would break the measured
  spacing that the whole port is trying to preserve.
- Anything that needs real pixels (nothing does today) would have to go through `GameRenderer`.
