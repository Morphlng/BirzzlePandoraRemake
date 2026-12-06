# Tech debt

Items below were hiding behind a code comment. The comment is gone, the hack is not — each entry
is written to be pasted straight into the issue tracker (title, body, labels), then deleted from
this file.

## 1. Rename `Gfx.drawCentered2`

**Labels:** refactor, good first issue

`drawCentered2(Region, cx, cy, sx, sy, alpha)` scales X and Y independently, but the `2` says
nothing. It previously required a comment to explain itself. Rename to `drawCenteredScaled` and
update the four call sites in `PandoraScene` (bird stretch, glow clouds).

## 2. `PandoraScene.ensurePlayable()` does not ensure anything

**Labels:** bug, refactor

The method only arms `fixTimer`; the actual repair happens 0.5 s later in `update()`. The name
promises a synchronous guarantee that does not exist, which is easy to misuse. Rename to
`schedulePlayabilityFix()` (or inline it) and make the pending state (`fixTimer`, `fixTries`)
explicit in one place instead of being read from three.

## 3. HUD geometry is a wall of literals

**Labels:** refactor

`drawScore()` positions the score at `556f, 20f`; the tree gauge uses `30, 181, 555, 24`; the
alert overlay `15, 145, 610, 117`; the time gauge `70, 500`. The values are correct — measured
from screenshots, see ADR 0006 — but they are unnamed and repeated across methods. Extract a
`HudLayout` (or a set of `static final` rects) so a reader can tell "this is the score window"
from "this is a number someone tuned".

## 4. `PlistAtlas` parses XML with regexes

**Labels:** bug

The plist loader matches `<key>…</key><dict>…</dict>` with `Pattern.DOTALL` and assumes a very
specific key order and formatting. It works for the atlases shipped with Birzzle 2.21 and nothing
else, and it fails silently (a missing frame becomes a null sprite). Replace with a real XML pull
parser, or fail loudly on an unparsed frame.

## 5. `PandoraScene` is ~1,500 lines

**Labels:** refactor, architecture

It owns layout, rules, animation state, HUD drawing, input and effects. Every other item in this
list is a symptom. A sensible split is: `Board` (grid, matching, compaction, deadlock), `Effects`
(particles, popups, specials), `Hud` (Pandora/Classic chrome), leaving the scene as a thin
coordinator. Do this **after** the ADRs in `docs/adr/` exist — they are the contract the split has
to preserve.
