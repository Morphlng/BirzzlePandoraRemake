# 0009 — Share board rules and commit each finished run once

- **Status:** Accepted

The board checks the same four-way adjacency and connected groups for input, hints and recovery.
An opening must have a legal move and no existing group. A scheduled repair has one deadline.
It may add two safe rows, then recolors the board while preserving special tiles. A sparse
layout with no room for a match pattern waits for the next rise.

Each group that creates a power keeps one of its cleared cells. The new tile compacts with the
other birds. A power is tapped in place and its own cell is included in its clear effect.
Canopy brambles can be cleared by an effect or a neighboring match.

The Pandora clock advances with foreground play, independently of the animation step cap.
At the deadline, accepted swaps and cascades settle before the run is recorded. GL resources
can be rebound to the current scene without changing the board or restarting a run.

Pandora tracks six distinct slots per round. A completed round advances the level and opens the
slots again. A finished run contributes its score to the local top ten for its mode. Coins,
ranking and the latest settled run ID are written together from one local queue. Relaunching
starts at the menu and restores the profile. An active board remains in memory during the process.

Frost Waves uses three layouts of fixed iced board cells. Canopy tracks normal tiles cleared and
distinct colors. Both use original visual tokens and the shared matching and timing rules.
