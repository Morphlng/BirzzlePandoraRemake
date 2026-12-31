package com.birzzle.remake;

import java.util.List;
import java.util.concurrent.CompletableFuture;

final class ProfileScene extends Scene {
    enum Page { OPTIONS, RANK }

    private static final String PLIST_OPTION = "Images/options/option_RETINA.plist";
    private static final Ui.Box TAB_SETTINGS = new Ui.Box(60, 72, 260, 72);
    private static final Ui.Box TAB_ABOUT = new Ui.Box(320, 72, 260, 72);
    private static final Ui.Box SOUND_ROW = new Ui.Box(76, 456, 488, 96);
    private static final Ui.Box VIBRATION_ROW = new Ui.Box(76, 553, 488, 96);
    private static final Ui.Box HOME = new Ui.Box(520, 837, 106, 106);
    private static final Ui.Box PREVIOUS = new Ui.Box(105, 224, 82, 76);
    private static final Ui.Box NEXT = new Ui.Box(187, 224, 348, 76);
    private static final Ui.Box RANK_BACK = new Ui.Box(270, 805, 100, 100);
    private static final Ui.Box[] SETTINGS = {HOME, TAB_SETTINGS, TAB_ABOUT, SOUND_ROW, VIBRATION_ROW};
    private static final Ui.Box[] ABOUT = {HOME, TAB_SETTINGS, TAB_ABOUT};
    private static final Ui.Box[] RANK = {PREVIOUS, NEXT, RANK_BACK};
    private static final GameMode[] MODES = GameMode.values();
    private static final int CREAM = 0xf9f4e5;
    private static final int GOLD = 0xf3d574;
    private static final int TEXT = 0x652712;
    private static final int SUBTLE = 0x9fb4a6;

    private final Page page;
    private boolean about;
    private int rankMode;
    private CompletableFuture<Boolean> saving;
    private String message = "";

    private Region optionBg, settingsNormal, settingsPush, aboutNormal, aboutPush;
    private Region soundHeader, iconSound, iconVibration, toggleOn, toggleOff;
    private Region divider, birzzle, home, homePressed, scoreBg, cup;

    ProfileScene(Page page) {
        this.page = page;
    }

    @Override
    void bindAssets(Assets assets) {
        super.bindAssets(assets);
        assets.ui();
        if (page == Page.RANK) {
            String atlas = "Images/hiscore/highscore_RETINA.plist";
            scoreBg = assets.texture("Images/hiscore/highscore_bg_RETINA.png");
            home = assets.get(atlas, "score_home_normal@2x.png");
            homePressed = assets.get(atlas, "score_home_push@2x.png");
            cup = assets.get("Images/main_menu/mainmenu_a_RETINA.plist", "main_rank@2x.png");
            return;
        }
        optionBg = assets.texture("Images/options/option_bg_RETINA.png");
        settingsNormal = assets.get(PLIST_OPTION, "option_setting_normal@2x.png");
        settingsPush = assets.get(PLIST_OPTION, "option_setting_push@2x.png");
        aboutNormal = assets.get(PLIST_OPTION, "option_about_normal@2x.png");
        aboutPush = assets.get(PLIST_OPTION, "option_about_push@2x.png");
        soundHeader = assets.get(PLIST_OPTION, "option_soundandvibration@2x.png");
        iconSound = assets.get(PLIST_OPTION, "option_icon_sound@2x.png");
        iconVibration = assets.get(PLIST_OPTION, "option_icon_vibration@2x.png");
        toggleOn = assets.get(PLIST_OPTION, "option_button_on@2x.png");
        toggleOff = assets.get(PLIST_OPTION, "option_button_off@2x.png");
        divider = assets.get(PLIST_OPTION, "option_line@2x.png");
        birzzle = assets.get(PLIST_OPTION, "option_birzzle@2x.png");
        home = assets.get(PLIST_OPTION, "scores_home@2x.png");
    }

    @Override
    boolean needsFrames() { return saving != null; }

    @Override
    public void update(float dt, double activeSeconds) {
        if (saving == null || !saving.isDone()) return;
        boolean saved = saving.getNow(false);
        message = saved ? "" : "Save failed. Try again.";
        saving = null;
        if (saved && page == Page.OPTIONS) Audio.settingsChanged();
    }

    @Override
    public void draw(Gfx g) {
        Profile profile = store.current();
        Ui ui = assets.ui();
        if (page == Page.RANK) {
            drawRank(g, ui, profile);
            return;
        }
        if (optionBg != null) g.draw(optionBg, 0, 0, 640, 960, 1f);
        g.draw(about ? aboutPush : aboutNormal, TAB_ABOUT.x(), TAB_ABOUT.y(), TAB_ABOUT.w(), TAB_ABOUT.h(), 1f);
        g.draw(about ? settingsNormal : settingsPush, TAB_SETTINGS.x(), TAB_SETTINGS.y(),
                TAB_SETTINGS.w(), TAB_SETTINGS.h(), 1f);
        g.draw(birzzle, 152, 190, 336, 128, 1);
        if (about) drawAbout(g, ui);
        else drawSettings(g, ui, profile);
        g.drawCentered(home, 573, 890, pressed(HOME) ? 0.91f : 1, 1);
        if (!message.isEmpty()) ui.centered(g, message, 320, 770, 20, GOLD);
    }

