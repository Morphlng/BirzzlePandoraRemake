# 0004 — Clear → compact → fall → chain, and why nothing refills from the top

Power placement was updated by [0009](0009-playability-objectives-and-settlement.md).

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

Matching, scoring and drawing all want the board in a different state at the same instant. The
first version resolved everything synchronously inside one `while` loop, so a 5-chain cascade
looked like a single teleport with a number on it.

The original's columns are bottom-aligned and **ragged at the top** — there is no gravity-fed
refill from above. Reproducing that means a cleared column simply gets shorter.

## Decision

Clearing runs as a three-state machine, driven by `phase`:

1. **`PH_CLEAR` (0.15 s)** — matched birds are marked `dying`, not removed. They scale to 1.28×
   while an additive white copy is drawn over them, then shrink to 0.1× and fade. The board is
   frozen during this so nothing falls underneath the flash.
2. **`applyClear`** — dying birds leave the grid, each column compacts downward, `gy` is updated
   (the spring carries the visual position), and deferred power birds are placed.
3. **`PH_FALL` (0.20 s**, ends early once every bird is within 1.2 px and 40 px/s) — if the
   settled board still has a match, `stepResolve` runs again with `chain + 1`; otherwise
   `finishResolve` fires the combo banner and re-checks playability.

Power birds from a 4+ group are recorded in `pendingPowers` during `PH_CLEAR` and applied after
compaction, replacing the top bird of their column. Placing them before compaction would let the
compaction move them.

**No refill from the top.** New birds only enter through the timed row rise (see
[0005](0005-row-rise-pacing-and-deadlocks.md)). That is what keeps columns bottom-aligned and
ragged, matching the original's screenshots.

## Consequences

- A big cascade can leave the board nearly empty; the rise pacing in ADR 0005 is what stops the
  player from waiting on an empty board.
- Input is blocked while `phase != PH_IDLE` or a swap is in flight, so the player can never act
  on a half-compacted board.
- Chain depth is expressed as time (0.35 s per step), so a long cascade is readable instead of
  instant. Score, popups and audio fire per step.
- The 0.20 s fall is a floor, not a wait: settled boards advance immediately.
