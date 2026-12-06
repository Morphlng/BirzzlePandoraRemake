package com.birzzle.remake;

import android.util.Log;

/**
 * 主菜单：按原版 1080x1920 截图反推的 640x960 虚拟坐标布局。
 * 背景由分层图集拼合：天空 + 草地栅栏 + 左右树叶 + 底部树丛。
 */
public class MenuScene extends Scene {
    private static final String PLIST_MENU = "Images/main_menu/mainmenu_a_RETINA.plist";
    private static final String PLIST_BUTTONS = "Images/main_menu/mainmenu_b_RETINA.plist";
    private static final String PLIST_BG_A = "Images/main_menu/main_bg_a_RETINA.plist";
    private static final String PLIST_BG_B = "Images/main_menu/main_bg_b_RETINA.plist";

    private Region sky, grass, treesA, treesB, sign, title, option, rank;
    private Region btnClassic, btnPandora, btnIce, btnGreen;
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
    public void enter(Assets assets) {
        this.assets = assets;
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
        Audio.bgm("Sounds/BGM/Main_bgm.mp3");
        Log.i("BirzzleRemake", "MenuScene ready");
    }

    @Override
    public void update(float dt) {
        mTime += dt;
    }

    @Override
    public void draw(Gfx g) {
        // 1. 天空（640x760）
        if (sky != null) g.draw(sky, 0, 0, 640, 760, 1f);
        // 2. 底部草地+栅栏（640x328，贴底）
        if (grass != null) g.draw(grass, 0, 632, 640, 328, 1f);
        // 3. 左侧树叶
        if (treesA != null) g.draw(treesA, 0, 0, 276, 568, 1f);
        // 4. 右侧树叶（水平镜像）
        if (treesA != null) g.draw(treesA, 364, 0, 276, 568, 1f, true, false);
        // 5. 顶部树冠（右上）
        if (treesB != null) g.draw(treesB, 280, 0, 360, 306, 1f);
        // 6. 底部树丛（垂直镜像，右下）
        if (treesB != null) g.draw(treesB, 280, 654, 360, 306, 1f, false, true);

        if (title != null) {
            g.draw(title, 60, 70 + (float) Math.sin(mTime * 1.1) * 4, 536, 181, 1f);
        }
        if (sign != null) g.draw(sign, 219, 290, 380, 551, 1f);
        if (btnClassic != null) g.draw(btnClassic, 302, 400, 225, 95, 1f);
        if (btnPandora != null) g.draw(btnPandora, 302, 515, 225, 95, 1f);
        if (btnIce != null) g.draw(btnIce, 302, 628, 225, 95, 1f);
        if (btnGreen != null) g.draw(btnGreen, 300, 732, 227, 95, 1f);
        if (option != null) g.draw(option, 33, 818, 106, 106, 1f);
        if (rank != null) g.draw(rank, 160, 845, 119, 119, 1f);
        for (int i = 0; i < birds.length; i++) {
            if (birds[i] == null) continue;
            float bob = (float) Math.sin(mTime * 2.0 + i * 0.9) * 6f;
            g.drawCentered(birds[i], BIRD_POS[i][0], BIRD_POS[i][1] + bob, BIRD_POS[i][2], 1f);
        }
    }

    @Override
    public Scene onTouch(int action, float x, float y) {
        if (action != 1) return null;
        Audio.sfx("buttonclick.ogg");
        if (x >= 302 && x <= 527 && y >= 400 && y <= 495) {
            return new PandoraScene(true);
        }
        if (x >= 302 && x <= 527 && y >= 515 && y <= 610) {
            return new PandoraScene();
        }
        return null;
    }
}
