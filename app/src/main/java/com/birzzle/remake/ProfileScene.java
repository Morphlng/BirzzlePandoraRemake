package com.birzzle.remake;

import java.util.List;
import java.util.concurrent.CompletableFuture;

final class ProfileScene extends Scene {
    enum Page { OPTIONS, RANK }

    private static final String PLIST_OPTION = "Images/options/option_RETINA.plist";
    private static final Ui.Box TAB_SETTINGS = new Ui.Box(60, 120, 260, 72);
    private static final Ui.Box TAB_ABOUT = new Ui.Box(320, 120, 260, 72);
    private static final Ui.Box SOUND_ROW = new Ui.Box(76, 380, 488, 96);
    private static final Ui.Box VIBRATION_ROW = new Ui.Box(76, 488, 488, 96);
    private static final Ui.Box HOME = new Ui.Box(523, 858, 74, 74);
    private static final Ui.Box RANK_MODE = new Ui.Box(128, 259, 384, 54);
    private static final Ui.Box RANK_BACK = new Ui.Box(180, 731, 280, 62);
    private static final GameMode[] MODES = GameMode.values();
    private static final int FOREST = 0x264138;
    private static final int CREAM = 0xf9f4e5;
    private static final int GOLD = 0xf3d574;
    private static final int TEXT = 0x203c30;
    private static final int SUBTLE = 0x9fb4a6;

    private final Page page;
    private boolean about;
    private int rankMode;
    private CompletableFuture<Boolean> saving;
    private String message = "";

    private Region optionBg, settingsNormal, settingsPush, aboutNormal, aboutPush;
    private Region soundHeader, iconSound, iconVibration, toggleOn, toggleOff;
    private Region divider, birzzle, home, line;

    ProfileScene(Page page) {
        this.page = page;
    }

    @Override
    void bindAssets(Assets assets) {
        super.bindAssets(assets);
        assets.ui();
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
        if (about) drawAbout(g, ui);
        else drawSettings(g, ui, profile);
        if (home != null) g.draw(home, HOME.x(), HOME.y(), HOME.w(), HOME.h(), 1f);
        if (!message.isEmpty()) ui.centered(g, message, 320, 770, 20, GOLD);
    }

    private void drawSettings(Gfx g, Ui ui, Profile profile) {
        if (soundHeader != null) {
            g.draw(soundHeader, 124, 280, 392, 42, 1f);
        } else {
            ui.centered(g, "SOUND AND VIBRATION", 320, 286, 26, CREAM);
        }
        drawToggleRow(g, ui, SOUND_ROW, iconSound, "SOUND", profile.sound());
        drawToggleRow(g, ui, VIBRATION_ROW, iconVibration, "VIBRATION", profile.vibration());
        if (divider != null) g.draw(divider, 72, 620, 496, 28, 0.9f);
        ui.centered(g, "SETTINGS ARE SAVED AUTOMATICALLY", 320, 676, 18, SUBTLE);
    }

    private void drawToggleRow(Gfx g, Ui ui, Ui.Box box, Region icon, String label, boolean on) {
        if (icon != null) g.draw(icon, box.x() + 18, box.y() + 32, 32, 32, 1f);
        ui.label(g, label, box.x() + 66, box.y() + 33, 27, CREAM);
        Region toggle = on ? toggleOn : toggleOff;
        if (toggle != null) g.draw(toggle, box.x() + 342, box.y() + 14, 116, 68, 1f);
        ui.label(g, on ? "ON" : "OFF", box.x() + 300, box.y() + 37, 21, CREAM);
    }

