# Tech debt

Items below were hiding behind a code comment. The comment is gone, the hack is not — each entry
is written to be pasted straight into the issue tracker (title, body, labels), then deleted from
this file.

## 1. Rename `Gfx.drawCentered2`

**Labels:** refactor, good first issue

`drawCentered2(Region, cx, cy, sx, sy, alpha)` scales X and Y independently, but the `2` says
nothing. It previously required a comment to explain itself. Rename to `drawCenteredScaled` and
update the four call sites in `PandoraScene` (bird stretch, glow clouds).

## 2. HUD geometry is a wall of literals

**Labels:** refactor

`drawScore()` positions the score at `556f, 20f`; the tree gauge uses `30, 181, 555, 24`; the
alert overlay `15, 145, 610, 117`; the time gauge `70, 500`. The values are correct — measured
from screenshots, see ADR 0006 — but they are unnamed and repeated across methods. Extract a
`HudLayout` (or a set of `static final` rects) so a reader can tell "this is the score window"
from "this is a number someone tuned".

## 3. `PlistAtlas` parses XML with regexes

**Labels:** bug

The plist loader matches `<key>…</key><dict>…</dict>` with `Pattern.DOTALL` and assumes a very
specific key order and formatting. It works for the atlases shipped with Birzzle 2.21 and nothing
else, and it fails silently (a missing frame becomes a null sprite). Replace with a real XML pull
parser, or fail loudly on an unparsed frame.

## 4. Rendering and effect state still dominate `PandoraScene`

**Labels:** refactor, architecture

Matching, hint selection and the repair schedule now live in `BoardRules` and `DeadlockRecovery`.
`GameplayUi` draws the challenge HUDs, pause and results. The sprite animations, effect timelines
and Classic/Pandora HUD drawing still live in `PandoraScene`. The ADRs record the behavior to
preserve if these parts are extracted after device checks.
