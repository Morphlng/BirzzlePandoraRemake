# Architecture Decision Records

Every decision that outlives the change lives here instead of in a code comment: tuning
constants, ordering constraints, parity choices measured from the original.

Comments are not banned (see [0001](0001-record-architecture-decisions.md)) — they are a working
tool that goes stale. `./gradlew commentReport` shows how much of that debt has piled up since
the last sweep, and `.agents/skills/delete-comment` is the sweep.

| # | Decision |
|---|---|
| [0001](0001-record-architecture-decisions.md) | Comments are a working tool; ADRs are the record |
| [0002](0002-virtual-canvas-and-frame-loop.md) | 640×960 virtual canvas, y-down, letterboxed, 60 fps |
| [0003](0003-bird-model-and-spring-tweening.md) | Birds are objects with independent visual positions |
| [0004](0004-clear-cascade-pipeline.md) | Clear → compact → fall → chain, and why nothing refills from the top |
| [0005](0005-row-rise-pacing-and-deadlocks.md) | Row rise pacing, deadlock policy, opening reroll |
| [0006](0006-hud-geometry-from-screenshots.md) | HUD geometry is measured from original screenshots |
| [0007](0007-build-time-asset-fetch.md) | Art and audio are fetched at build time, never committed |
| [0008](0008-effect-parity-with-original.md) | Effect timings chosen to approximate the original |
| [0009](0009-playability-objectives-and-settlement.md) | Shared board rules, objectives and local settlement |
| [0010](0010-classic-parity-and-options.md) | Classic 7×9, free drag/drop and options |
| [0011](0011-classic-play.md) | Classic opening, pressure, pause checkpoints and rendering |
| [0012](0012-classic-recordings.md) | Classic recording comparison and replay fixtures |

## Writing one

Copy the shape of an existing record: `Status`, `Context`, `Decision`, `Consequences`.
Number sequentially, never renumber, never delete — supersede with a new record and mark the
old one `Superseded by NNNN`.

Keep it short. An ADR that nobody reads is the same failure as a comment that nobody trusts.