    private void drawAbout(Gfx g, Ui ui) {
        if (birzzle != null) g.draw(birzzle, 152, 236, 336, 128, 1f);
        int left = 84, right = 360;
        credit(g, ui, "EXECUTIVE PRODUCER", left, 400, true);
        credit(g, ui, "SEUNG HOON LEE", left, 428, false);
        credit(g, ui, "LEAD PROGRAMMER", left, 480, true);
        credit(g, ui, "HYOUNG-KEUN YOUN", left, 508, false);
        credit(g, ui, "PROGRAMMER", left, 560, true);
        credit(g, ui, "SAE-BAE LEE", left, 588, false);
        credit(g, ui, "DONG-YOUN HAN", left, 614, false);
        credit(g, ui, "HWA-IN MOON", left, 640, false);
        credit(g, ui, "SERVER PROGRAMMER", left, 692, true);
        credit(g, ui, "HAN-YOUNG PARK", left, 720, false);
        credit(g, ui, "LEAD DESIGNER", right, 480, true);
        credit(g, ui, "SUK-HYUN YOU", right, 508, false);
        credit(g, ui, "DESIGNER", right, 560, true);
        credit(g, ui, "JIN WOO KANG", right, 588, false);
        credit(g, ui, "BIRZZLE 2.21 REMAKE", right, 692, true);
        credit(g, ui, "PURE JAVA + GLES2", right, 720, false);
    }

    private void credit(Gfx g, Ui ui, String text, float x, float y, boolean heading) {
        ui.label(g, text, x, y, heading ? 18 : 22, heading ? GOLD : CREAM);
    }

    private void drawRank(Gfx g, Ui ui, Profile profile) {
        int accent = Ui.accent(profile.theme());
        ui.block(g, 0, 0, 640, 960, 0x182f29, 1);
        ui.rounded(g, 22, 88, 596, 784, 48, 0x213b32);
        ui.rounded(g, 51, 141, 548, 699, 28, 0x13251f);
        ui.rounded(g, 46, 128, 548, 699, 28, CREAM);
        ui.rounded(g, 70, 152, 500, 94, 17, FOREST);
        ui.label(g, "Local scores", 101, 174, 43, CREAM);
        GameMode mode = MODES[rankMode];
        ui.rounded(g, RANK_MODE.x(), RANK_MODE.y(), RANK_MODE.w(), RANK_MODE.h(), 16, 0xede7d5);
        ui.label(g, mode.title, RANK_MODE.x() + 18, RANK_MODE.y() + 12, 27, TEXT);
        ui.label(g, ">", RANK_MODE.x() + RANK_MODE.w() - 34, RANK_MODE.y() + 12, 27, TEXT);
        List<Integer> scores = profile.scores(mode);
        if (scores.isEmpty()) ui.centered(g, "No finished runs", 320, 358, 26, 0x526452);
        for (int i = 0; i < scores.size(); i++) {
            ui.label(g, (i + 1) + ". " + scores.get(i), 151, 330 + 35 * i, 24, TEXT);
        }
        ui.rounded(g, RANK_BACK.x(), RANK_BACK.y(), RANK_BACK.w(), RANK_BACK.h(), 16, FOREST);
        ui.centered(g, "<  Menu", 320, 747, 26, CREAM);
        if (!message.isEmpty()) ui.centered(g, message, 320, 652, 23, 0x526452);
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
        int button = tap(action, x, y, SOUND_ROW, VIBRATION_ROW, HOME, TAB_SETTINGS, TAB_ABOUT);
        if (button < 0) return null;
        Audio.sfx("buttonclick.ogg");
        switch (button) {
            case 0 -> saving = store.toggleSound();
            case 1 -> {
                Audio.haptic(24);
                saving = store.toggleVibration();
            }
            case 2 -> {
                return new MenuScene();
            }
            case 3 -> about = false;
            case 4 -> about = true;
            default -> { }
        }
        return null;
    }

    private Scene rankTouch(int action, float x, float y) {
        int button = tap(action, x, y, RANK_MODE, RANK_BACK);
        if (button < 0) return null;
        Audio.sfx("buttonclick.ogg");
        if (button == 1) return new MenuScene();
        rankMode = (rankMode + 1) % MODES.length;
        return null;
    }
}
