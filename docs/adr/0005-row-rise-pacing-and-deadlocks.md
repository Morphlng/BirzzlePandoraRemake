# 0005 — Row rise pacing, deadlock policy, opening reroll

Opening generation and repair scheduling were updated by
[0009](0009-playability-objectives-and-settlement.md).

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

Classic has no timer, so it needs a pressure mechanic with a readable failure condition. Pandora
needs the board to keep moving for two minutes. The first attempt used a flat 12 s / 15 s timer
and players could clear most of the board and then sit with nothing to do for the remainder of
the interval.

Two facts were measured on the original (Android 11 x86 emulator, `targetSdk 22`):

- Standing idle for 39 s changes **nothing** — the board, column heights and score are identical.
  The original has no timer-driven rise; its board changes are driven by clearing.
- The original's columns are bottom-aligned and ragged, and a dead board is resolved by new birds
  arriving, not by recolouring the board.

## Decision

The rise is a deliberate addition for this port, but it is **density-scaled** so it never leaves
the player idle:

- `riseInterval() = fast + (base - fast) * k²`, where `k = min(1, density / 0.60)`,
  `base = 12 s` (Classic) / `15 s` (Pandora), `fast = 2.4 s` / `3 s`.
  Density is `birds / (6 × rows)`, so a full board keeps the original pace and an empty one
  refills quickly.
- After a clear that leaves density below 0.30, the next rise is pulled to **0.45 s**.
  After each rise below density 0.34, the following one is pulled to **1.1 s**, until the board
  is playable again.
- **Deadlock:** a board with no legal swap first gets a row pushed in (at most 2 consecutive
  attempts, and only while `maxH <= rows - 2`, so it cannot push the player into a loss); only
  then does it reshuffle, with an animation.
- **Opening:** `reset()` re-rolls the starting board up to 30 times until `findHintMove()`
  returns something. Without it a dead opening would immediately trigger the push-row fallback
  and start the player one row higher than intended.

## Consequences

- Pacing is tuned, not identical to the original — documented as a known difference in the README.
- Classic's failure is now legible: the stack grows, the gauge fills, 2.5 s of red warning, game
  over. Clearing lowers the stack, so the mechanic is bidirectional.
- Pushing a row on deadlock changes the board without the player acting; it is capped at two rows
  and prefers the player's familiar action (new birds) over the jarring one (recolour).
