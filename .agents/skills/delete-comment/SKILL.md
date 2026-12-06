---
name: delete-comment
description: Sweep the comments out of this repository. Classifies every comment as tautology, excuse, stale or decision record, deletes the noise, moves real decisions into docs/adr, files tech debt for the hacks they were hiding, and snapshots the result. Use when asked to clean up comments, before a release, or when ./gradlew commentReport gets loud.
---

# delete-comment

Comments are allowed in this codebase while you work (ADR 0001). This skill is the periodic
sweep: it turns a pile of accumulated comments into zero comments plus a few ADRs.

Run it deliberately, not on every PR.

## What a comment can be

| Kind | Test | Action |
|---|---|---|
| **Tautology** | Repeats the line below, the method name, or a field name. `// 1. draw sky` above `draw(sky)`. | Delete. |
| **Excuse** | Explains *around* a hack: a bad name, a magic number, a function that lies about what it does. | Delete **and file an issue** for the underlying hack. |
| **Stale** | Mentions a bug that is fixed, a class that was renamed, a behaviour that changed. | Delete. History lives in git. |
| **Decision record** | A non-obvious *why*: a tuning constant, an ordering constraint, a parity choice measured from the original. | Move to `docs/adr/NNNN-*.md`, then delete. |

If a comment is a decision record **and** an excuse (it explains a hack you should fix), do both:
write the ADR for the constraint, file the issue for the hack.

## Procedure

0. **Measure.** `./gradlew commentReport` prints per-file counts and the drift since the last
   sweep. If the number is small, say so and stop — do not churn a codebase for ten comments.

1. **Inventory.** List every comment with file and line:
   ```bash
   for f in app/src/main/java/com/birzzle/remake/*.java; do
     echo "== $f"; grep -nE '^\s*(//|/\*|\*)' "$f"
   done
   ```
   Read the surrounding code for each one — a comment's category is a property of the code, not
   of the sentence.

2. **Classify** into a table before touching anything. Expect most comments to be tautologies.

3. **Write the ADRs first.** One record per *cluster* of decisions, not per comment. A good ADR
   says what was measured, what was chosen, and what it costs. Keep them under ~40 lines.
   If the sweep is partial, only write ADRs for what you are about to delete.

4. **Delete.** Strip comments mechanically (string- and char-aware, comment-only lines removed
   entirely rather than left blank), then read the diff:
   ```bash
   git diff --stat
   git diff app/src/main/java
   ```

5. **Verify.** `./gradlew assembleDebug` must pass. Compilation proves nothing was cut; read the
   diff for what a compiler would not catch.

6. **File the debt.** Every Excuse becomes an entry in `docs/tech-debt.md` with a ready-to-paste
   title and body. Delete the entry once the issue exists in the tracker.

7. **Snapshot.** `./gradlew commentBaseline` records the new counts in
   `config/comment-baseline.txt`. That file is a reference point for the next sweep's drift
   number, not a budget.

8. **Report** the actual delta: `git diff --shortstat`, files touched, comments left, ADRs added.

## Rules

- Never delete code to make a comment unnecessary. Delete the comment, file the issue.
- Never move a decision into an ADR and change its meaning while doing it.
- Do not invent rationale. If nobody knows why a constant is what it is, say so in the ADR
  ("value inherited from the original, not re-derived") rather than guessing.
- A partial sweep is a valid outcome: clean what you understand, leave the rest for next time.
  Do not break working code to hit zero.
- Keep the ADR index in `docs/adr/README.md` up to date.
