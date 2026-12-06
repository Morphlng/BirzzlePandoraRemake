# 0001 — Comments are a working tool; ADRs are the record

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

The first audit of this codebase found 122 comment lines across 12 files: roughly 100 restating
the line below them, one describing a bug fixed two commits earlier, five explaining around a
hack, and about a dozen holding the only explanation of a tuning constant or an effect timing.
The useful part was buried in noise that had already gone stale.

Banning comments outright would be the wrong fix. Comments are how people think out loud while
writing code, and a build that fails on a `//` pushes that thinking somewhere worse — commit
messages nobody reads, or no thinking at all.

## Decision

- **Nothing in the build forbids comments.** `./gradlew commentReport` prints the current debt
  per file and the drift since the last cleanup. It never fails.
- **`./gradlew commentBaseline` snapshots** the current counts into
  `config/comment-baseline.txt` after a sweep. That file is a reference point, not a budget.
- **Decisions that outlive the change go to `docs/adr/`**: tuning constants, ordering
  constraints, parity choices measured from the original. A reviewer who needs a paragraph of
  explanation should ask for an ADR rather than a comment block.
- **Cleanup is periodic and deliberate**, run with `.agents/skills/delete-comment` — typically
  before a release, or when `commentReport` gets loud. The 2026-12-06 sweep took 122 → 0.

## Consequences

- Comments will accumulate between sweeps. That is accepted; the report makes the pile visible
  instead of pretending it does not exist.
- A comment that contradicts the code is now the worst outcome, because nothing forces a sweep.
  Keeping the cadence matters more than the rule that used to enforce it.
- Refactors that remove a comment must not silently drop its decision: check `docs/adr/` first.
