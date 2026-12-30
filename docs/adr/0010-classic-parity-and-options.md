# 0010 — Classic parity pass and original-style options

- **Status:** Classic tuning, saves and feedback superseded by [0011](0011-classic-play.md)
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
- Any bird with at least one open side **inside the board** can be picked — not only the top of a
  column (the original's rule: a bird surrounded on all four sides is stuck, everything else can be
  lifted). The frame, the floor and the sky above row 0 are walls, not gaps: a floor bird boxed in
  left/right/above stays put. Power birds are draggable too, because they keep their colour; only
  boxes, letters and brambles are immovable. A tap on a power bird does nothing
  (`ExecuteTouchPop` in `libbirzzle.so` is the shop's Touch Pop item, not a board action); power
  birds only fire from a match. The drop target is another column's top, computed as the first
  empty cell above that stack; a full column rejects the throw. There is no match requirement and
  no bounce: the source shrinks by one, the target grows by one.
- A throw may be started while the previous clear is still animating. It is buffered and applied
  as soon as the board settles, and a **2.5 s** combo deadline keeps the chain counter alive
  (1.8 s of on-screen `COMBO` text), so consecutive manual throws build combos and power birds
  like the original.
- Deadlock repairs are disabled outside the challenge modes: with stacking there is always a
  legal rearrangement, and the original never reshuffles.
- The Classic level bar is driven by **cleared groups**, not score or wall time. The level table
  recovered from `libbirzzle.so` (`CClassicLevelManager::InitLevelData`) needs 50/60/60/50/80/80/80/90/90
  groups for levels 1..9, and the auto-rise interval is 1000/10/6/7/5.5/4.5/3.5/5/4 groups
  (level 1 never auto-rises). Normal pressure is a **bottom line-up** (`LineUp`); a level-up drops a
  full seven-bird row from the **top** (`PrepareUpperLine`/`DropUpperLine`).
- The top row is therefore shown, not teleported: from level 2 on, a preview row bobs above the
  board under the fence, and a new row is dropped from there on the level's interval.
- A throw leaves the finger where it let go: the bird's sprite is re-seated at the release point
  before it springs into the target cell, instead of snapping back to the cell it came from.
- The bird in hand is independent of the board. It is not drawn in its cell, and a group popping
  underneath does not cancel the hold; only a clear that actually removes that bird ends it.
- Matches the **board** makes on its own — a rising row, the upper row, a refill — pop immediately.
  The 0.85 s hesitation belongs to the player's own throw, where it is the window for growing a 3
  into a 4/5. This is what makes refills feel like a chain of explosions rather than a pause.
- An emptied board is topped up the way the original does it: **rows rise from under the floor
  and lift the pile**, one or two at a time, never as single birds dropped in from above. The
  bird count only decides *whether* to refill (under 12 left); the rows that would not fit under
  the tallest column are skipped, so a top-up never shoves a tall stack into the ceiling.
- A formed group does not pop instantly. `CBird::GetExplodeCount` returns **0.85 s** (0.7 s on
  the fast path); the birds vibrate and that timer restarts whenever a new same-color bird joins
  the   group. This is the window that lets a 3 grow into a 4/5 before execution. The port uses the
  same 0.85 s, keeps input live during the shake, and caps one group at 3 s so it cannot stall.
  A bird held in hand does not pause the timer: the group still fires and the held bird drops back
  into its cell.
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

## Known gaps against the original (2026-12-08)

Still unaligned, roughly by player impact:

1. **Classic settlement** — the original shows stage/level results with trophies and a "next"
   card; the port reuses the challenge settlement panel.
2. **GAME TIP tutorial** — the original's first-run tips ("MOVE BIRDS IN THE MIDDLE OF THE PILE")
   are missing; the port has no tutorial overlay.
3. **SAVE & QUIT** — the pause menu lacks it, so leaving mid-run only works via back.
4. **Font** — the original HUD uses `SAF.otf`; the port draws with the system font at similar
   metrics, so glyph shapes differ on close inspection.
5. **Chain banner start** — `pandora_combo_RETINA.plist` ships eight labels
   (`pandora_combo_combo_1..8`); the port maps chain *n* to label *n*, so label 1 (the first
   chain step, the original's short shout) is never drawn and the banner starts one step late.
6. **Pandora board** — 6 × 8 in the original, still 6 × 7 here.
7. **Ice Break** — not implemented (no ice tiles, no crack stages).
8. **Firebird bottom blast** — `SWEEP` clears the column below plus the bottom **two** rows within
   ±1 column; the original looks closer to a full 3 × 3 at the column foot. Needs one more
   frame-by-frame pass.
9. **Score curve** — group scoring is linear in group size; the original weights 4/5/6 chains
   more heavily, so long-run scores run low.
10. **Rendering smoothness** — the port runs at a steady 60 fps but still spends more per frame on
    per-bird spring tweening than the native build; no interpolation stalls remain.