    private void drawSettings(Gfx g, Ui ui, Profile profile) {
        if (soundHeader != null) {
            g.draw(soundHeader, 124, 390, 392, 42, 1f);
        } else {
            ui.centered(g, "SOUND AND VIBRATION", 320, 396, 26, CREAM);
        }
        drawToggleRow(g, ui, SOUND_ROW, iconSound, "SOUND", profile.sound());
        drawToggleRow(g, ui, VIBRATION_ROW, iconVibration, "VIBRATION", profile.vibration());
        if (divider != null) g.draw(divider, 72, 669, 496, 28, 0.9f);
        ui.caption(g, "SETTINGS ARE SAVED AUTOMATICALLY", 320, 715, 19, SUBTLE);
    }

    private void drawToggleRow(Gfx g, Ui ui, Ui.Box box, Region icon, String label, boolean on) {
        if (pressed(box)) ui.block(g, box.x(), box.y(), box.w(), box.h(), 0xffffff, 0.08f);
        if (icon != null) g.draw(icon, box.x() + 18, box.y() + 32, 32, 32, 1f);
        ui.caption(g, label, box.x() + (box == SOUND_ROW ? 118 : 141), box.y() + 31, 27, CREAM);
        Region toggle = on ? toggleOn : toggleOff;
        if (toggle != null) g.draw(toggle, box.x() + 342, box.y() + 14, 116, 68, 1f);
        ui.caption(g, on ? "ON" : "OFF", box.x() + 314, box.y() + 34, 21, CREAM);
    }

    private void drawAbout(Gfx g, Ui ui) {
        int left = 192, right = 450;
        credit(g, ui, "EXECUTIVE PRODUCER", 320, 338, true);
        credit(g, ui, "SEUNG HOON LEE", 320, 367, false);
        credit(g, ui, "LEAD PROGRAMMER", left, 432, true);
        credit(g, ui, "HYOUNG-KEUN YOUN", left, 460, false);
        credit(g, ui, "PROGRAMMER", left, 512, true);
        credit(g, ui, "SAE-BAE LEE", left, 540, false);
        credit(g, ui, "DONG-YOUN HAN", left, 566, false);
        credit(g, ui, "HWA-IN MOON", left, 592, false);
        credit(g, ui, "SERVER PROGRAMMER", left, 644, true);
        credit(g, ui, "HAN-YOUNG PARK", left, 672, false);
        credit(g, ui, "LEAD DESIGNER", right, 432, true);
        credit(g, ui, "SUK-HYUN YOU", right, 460, false);
        credit(g, ui, "DESIGNER", right, 512, true);
        credit(g, ui, "JIN WOO KANG", right, 540, false);
        credit(g, ui, "BIRZZLE 2.21 REMAKE", right, 644, true);
        credit(g, ui, "PURE JAVA + GLES2", right, 672, false);
    }

    private void credit(Gfx g, Ui ui, String text, float x, float y, boolean heading) {
        ui.caption(g, text, x, y, heading ? 19 : 21, heading ? CREAM : GOLD);
    }

    private void drawRank(Gfx g, Ui ui, Profile profile) {
        g.draw(scoreBg, 0, 0, 640, 960, 1);
        ui.block(g, 100, 153, 440, 625, 0x541905, 1);
        ui.caption(g, "LOCAL SCORES", 320, 164, 38, GOLD);
        ui.rounded(g, 110, 227, 420, 68, 22, 0x97390e);
        ui.centered(g, "<", 147, 239, 38, pressed(PREVIOUS) ? GOLD : CREAM);
        ui.centered(g, ">", 493, 239, 38, pressed(NEXT) ? GOLD : CREAM);
        GameMode mode = MODES[rankMode];
        ui.caption(g, mode.title, 320, 240, 32, CREAM);
        ui.block(g, 109, 310, 422, 458, 0xffefc3, 1);
        List<Integer> scores = profile.scores(mode);
        if (scores.isEmpty()) {
            g.drawCentered(cup, 320, 466, 1.05f, 1);
            ui.caption(g, "Finish a game to set", 320, 583, 25, TEXT);
            ui.caption(g, "your first score!", 320, 617, 25, TEXT);
        }
        for (int i = 0; i < scores.size(); i++) {
            int y = 313 + i * 45;
            if (i == 0 || i % 2 == 1) ui.block(g, 109, y, 422, 45, i == 0 ? GOLD : 0xffdfa3, 1);
            ui.centered(g, Integer.toString(i + 1), 157, y + 8, 25, TEXT);
            String points = Integer.toString(scores.get(i));
            ui.label(g, points, 497 - points.length() * 16.8f, y + 7, 28, TEXT);
        }
        g.draw(pressed(RANK_BACK) ? homePressed : home, RANK_BACK.x(), RANK_BACK.y(), 100, 100, 1);
    }

    @Override
    Scene onBack() {
        if (saving != null) return this;
        return new MenuScene();
    }

    @Override
    public Scene onTouch(int action, float x, float y) {
        if (page == Page.RANK) return rankTouch(action, x, y);
        if (saving != null) return null;
        int button = tap(action, x, y, about ? ABOUT : SETTINGS);
        if (button < 0) return null;
        Audio.sfx("buttonclick.ogg");
        switch (button) {
            case 0 -> { return new MenuScene(); }
            case 1 -> about = false;
            case 2 -> about = true;
            case 3 -> saving = store.toggleSound();
            case 4 -> {
                Audio.haptic(24);
                saving = store.toggleVibration();
            }
            default -> { }
        }
        return null;
    }

    private Scene rankTouch(int action, float x, float y) {
        int button = tap(action, x, y, RANK);
        if (button < 0) return null;
        Audio.sfx("buttonclick.ogg");
        if (button == 2) return new MenuScene();
        rankMode = Math.floorMod(rankMode + (button == 0 ? -1 : 1), MODES.length);
        return null;
    }
}
