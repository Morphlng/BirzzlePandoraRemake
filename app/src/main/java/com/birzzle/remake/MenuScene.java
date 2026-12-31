package com.birzzle.remake;

public class MenuScene extends Scene {
    private static final String PLIST_MENU = "Images/main_menu/mainmenu_a_RETINA.plist";
    private static final String PLIST_BUTTONS = "Images/main_menu/mainmenu_b_RETINA.plist";
    private static final String PLIST_BG_A = "Images/main_menu/main_bg_a_RETINA.plist";
    private static final String PLIST_BG_B = "Images/main_menu/main_bg_b_RETINA.plist";

    private Region sky, grass, foreground, treesA, treesB, sign, title, rays;
    private static final float TILT = -0.08726646f;
    private static final float COS = (float) Math.cos(TILT), SIN = (float) Math.sin(TILT);
    private static final float BOARD_X = 425, BOARD_Y = 597;
    // The first four hit targets are in the sign's local coordinate system.
    private static final Ui.Box[] TARGETS = {
            new Ui.Box(-132, -206, 264, 112), new Ui.Box(-132, -93, 264, 112),
            new Ui.Box(-132, 20, 264, 112), new Ui.Box(-132, 133, 264, 135),
            new Ui.Box(12, 791, 131, 144), new Ui.Box(144, 788, 131, 151)
    };
    private static final Ui.Box[] MODES = {TARGETS[0], TARGETS[1], TARGETS[2], TARGETS[3]};
    private static final Ui.Box[] FOOTER = {TARGETS[4], TARGETS[5]};
    private final Region[] up = new Region[TARGETS.length], down = new Region[TARGETS.length];
    private final Region[] birds = new Region[8];
    private static final float[][] BIRD_POS = {
            {180, 342}, {136, 490}, {192, 593}, {84, 630},
            {207, 680}, {134, 763}, {242, 751}, {566, 906}
    };
    private static final String[] BIRD_FRAMES = {
            "main_cha_white@2x.png", "main_cha_blue@2x.png", "main_cha_pink@2x.png",
            "main_cha_orange@2x.png", "main_cha_green@2x.png", "main_cha_red@2x.png",
            "main_cha_purple@2x.png", "main_cha_yellow@2x.png"
    };
    private float mTime;

    @Override
    void enter(Assets assets, GameStore store) {
        super.enter(assets, store);
        Audio.setPaused(false);
        Audio.bgm("Sounds/BGM/Main_bgm.mp3");
    }

    @Override
    void bindAssets(Assets assets) {
        super.bindAssets(assets);
        sky = assets.get(PLIST_BG_A, "main_bg_c@2x.png");
        treesA = assets.get(PLIST_BG_A, "main_trees_a@2x.png");
        treesB = assets.get(PLIST_BG_A, "main_trees_b@2x.png");
        grass = assets.get(PLIST_BG_B, "main_bg_b@2x.png");
        sign = assets.get(PLIST_MENU, "main_menu_bg@2x.png");
        title = assets.get(PLIST_MENU, "main_title@2x.png");
        foreground = assets.get(PLIST_BG_B, "main_bg_a@2x.png");
        rays = assets.get(PLIST_MENU, "main_bg_light@2x.png");
        bindButton(0, PLIST_BUTTONS, "main_menu_classic");
        bindButton(1, PLIST_BUTTONS, "main_menu_pandora");
        bindButton(2, PLIST_BUTTONS, "main_menu_icebreak");
        up[3] = down[3] = assets.texture("Images/main_menu/main_menu_greenplanet_RETINA.png");
        bindButton(4, PLIST_MENU, "main_option");
        bindButton(5, PLIST_MENU, "main_rank");
        for (int i = 0; i < birds.length; i++) {
            birds[i] = assets.get(PLIST_MENU, BIRD_FRAMES[i]);
        }
    }

    private void bindButton(int index, String plist, String name) {
        up[index] = assets.get(plist, name + "@2x.png");
        down[index] = assets.get(plist, name + "_push@2x.png");
    }

    @Override
    public void update(float dt, double activeSeconds) {
        mTime += dt;
    }

    @Override
    public void draw(Gfx g) {
        g.draw(sky, 0, 0, 640, 760, 1);
        g.setAdditive(true);
        for (int i = 0; i < 10; i++) {
            g.rotated(rays, 320, 468, 54, 1040, i * 0.31415927f + mTime * 0.045f, 0.94f, 1, 1, 1);
        }
        g.setAdditive(false);
        g.draw(treesA, 0, 0, 276, 568, 1);
        g.draw(treesB, 280, 0, 360, 306, 1);
        g.drawCentered(title, 320, 156 + (float) Math.sin(mTime * 1.1) * 3, 1, 1);
        for (int i = 0; i < 7; i++) {
            if (i == 5) g.draw(grass, 0, 558, 640, 328, 1);
            float bob = (float) Math.sin(mTime * 2 + i * 0.9) * (i < 4 ? 4 : 2);
            g.drawCentered(birds[i], BIRD_POS[i][0], BIRD_POS[i][1] + bob, 1, 1);
        }
        g.rotated(sign, BOARD_X - 12, BOARD_Y - 14, 416, 560, TILT, 1, 1, 1, 1);
        for (int i = 0; i < 4; i++) {
            Ui.Box box = TARGETS[i];
            boolean held = pressed(box);
            Region r = held ? down[i] : up[i];
            if (r == null) continue;
            float y = box.y() + box.h() / 2;
            float scale = i == 3 ? (held ? 1.04f : 1.11f) : 1;
            g.rotated(r, BOARD_X - SIN * y, BOARD_Y + COS * y, r.w * scale, r.h * scale,
                    TILT, 1, 1, 1, 1);
        }
        g.draw(foreground, 0, 796, 640, 164, 1);
        for (int i = 4; i < TARGETS.length; i++) {
            Ui.Box box = TARGETS[i];
            Region r = pressed(box) ? down[i] : up[i];
            if (r != null) g.draw(r, box.x() + (box.w() - r.w) / 2, box.y() + (box.h() - r.h) / 2,
                    r.w, r.h, 1);
        }
        g.drawCentered(birds[7], BIRD_POS[7][0], BIRD_POS[7][1], 1, 1);
    }

    @Override
    public Scene onTouch(int action, float x, float y) {
        // Keep the footer in screen space even when a finger crosses onto the sign.
        float dx = x - BOARD_X, dy = y - BOARD_Y;
        int button;
        if (x < 275 && y >= 788) {
            button = tap(action, x, y, FOOTER);
            if (button >= 0) button += 4;
        } else {
            button = tap(action, COS * dx + SIN * dy, COS * dy - SIN * dx, MODES);
        }
        if (button < 0) return null;
        Audio.sfx("buttonclick.ogg");
        return switch (button) {
            case 0 -> new PandoraScene(GameMode.CLASSIC);
            case 1 -> new PandoraScene(GameMode.PANDORA);
            case 2 -> new PandoraScene(GameMode.FROST);
            case 3 -> new PandoraScene(GameMode.CANOPY);
            case 4 -> new ProfileScene(ProfileScene.Page.OPTIONS);
            case 5 -> new ProfileScene(ProfileScene.Page.RANK);
            default -> null;
        };
    }
}
