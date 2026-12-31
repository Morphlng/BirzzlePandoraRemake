package com.birzzle.remake;

final class ClassicUi {
    static final Ui.Box HELP = new Ui.Box(111, 423, 418, 63);
    static final Ui.Box RESTART = new Ui.Box(111, 593, 418, 63);
    static final Ui.Box EXIT = new Ui.Box(111, 678, 418, 63);
    static final Ui.Box RETRY_SAVE = new Ui.Box(111, 459, 418, 63);
    static final Ui.Box LEAVE_UNSAVED = new Ui.Box(111, 592, 418, 63);

    private ClassicUi() {}

    // White-texture primitives stay in a single batch across all marked cells.
    static void corners(Gfx g, Ui ui, float cx, float cy, float radius, int color, boolean subtle) {
        float arm = subtle ? 10 : 15;
        float line = subtle ? 3 : 4;
        float alpha = subtle ? 0.85f : 1f;
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dy = -1; dy <= 1; dy += 2) {
                float x = cx + dx * radius, y = cy + dy * radius;
                ui.block(g, x - (dx > 0 ? arm : 0), y - (dy > 0 ? line : 0), arm, line, color, alpha);
                ui.block(g, x - (dx > 0 ? line : 0), y + (dy > 0 ? -arm : line), line, arm - line, color, alpha);
            }
        }
    }

    static void panel(Gfx g, Ui ui) {
        ui.rounded(g, 62, 187, 516, 590, 32, 0xf0bb68);
        ui.rounded(g, 69, 194, 502, 576, 27, 0x163d34);
    }

    static void button(Gfx g, Ui ui, Ui.Box box, String label, int color) {
        ui.rounded(g, box.x(), box.y() + 5, box.w(), box.h(), 17, 0x08291f);
        ui.rounded(g, box.x(), box.y(), box.w(), box.h(), 17, color);
        ui.centered(g, label, box.x() + box.w() / 2, box.y() + (box.h() - 35) / 2, 31, 0x15362e);
    }
}
