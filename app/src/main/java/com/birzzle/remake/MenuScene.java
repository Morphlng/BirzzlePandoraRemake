package com.birzzle.remake;

public class MenuScene extends Scene {
    private static final String PLIST_MENU = "Images/main_menu/mainmenu_a_RETINA.plist";
    private static final String PLIST_BUTTONS = "Images/main_menu/mainmenu_b_RETINA.plist";
    private static final String PLIST_BG_A = "Images/main_menu/main_bg_a_RETINA.plist";
    private static final String PLIST_BG_B = "Images/main_menu/main_bg_b_RETINA.plist";

    private Region sky, grass, treesA, treesB, sign, title, option, rank;
    private Region btnClassic, btnPandora, btnIce, btnGreen;
    private static final Ui.Box CLASSIC = new Ui.Box(302, 400, 225, 95);
    private static final Ui.Box PANDORA = new Ui.Box(302, 515, 225, 95);
    private static final Ui.Box FROST = new Ui.Box(302, 628, 225, 95);
    private static final Ui.Box CANOPY = new Ui.Box(300, 732, 227, 95);
    private static final Ui.Box OPTIONS = new Ui.Box(33, 818, 106, 106);
    private static final Ui.Box RANK = new Ui.Box(160, 845, 119, 115);
    private final Region[] birds = new Region[8];
    private static final float[][] BIRD_POS = {
            {178, 320, 1.00f},
            {113, 462, 1.00f},
            {190, 575, 1.00f},
            {77, 628, 1.00f},
            {196, 649, 1.00f},
            {127, 729, 1.00f},
            {225, 729, 1.00f},
            {566, 901, 1.00f},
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
        option = assets.get(PLIST_MENU, "main_option@2x.png");
        rank = assets.get(PLIST_MENU, "main_rank@2x.png");
        btnClassic = assets.get(PLIST_BUTTONS, "main_menu_classic@2x.png");
        btnPandora = assets.get(PLIST_BUTTONS, "main_menu_pandora@2x.png");
        btnIce = assets.get(PLIST_BUTTONS, "main_menu_icebreak@2x.png");
        btnGreen = assets.texture("Images/main_menu/main_menu_greenplanet_RETINA.png");
        for (int i = 0; i < birds.length; i++) {
            birds[i] = assets.get(PLIST_MENU, BIRD_FRAMES[i]);
        }
    }

    @Override
    public void update(float dt, double activeSeconds) {
        mTime += dt;
    }

    @Override
    public void draw(Gfx g) {
        if (sky != null) g.draw(sky, 0, 0, 640, 760, 1f);
        if (grass != null) g.draw(grass, 0, 632, 640, 328, 1f);
        if (treesA != null) g.draw(treesA, 0, 0, 276, 568, 1f);
        if (treesA != null) g.draw(treesA, 364, 0, 276, 568, 1f, true, false);
        if (treesB != null) g.draw(treesB, 280, 0, 360, 306, 1f);
        if (treesB != null) g.draw(treesB, 280, 654, 360, 306, 1f, false, true);

        if (title != null) {
            g.draw(title, 60, 70 + (float) Math.sin(mTime * 1.1) * 4, 536, 181, 1f);
        }
        if (sign != null) g.draw(sign, 219, 290, 380, 551, 1f);
        drawButton(g, btnClassic, CLASSIC);
        drawButton(g, btnPandora, PANDORA);
        drawButton(g, btnIce, FROST);
        drawButton(g, btnGreen, CANOPY);
        drawButton(g, option, OPTIONS);
        g.draw(rank, RANK.x(), RANK.y(), RANK.w(), RANK.w(), 1f);
        for (int i = 0; i < birds.length; i++) {
            if (birds[i] == null) continue;
            float bob = (float) Math.sin(mTime * 2.0 + i * 0.9) * 6f;
            g.drawCentered(birds[i], BIRD_POS[i][0], BIRD_POS[i][1] + bob, BIRD_POS[i][2], 1f);
        }
    }

    private void drawButton(Gfx g, Region sprite, Ui.Box box) {
        g.draw(sprite, box.x(), box.y(), box.w(), box.h(), 1f);
    }

    @Override
    public Scene onTouch(int action, float x, float y) {
        int button = tap(action, x, y, CLASSIC, PANDORA, FROST, CANOPY, OPTIONS, RANK);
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
