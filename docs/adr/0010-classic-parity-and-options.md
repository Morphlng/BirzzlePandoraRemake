# 0010 — Classic parity pass and original-style options

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

A side-by-side audit against the original 2.21 build (Android 11 x86 emulator) found four
structural mismatches that made Classic feel like a different game:

- The original Classic board is **7 columns × 9 rows** with a ~74.5 px cell. This port used
  6 × 7 with a 90 px cell, so the board had no headroom and every stack looked oversized.
- The original is a **stacking game**, not a swap match-3: only the top bird of a column can be
  lifted, and it is thrown onto the top of another column. Its own tips ("MOVE BIRDS IN THE
  MIDDLE OF THE PILE", "MOVE THE BIRDS PASS THROUGH STACKS OF BIRDS") show a bird being carried
  across the pile and placed on another stack.
- The original does **not** rise on a short timer. Standing idle for three minutes left the
  board unchanged. In the same session the score reached ~4200 and the stack had gained one row,
  which fits a score-gated rise rather than a clock.
- The original top bar is a **level progress bar** (score 4200 ≈ 26 %), not a stack-danger meter.
  The learned-from-first-principles danger gauge belongs to this port only.

The options screen was also a port-specific cream card ("Music / Sound effects / Theme shop").
The original uses a dark green leaf frame with SETTINGS / ABOUT tabs, SOUND AND VIBRATION
toggles and a home button. Login and in-app purchases are intentionally out of scope.

## Decision

- Classic uses 7 columns × 9 rows, 74.5 px cells, `gridLeft = 61`, `gridBottom = 912`, four
  starting rows and a 0.74 bird sprite scale. Pandora and the challenge modes keep 6 columns.
- Any normal bird with at least one open side can be picked (the original's rule: a bird surrounded on
  all four sides is stuck). Boxes and power birds are not draggable; tapping a power bird blasts it. The drop target is another column's top, computed as
  the first empty cell above that stack; a full column rejects the throw. There is no match
  requirement and no bounce: the source shrinks by one, the target grows by one.
- A throw may be started while the previous clear is still animating. It is buffered and applied
  as soon as the board settles, and a 1.4 s combo deadline keeps the chain counter alive, so
  consecutive manual throws build combos and power birds like the original.
- Deadlock repairs are disabled outside the challenge modes: with stacking there is always a
  legal rearrangement, and the original never reshuffles.
- The Classic level bar is driven by **cleared groups**, not score or wall time. The level table
  recovered from `libbirzzle.so` (`CClassicLevelManager::InitLevelData`) needs 50/60/60/50/80/80/80/90/90
  groups for levels 1..9, and the auto-rise interval is 1000/10/6/7/5.5/4.5/3.5/5/4 groups
  (level 1 never auto-rises). Normal pressure is a **bottom line-up** (`LineUp`); a level-up drops a
  full seven-bird row from the **top** (`PrepareUpperLine`/`DropUpperLine`), which is the row seen
  under the fence in the original.
- A formed group does not pop instantly. `CBird::GetExplodeCount` returns **0.85 s** (0.7 s on
  the fast path); the birds vibrate and that timer restarts whenever a new same-color bird joins
  the group. This is the window that lets a 3 grow into a 4/5 before execution. The port uses the
  same 0.85 s, keeps input live during the shake, and caps one group at 3 s so it cannot stall.
- Power birds are ordinary color tiles that also carry a kind. A group of 4/5/6/7 spawns the
  original item sprite — `itemBomb`, `itemFirebird`, `itemLightning`, `itemBlackhole`. They are
  not tappable; they activate when matched with two more same-color birds, exactly like the
  original. Effects: bomb = 3×3; firebird = the whole column below it plus a 3×3 burst at the
  column bottom, with a travelling flame and a delayed bottom explosion; lightning = its row and
  column; blackhole = every cell within Manhattan distance 6 (most of the board). Effects chain:
  a power tile caught in another power's blast fires too.
- The options screen uses the original `Images/options` atlas: leaf background, SETTINGS/ABOUT
  tabs, SOUND and VIBRATION toggles, credits and the home button. Theme shop, SNS accounts and
  purchase flows are removed. Vibration is stored in the profile and used for clear feedback.

## Consequences

- Classic now spends its first minutes with the same quiet, bottom-aligned 4-row pile as the
  original, and pressure only arrives when the player scores.
- Old saves keep working: the vibration flag defaults to true and the removed theme shop leaves
  the stored theme fields untouched.
- Pandora still uses the port-specific timer and HUD; bringing it to 6 × 8 with the original
  result page is the next parity step.
