package com.birzzle.remake;

final class ClassicUi {
    static final Ui.Box RESUME = new Ui.Box(111, 338, 418, 63);
    static final Ui.Box HELP = new Ui.Box(111, 423, 418, 63);
    static final Ui.Box SOUND = new Ui.Box(111, 508, 418, 63);
    static final Ui.Box RESTART = new Ui.Box(111, 593, 418, 63);
    static final Ui.Box EXIT = new Ui.Box(111, 678, 418, 63);
    static final Ui.Box RETRY_SAVE = new Ui.Box(111, 459, 418, 63);
    static final Ui.Box LEAVE_UNSAVED = new Ui.Box(111, 592, 418, 63);

    private ClassicUi() {}

    static void panel(Gfx g, Ui ui) {
        ui.rounded(g, 62, 187, 516, 590, 32, 0xf0bb68);
        ui.rounded(g, 69, 194, 502, 576, 27, 0x163d34);
    }

    static void button(Gfx g, Ui ui, Ui.Box box, String label, int color) {
        ui.rounded(g, box.x(), box.y() + 5, box.w(), box.h(), 17, 0x08291f);
        ui.rounded(g, box.x(), box.y(), box.w(), box.h(), 17, color);
        ui.centered(g, label, 320, box.y() + 14, 31, 0x15362e);
    }
}
