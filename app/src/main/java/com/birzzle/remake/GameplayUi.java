package com.birzzle.remake;

final class GameplayUi {
    static final Ui.Box PAUSE = new Ui.Box(8, 8, 122, 122);
    static final Ui.Box RESUME = new Ui.Box(100, 350, 440, 68);
    static final Ui.Box RESTART = new Ui.Box(100, 460, 440, 68);
    static final Ui.Box MENU = new Ui.Box(100, 570, 440, 68);
    private static final Ui.Box PAUSE_LABEL = new Ui.Box(19, 24, 100, 61);
    private static final int[] COLORS = {
            0xf5e8d3, 0x78b6f0, 0xee91c1, 0xffad6f, 0x8ae0a0, 0xf4777b, 0xb598ed, 0xf4dc7c
    };

    private GameplayUi() {}

    static void challengeBoard(Gfx g, Ui ui, GameMode mode, ModeObjective objective,
                               float left, float bottom, int columns, float cell) {
        boolean frost = mode == GameMode.FROST;
        ui.block(g, 0, 0, 640, 960, frost ? 0x142d48 : 0x193c33, 1);
        float top = bottom - mode.rows * cell;
        ui.block(g, left - 12, top - 12, columns * cell + 24, mode.rows * cell + 24, Ui.INK, 0.8f);
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < mode.rows; y++) {
                float x0 = left + x * cell + 2, y0 = top + y * cell + 2;
                boolean frozen = objective.frozen(x, y);
                int color = frozen ? 0x557da2 : frost ? 0x284460 : 0x2b5446;
                ui.block(g, x0, y0, cell - 4, cell - 4, color, 1);
                if (frozen) ui.block(g, x0 + 5, y0 + 5, cell - 14, 5, 0xc9f2ff, 0.95f);
            }
        }
    }

    static void challengeHud(Gfx g, Ui ui, GameMode mode, ModeObjective objective,
                             int accent, double left, int score, boolean closing) {
        ui.button(g, PAUSE_LABEL, "Pause", accent, !closing);
        ui.centered(g, mode.title, 320, 33, 40, Ui.PAPER);
        ui.centered(g, (int) Math.ceil(left) + "s", 553, 43, 32, Ui.PAPER);
        if (mode == GameMode.FROST) {
            ui.centered(g, "Wave " + objective.wave() + "/" + ModeObjective.WAVES
                    + "   Ice " + objective.iceLeft(), 320, 130, 31, accent);
            ui.centered(g, "Clear tokens on iced cells", 320, 181, 25, Ui.MUTED);
        } else {
            ui.centered(g, "Growth " + objective.cleared() + "/" + ModeObjective.CANOPY_TARGET,
                    320, 122, 30, accent);
            ui.centered(g, "Colors " + objective.colorCount() + "/" + ModeObjective.COLOR_TARGET,
                    320, 168, 25, Ui.MUTED);
            for (int tier = 0; tier < 5; tier++) {
                ui.block(g, 129 + 78 * tier, 864 - tier * 8, 70, 14 + tier * 8,
                        tier < objective.cleared() / 9 ? accent : 0x294d40, 1);
            }
        }
        ui.centered(g, "Score " + score, 320, 897, 28, Ui.PAPER);
    }

    static void token(Gfx g, Ui ui, int tile, float cx, float cy, float scale, float alpha) {
        boolean power = tile >= BoardRules.POWER;
        float size = 28 * scale;
        if (tile == BoardRules.BRAMBLE) {
            ui.block(g, cx - size, cy - size, size * 2, size * 2, 0x5b4338, alpha);
            ui.block(g, cx - size / 2, cy - size / 2, size, size, 0xb6d879, alpha);
            return;
        }
        int color = COLORS[power ? (tile - BoardRules.POWER) % COLORS.length : tile];
        ui.block(g, cx - size, cy - size, size * 2, size * 2, color, alpha);
        ui.block(g, cx - size + 4 * scale, cy - size + 4 * scale, size * 1.72f,
                5 * scale, 0xffffff, alpha * 0.72f);
        if (power) {
            String symbol = switch (BoardRules.Power.of(tile)) {
                case EMBER -> "*";
                case SWEEP -> "-";
                case PRISM -> "o";
                case VORTEX -> "+";
            };
            if (alpha > 0.4f) ui.centered(g, symbol, cx, cy - 20 * scale, 38 * scale, Ui.INK);
        } else {
            float mark = (tile % 4 + 1) * 4 * scale;
            ui.block(g, cx - mark, cy, mark * 2, 5 * scale, Ui.INK, 0.63f * alpha);
            if (tile >= 4) ui.block(g, cx - 8 * scale, cy + 9 * scale, 16 * scale, 3 * scale, Ui.INK, 0.63f * alpha);
        }
    }

    static void pause(Gfx g, Ui ui, int accent) {
        ui.panel(g, accent);
        ui.centered(g, "Paused", 320, 243, 45, Ui.PAPER);
        ui.button(g, RESUME, "Resume", accent, true);
        ui.button(g, RESTART, "Restart", accent, true);
        ui.button(g, MENU, "Menu", accent, true);
    }

    static void result(Gfx g, Ui ui, RunResult run, Profile profile, float time, boolean done, boolean saved) {
        int accent = Ui.accent(profile.theme());
        if (time < 0.8f) {
            ui.centered(g, run.won() ? "Goal reached" : run.mode() == GameMode.CLASSIC ? "Game over" : "Time up",
                    320, 410, 49, Ui.PAPER);
            return;
        }
        ui.panel(g, accent);
        ui.centered(g, run.mode().title + " results", 320, 191, 36, Ui.PAPER);
        ui.centered(g, "Score " + run.score(), 320, 264, 43, accent);
        ui.label(g, "Level " + run.level(), 105, 360, 27, Ui.PAPER);
        ui.label(g, "Best chain " + run.maxCombo(), 324, 360, 27, Ui.PAPER);
        ui.label(g, "Cleared " + run.removed(), 105, 411, 27, Ui.PAPER);
        ui.label(g, "Time " + run.seconds() + "s", 324, 411, 27, Ui.PAPER);
        if (run.mode() == GameMode.PANDORA) {
            ui.label(g, "Collected " + run.collected(), 105, 472, 27, Ui.PAPER);
            ui.label(g, "Coins +" + run.coins(), 324, 472, 27, Ui.PAPER);
            ui.centered(g, "Balance " + profile.balance(), 320, 535, 30, accent);
        } else if (run.mode() != GameMode.CLASSIC) {
            ui.centered(g, run.won() ? "Goal reached" : "Goal incomplete", 320, 505, 30, accent);
        }
        if (!done) ui.centered(g, "Saving result...", 320, 651, 25, Ui.MUTED);
        else if (!saved) ui.centered(g, "Could not save this result", 320, 651, 25, Ui.MUTED);
        ui.button(g, Ui.LEFT, "Menu", accent, done);
        ui.button(g, Ui.RIGHT, done && !saved ? "Retry save" : "Play again", accent, done);
    }
}
