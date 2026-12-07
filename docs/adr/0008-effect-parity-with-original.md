# 0008 — Effect timings chosen to approximate the original

The clear now uses an original eight-direction particle burst. The table records the earlier
effect and its timing decisions.

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

The original's effects were driven by a native engine we cannot read. What is recoverable is
behaviour: frame-stepping recordings of the original at 30 fps, and the atlas frames it uses.
The user's brief is "the feel must match", so every timing below was tuned against those frames
rather than invented.

## Decision

| Effect | Implementation |
|---|---|
| Clear | 0.15 s: scale 1 → 1.28 over the first 42 %, then shrink to 0.1 and fade; an additive white copy of the sprite is composited on top while `k < 0.55`; a 60 px cloud behind it grows 0.85 → 2.0 |
| Group burst | For groups ≥ 3, one extra cloud at the centroid, scale 0.8 → 2.1, additive |
| 4+ special | 12-frame firebird strip over 0.55 s, additive, plus 6 stars |
| Score popup | White copy at 1.14× behind a pink copy; `easeOutBack` pop-in over 0.14 s; rises 46 px; fades after 62 % of a 1.05 s life |
| Combo | Screen shake applied to bird positions only (never the HUD), 12 stars, 2–8 banner |
| Idle hint | Two additive clouds at 2.05× and 2.60× around the bird plus an additive white copy of the sprite, pulsing at 8 rad/s; **no positional jitter** — the original's hint is a static radial burst on the sprite |
| Deadlock reshuffle | 0.34 s gather to 0.84×, recolour under a full-screen additive white flash, 0.28 s bounce back with a 7 % overshoot |

The 60×60 cloud sprite is drawn at 2.0–3.4× because at its native size it is fully hidden behind
a 108 px bird.

## Consequences

- The clear is still an approximation: the original shows a **radial star burst**, this uses mist
  plus star sprites. Listed as a known difference.
- All timings assume the 60 fps cap from [0002](0002-virtual-canvas-and-frame-loop.md); they are
  expressed in seconds, not frames, so a dropped frame does not desynchronise them.
- Shake moves birds but not the HUD, which is what keeps the board readable while it pulses.
