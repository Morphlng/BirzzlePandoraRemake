# 0006 — HUD geometry is measured from original screenshots

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

There is no layout data to port: the original's UI is baked into atlases and positioned by
native code we do not have. The only source of truth is 1080×1920 screenshots, converted by
`virtual = (screen - 150) / 1.6875` for the letterboxed canvas.

## Decision

The literals in `PandoraScene` are **measurements**, not round numbers, and they are not to be
"tidied":

| What | Value (virtual px) |
|---|---|
| Grid | `GRID_LEFT 50`, `CELL 90`, 6 columns |
| Pandora board | `10, 150, 620 × 736`, grid bottom `800`, 6 rows |
| Classic board | `25, 90, 590 × 857`, grid bottom `915`, 7 rows |
| Bird draw scale | `1.08` (100 px art in a 90 px cell) |
| Pandora score window | `x 489..624`, `y 16..61`, text centred at `556`, top `20`, scale `0.50` |
| Tree gauge bar | `30, 181`, `555 × 24`; alert overlay `15, 145`, `610 × 117` |
| Time gauge | white fill from `x 70`, `500` wide, badge centre `80 + 466 × remaining` |

Changing any of them means re-measuring against a screenshot, not nudging until it looks fine.

## Consequences

- The numbers look arbitrary because they are. Expect a reviewer to ask.
- Because the canvas is fixed ([0002](0002-virtual-canvas-and-frame-loop.md)), these values hold
  on every device without density scaling.
- A future refactor should lift them into named constants (see the tech-debt list), but the
  *values* must survive verbatim.
