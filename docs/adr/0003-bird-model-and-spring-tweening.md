# 0003 — Birds are objects with independent visual positions

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

The first implementation stored colours in an `int[6][7]` and drew each cell at a fixed
position. Clearing a group removed it instantly and dropped a white particle cloud on top to
hide the pop, which reads as a teleport next to the original's bouncy motion.

## Decision

The board is `Bird[6][7]`, and every bird carries:

- a stable `id`,
- a **logical cell** (`gx`, `gy`) used by the rules,
- an **independent visual centre** (`x`, `y`) used by the renderer,
- spring velocity (`vx`, `vy`), plus `dying/dieT` (clear animation) and `pop/flash` (impulses).

Each frame `updateBirds` integrates `(x, y)` toward `(cellCx(gx), cellCy(gy))` with a spring:
`K = 720`, `D = 26` (ω ≈ 27, ζ ≈ 0.49), sub-stepped at 1/120 s, capped at 880 px/s, snapped
within 0.35 px. Slightly under-damped on purpose: birds overshoot and settle instead of
arriving dead.

Because the animation targets are just "where the bird's cell is", falling, rising, swapping and
bounce-back all reuse the same integration. Nothing special-cases a movement type, and retargeting
mid-flight (a swap that has to be undone) is free.

## Consequences

- Rules never read `x/y`; rendering never reads `gx/gy` for position (only for cell-relative
  effects such as the hover jitter).
- `Bird` identity survives compaction, which is what makes a per-bird clear animation possible.
- A bird drawn mid-flight can be one cell away from its logical cell. Any code that maps a touch
  to a bird must go through `cellX/cellY`, not through the drawn position.
- The spring is integrated with a fixed 1/120 s sub-step and a substep guard; changing `K` or `D`
  demands re-checking stability at the 0.05 s clamped frame delta.
