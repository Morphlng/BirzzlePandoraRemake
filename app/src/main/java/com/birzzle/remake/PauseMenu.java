package com.birzzle.remake;

import java.util.concurrent.CompletableFuture;

/** In-run Classic controls. The saved-run and restart prompts have their own targets. */
final class PauseMenu {
    private static final String ATLAS = "Images/pause/paused_RETINA.plist";
    static final Ui.Box RESUME = new Ui.Box(137, 651, 490, 92);
    static final Ui.Box HELP = new Ui.Box(17, 829, 106, 106);
    static final Ui.Box SOUND = new Ui.Box(17, 695, 106, 106);
    static final Ui.Box RESTART = new Ui.Box(137, 759, 490, 92);
    static final Ui.Box EXIT = new Ui.Box(137, 867, 490, 92);
    private static final Ui.Box[] BUTTONS = {RESUME, HELP, SOUND, RESTART, EXIT};
    static final Ui.Box CONTINUE = new Ui.Box(171, 324, 297, 92);
    static final Ui.Box NEW_GAME = new Ui.Box(171, 432, 297, 92);
    static final Ui.Box CANCEL = new Ui.Box(171, 540, 297, 92);
    private static final Ui.Box SAVED_HELP = new Ui.Box(95, 664, 218, 68);
    private static final Ui.Box SAVED_SOUND = new Ui.Box(327, 664, 218, 68);
    private static final Ui.Box[] SAVED = {CONTINUE, SAVED_HELP, SAVED_SOUND, NEW_GAME, CANCEL};
    private Region panel, soundOn, soundOff;
    private final Region[] normal = new Region[6], pressed = new Region[6];

    void bind(Assets assets) {
        panel = assets.get(ATLAS, "paused_bg.png");
        soundOn = assets.get(ATLAS, "paused_sound_on.png");
        soundOff = assets.get(ATLAS, "paused_sound_off.png");
        String[] names = {"paused_resume", "paused_restart", "paused_savequit"};
        String[] saved = {"main_menu_continue", "main_menu_newgame", "main_menu_cancel"};
        String menu = "Images/main_menu/mainmenu_b_RETINA.plist";
        for (int i = 0; i < names.length; i++) {
            normal[i] = assets.get(ATLAS, names[i] + "_normal.png");
            pressed[i] = assets.get(ATLAS, names[i] + "_push.png");
            normal[i + 3] = assets.get(menu, saved[i] + "_normal@2x.png");
            pressed[i + 3] = assets.get(menu, saved[i] + "_push@2x.png");
        }
    }

    int touch(Scene scene, int action, float x, float y, boolean saved) {
        return scene.tap(action, x, y, saved ? SAVED : BUTTONS);
    }

    void drawSaved(Gfx g, Scene scene, int level, int score) {
        Ui ui = scene.assets.ui();
        ui.caption(g, "SAVED GAME", 320, 211, 43, 0xffdf80);
        ui.caption(g, "LEVEL " + level + "    SCORE " + score, 320, 274, 24, Ui.PAPER);
        button(g, scene, CONTINUE, 3);
        button(g, scene, NEW_GAME, 4);
        button(g, scene, CANCEL, 5);
        savedControl(g, scene, SAVED_HELP, "HOW TO PLAY");
        savedControl(g, scene, SAVED_SOUND, scene.store.current().sound() ? "SOUND ON" : "SOUND OFF");
    }

    private void savedControl(Gfx g, Scene scene, Ui.Box box, String label) {
        Ui ui = scene.assets.ui();
        ui.rounded(g, box.x(), box.y(), box.w(), box.h(), 18, scene.pressed(box) ? 0x092922 : 0x275848);
        ui.caption(g, label, box.x() + box.w() / 2, box.y() + 20, 22, Ui.PAPER);
    }

    void draw(Gfx g, Scene scene, boolean sound, CompletableFuture<Boolean> checkpoint) {
        g.draw(panel, 0, 514, 640, 463, 1);
        Region speaker = sound ? soundOn : soundOff;
        if (speaker != null) {
            float scale = scene.pressed(SOUND) ? 0.77f : 0.9f;
            g.draw(speaker, 70 - speaker.w * scale / 2, 747 - speaker.h * scale / 2,
                    speaker.w * scale, speaker.h * scale, 1);
        }
        button(g, scene, RESUME, 0);
        button(g, scene, RESTART, 1);
        if (checkpoint == null || checkpoint.getNow(false)) button(g, scene, EXIT, 2);
        else ClassicUi.button(g, scene.assets.ui(), EXIT,
                checkpoint.isDone() ? "SAVE FAILED - RETRY" : "SAVING...", 0xffce77);
        if (scene.pressed(HELP)) scene.assets.ui().block(g, 22, 836, 96, 92, 0xffffff, 0.18f);
    }

    private void button(Gfx g, Scene scene, Ui.Box box, int index) {
        Region sprite = scene.pressed(box) ? pressed[index] : normal[index];
        g.draw(sprite, box.x(), box.y(), box.w(), box.h(), 1);
    }
}
