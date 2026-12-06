package com.birzzle.remake;

import android.util.Log;

import java.util.ArrayList;
import java.util.Random;

/**
 * Pandora / Classic 模式：按原版 1080x1920 截图还原的 640x960 布局。
 * Pandora：顶部秋叶栏 + 计时表 + 底部 LEVEL 栏，2 分钟收集字母宝箱。
 * Classic：天空草地 + 木栅栏棋盘 + 树形进度条，无计时，鸟群堆到顶部结束。
 *
 * 动态模型：每只鸟是独立对象（唯一 id），逻辑格坐标与视觉位置分离；
 * 视觉位置用弹簧插值追向逻辑格 —— 下落、升行、交换、回弹共用同一套补间，
 * 目标随时可改而不会瞬移。
 * 消除流程：标记 -> 0.15s 放大+白闪 -> 压实 -> 0.20s 下落 -> 连锁判定。
 */
public class PandoraScene extends Scene {
    private static final String PLIST_CHAR = "Images/character/Character_RETINA.plist";
    private static final String PLIST_FRONT = "Images/stage_pandora/pandora_front_RETINA.plist";
    private static final String PLIST_STAGE = "Images/stage_pandora/pandora_stage_RETINA.plist";
    private static final String PLIST_NUMBERS = "Images/stage_pandora/pandora_numbers_RETINA.plist";
    private static final String PLIST_COMBO = "Images/stage_pandora/pandora_combo_RETINA.plist";
    private static final String PLIST_LETTER = "Images/item_pandora/pandora_box_letter_RETINA.plist";
    private static final String PLIST_SCORE = "Images/stage_classic/numbers_RETINA.plist";
    private static final String PLIST_STAGE_CLASSIC = "Images/stage_classic/stage_RETINA.plist";
    private static final String PLIST_GAMEOVER = "Images/GameOver/gameover_RETINA.plist";
    private static final String PLIST_CLOUD = "Images/item_effect/cloud_RETINA.plist";
    private static final String PLIST_STAR = "Images/item_effect/effectbomb_RETINA.plist";
    private static final String PLIST_FIREBIRD = "Images/item_effect/effectfirebird_RETINA.plist";

    private static final int COLS = 6;
    private static final int ROWS = 7;
    private static final int COLORS = 8;
    private static final float CELL = 90f;
    private static final float GRID_LEFT = 50f;

    /** 鸟的基础绘制倍率：100px 原图铺进 90px 格，相邻轻微重叠，复现原版密排。 */
    private static final float BIRD_BASE = 1.08f;

    /** 弹簧参数：ω≈27、ζ≈0.49，落位有轻微回弹；速度上限避免长距离下落像瞬移。 */
    private static final float SPRING_K = 720f;
    private static final float SPRING_D = 26f;
    private static final float MAX_FALL_SPEED = 880f;

    /** 消除各阶段时长（秒）。 */
    private static final float CLEAR_DUR = 0.15f;
    private static final float FALL_DUR = 0.20f;
    private static final float SWAP_DUR = 0.14f;
    private static final float SWAP_BACK_DUR = 0.16f;

    private static final int PH_IDLE = 0;
    private static final int PH_CLEAR = 1;
    private static final int PH_FALL = 2;

    private final boolean classic;
    private final int rows;
    private final float gridBottom;
    private float boardX, boardY, boardW, boardH;

    private static final int LETTER_BASE = 100;
    private static final int POWER_BASE = 200;

    private static final int PLAY = 0;
    private static final int PAUSED = 1;
    private static final int OVER = 2;

    private Region bg, menubar, board, bottom, gauge, gaugeWhite, badge, pauseBg, gameoverBg;
    private Region levelLabel, gaugeBar, gaugeHead, gaugeAlert, grass, glowCloud, star, alertGrad;
    private Region[] menuLevelFont = new Region[10];
    private Region[] menuScoreFont = new Region[10];
    private Region[] birds = new Region[COLORS];
    private Region[] letterTiles = new Region[6];
    private Region[] scoreFont = new Region[10];
    private Region[] timerFont = new Region[10];
    private Region[] levelFont = new Region[10];
    private Region[] comboFont = new Region[10];
    private Region[] comboText = new Region[8];
    private Region[] clouds = new Region[4];
    private Region[] stars = new Region[3];
    private Region[] firebirds = new Region[12];

    // ---------------------------------------------------------------- 棋盘
    private final Bird[][] grid = new Bird[COLS][ROWS];
    private int nextBirdId = 1;
    private final Random rnd = new Random();

    /** 一只鸟/宝箱：逻辑格 + 独立的视觉位置。 */
    private static class Bird {
        int id;
        int val;        // 0..7 普通鸟；100+ 字母宝箱；200+ Power Bird
        int gx, gy;     // 逻辑格
        float x, y;     // 视觉中心
        float vx, vy;   // 弹簧速度
        float seed;     // 抖动相位
        boolean dying;
        float dieT;     // 0..1
        float pop;      // 生成/变身时的弹一下（1 -> 0）
        float flash;    // 重排等瞬时白闪（1 -> 0）

        Bird(int id, int val, int gx, int gy, float x, float y) {
            this.id = id;
            this.val = val;
            this.gx = gx;
            this.gy = gy;
            this.x = x;
            this.y = y;
            this.seed = 0f;
        }
    }

    // ---------------------------------------------------------------- 阶段机
    private int phase = PH_IDLE;
    private float phaseT;
    private int chain;
    private final ArrayList<int[]> pendingPowers = new ArrayList<>();

    // ---------------------------------------------------------------- 交换
    private int swapPhase;   // 0 空闲 / 1 换过去 / 2 弹回来
    private float swapT;
    private boolean swMatch;
    private int swX1, swY1, swX2, swY2;

    // ---------------------------------------------------------------- 计时与分数
    private float riseTimer;
    private boolean dangerPending;
    private float dangerTimer;
    private boolean topAlertPlayed;
    private int score;
    private int level = 1;
    private int popBirds;
    private int maxCombo;
    private int lettersGot;
    private float timeLeft = 120f;
    private float elapsed;
    private boolean hurry;
    private float comboShow;
    private int comboVal;
    private float startBanner = 1.6f;
    private int state = PLAY;
    private float overT;

    // ---------------------------------------------------------------- 输入
    private int selX = -1, selY = -1;
    private float dragX, dragY;
    private boolean dragging;
    private float mTime;
    private float idleTime;
    private int[] hintMove;
    private float hintTimer;
    private int hoverX = -1, hoverY = -1;

    // ---------------------------------------------------------------- 死局处理
    private float fixTimer;
    private int fixTries;
    private float shuffleT = -1f;
    private boolean shuffleChanged;
    private float shuffleFlash;

    // ---------------------------------------------------------------- 特效
    private float shakeT;
    private final ArrayList<Popup> mPopups = new ArrayList<>();
    private final ArrayList<Particle> mParticles = new ArrayList<>();
    private final ArrayList<SpecialFx> mSpecials = new ArrayList<>();

    private static class Particle {
        Region img;
        float x, y, vx, vy, life, max, s0, s1;
        float cr, cg, cb;
        boolean additive;

        Particle(Region img, float x, float y, float vx, float vy, float life,
                 float s0, float s1, float cr, float cg, float cb, boolean additive) {
            this.img = img;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.max = life;
            this.s0 = s0;
            this.s1 = s1;
            this.cr = cr;
            this.cg = cg;
            this.cb = cb;
            this.additive = additive;
        }
    }

    private static class SpecialFx {
        Region[] frames;
        float x, y, t, dur;
        float scale;
        boolean additive;

        SpecialFx(Region[] frames, float x, float y, float dur, float scale, boolean additive) {
            this.frames = frames;
            this.x = x;
            this.y = y;
            this.t = 0;
            this.dur = dur;
            this.scale = scale;
            this.additive = additive;
        }
    }

    /** 分数飘字：弹入 -> 上浮 -> 淡出。 */
    private static class Popup {
        float x, y, t, life;
        int value;

        Popup(float x, float y, int value) {
            this.x = x;
            this.y = y;
            this.value = value;
            this.t = 0f;
            this.life = 1.05f;
        }
    }

    public PandoraScene() {
        this(false);
    }

    public PandoraScene(boolean classic) {
        this.classic = classic;
        this.rows = classic ? 7 : 6;
        this.gridBottom = classic ? 915f : 800f;
    }

    @Override
    public void enter(Assets assets) {
        this.assets = assets;
        if (classic) {
            bg = assets.texture("Images/stage_classic/stage_bg_RETINA.png");
            board = assets.texture("Images/stage_classic/stage_tree_RETINA.png");
            grass = assets.texture("Images/stage_classic/stage_tree_grass_RETINA.png");
            gaugeBar = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_bar@2x.png");
            gaugeHead = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_head@2x.png");
            gaugeAlert = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_alert@2x.png");
            boardX = 25f; boardY = 90f; boardW = 590f; boardH = 857f;
            for (int i = 0; i < 10; i++) {
                menuLevelFont[i] = assets.get(PLIST_SCORE, "stage_menubar_level_" + i + "@2x.png");
                menuScoreFont[i] = assets.get(PLIST_SCORE, "stage_menubar_score_" + i + "@2x.png");
            }
        } else {
            bg = assets.texture("Images/stage_pandora/pandora_bg_B_RETINA.png");
            board = assets.texture("Images/stage_pandora/pandora_grid_RETINA.png");
            menubar = assets.get(PLIST_FRONT, "pandora_menubar@2x.png");
            bottom = assets.get(PLIST_FRONT, "pandora_bottom@2x.png");
            gauge = assets.get(PLIST_STAGE, "pandora_grid_gauge@2x.png");
            gaugeWhite = assets.get(PLIST_STAGE, "pandora_bottom_gauge_white@2x.png");
            badge = assets.get(PLIST_STAGE, "pandora_grid_time@2x.png");
            boardX = 10f; boardY = 150f; boardW = 620f; boardH = 736f;
            for (int i = 0; i < 10; i++) {
                levelFont[i] = assets.get(PLIST_NUMBERS, "pandora_bottom_level_" + i + "@2x.png");
                comboFont[i] = assets.get(PLIST_NUMBERS, "pandora_combo_" + i + "@2x.png");
            }
            for (int i = 0; i < 8; i++) {
                comboText[i] = assets.get(PLIST_COMBO, "pandora_combo_combo_" + (i + 1) + "@2x.png");
            }
        }
        // 结算面板的分数：两种模式都用银色大数字（Classic 之前漏加载导致 TOTAL SCORE 空白）
        for (int i = 0; i < 10; i++) {
            scoreFont[i] = assets.get(PLIST_NUMBERS, "pandora_score_c_a" + i + "@2x.png");
        }
        pauseBg = assets.get(PLIST_STAGE, "stage_pause_bg_nosave@2x.png");
        gameoverBg = assets.get(PLIST_GAMEOVER, "stage_gameover_bg@2x.png");
        levelLabel = assets.get(PLIST_STAGE, "pandora_bottom_level@2x.png");
        alertGrad = assets.get(PLIST_STAGE, "pandora_alert@2x.png");
        glowCloud = assets.get(PLIST_CLOUD, "Cloud_white_01.png");
        star = assets.get(PLIST_STAR, "bomb_star_1.png");
        for (int i = 0; i < COLORS; i++) {
            birds[i] = assets.get(PLIST_CHAR, String.format("box%02d_normal_00@2x.png", i));
        }
        for (int i = 0; i < 6; i++) {
            letterTiles[i] = assets.get(PLIST_LETTER, "pandora_itembox_" + i + "@2x.png");
        }
        for (int i = 0; i < 10; i++) {
            timerFont[i] = assets.get(PLIST_SCORE, "stage_score_" + i + "@2x.png");
        }
        for (int i = 0; i < 4; i++) {
            clouds[i] = assets.get(PLIST_CLOUD, "Cloud_white_0" + (i + 1) + ".png");
        }
        for (int i = 0; i < 3; i++) {
            stars[i] = assets.get(PLIST_STAR, "bomb_star_" + (i + 1) + ".png");
        }
        for (int i = 0; i < 12; i++) {
            firebirds[i] = assets.get(PLIST_FIREBIRD, String.format("firebird_%03d.png", i));
        }
        Log.i("BirzzleRemake", "mode=" + (classic ? "classic" : "pandora")
                + " bg=" + (bg != null) + " board=" + (board != null)
                + " boardRect=" + boardX + "," + boardY + "," + boardW + "x" + boardH);
        reset();
        Log.i("BirzzleRemake", "PandoraScene started");
    }

    // ================================================================ 初始化

    private void reset() {
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < ROWS; y++) grid[x][y] = null;
        }
        riseTimer = 0f;
        score = 0;
        level = 1;
        popBirds = 0;
        maxCombo = 0;
        lettersGot = 0;
        timeLeft = classic ? 0f : 120f;
        elapsed = 0f;
        hurry = false;
        shakeT = 0f;
        dangerPending = false;
        dangerTimer = 0f;
        topAlertPlayed = false;
        comboShow = 0f;
        startBanner = 1.6f;
        state = PLAY;
        overT = 0f;
        selX = -1;
        selY = -1;
        dragging = false;
        mPopups.clear();
        mParticles.clear();
        mSpecials.clear();
        pendingPowers.clear();
        phase = PH_IDLE;
        phaseT = 0f;
        chain = 0;
        swapPhase = 0;
        swapT = 0f;
        idleTime = 0f;
        hintMove = null;
        hintTimer = 0f;
        hoverX = -1;
        hoverY = -1;
        fixTimer = 0f;
        fixTries = 0;
        shuffleT = -1f;
        shuffleChanged = false;
        shuffleFlash = 0f;
        Audio.bgm(classic ? "Sounds/BGM/Play_bgm_long.mp3" : "Sounds/BGM/pandora_bgm.mp3");
        // 开局必须保证有解，否则会立刻触发兜底升行，起手就多一行
        int tries = 0;
        do {
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < ROWS; y++) grid[x][y] = null;
            }
            fillInitial();
        } while (findHintMove() == null && ++tries < 30);
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < COLS; x++) sb.append(colorAt(x, y)).append(x == COLS - 1 ? " | " : ",");
        }
        Log.i("BirzzleRemake", "grid " + sb);
        Log.i("BirzzleRemake", "hint " + findHint() + " rerolls=" + tries);
    }

    private void fillInitial() {
        int h = 4;
        for (int x = 0; x < COLS; x++) {
            for (int y = rows - h; y < rows; y++) {
                grid[x][y] = newBird(randomSafe(x, y), x, y);
            }
        }
        // 字母宝箱：Pandora 模式随机放在中间层的某个格子里
        if (!classic) {
            int lx = rnd.nextInt(COLS);
            int ly = rows - h + 1 + rnd.nextInt(Math.max(1, h - 1));
            if (ly < rows) grid[lx][ly] = newBird(LETTER_BASE + rnd.nextInt(6), lx, ly);
        }
    }

    private Bird newBird(int val, int gx, int gy) {
        Bird b = new Bird(nextBirdId++, val, gx, gy, cellCx(gx), cellCy(gy));
        b.seed = rnd.nextFloat() * 6.2832f;
        return b;
    }

    private int randomSafe(int x, int y) {
        for (int attempt = 0; attempt < 40; attempt++) {
            int c = rnd.nextInt(COLORS);
            if (x >= 2 && colorAt(x - 1, y) == c && colorAt(x - 2, y) == c) continue;
            if (y >= 2 && colorAt(x, y - 1) == c && colorAt(x, y - 2) == c) continue;
            return c;
        }
        return rnd.nextInt(COLORS);
    }

    // ================================================================ 更新

    @Override
    public void update(float dt) {
        mTime += dt;
        for (int i = mPopups.size() - 1; i >= 0; i--) {
            Popup p = mPopups.get(i);
            p.t += dt;
            p.life -= dt;
            if (p.life <= 0) mPopups.remove(i);
        }
        for (int i = mParticles.size() - 1; i >= 0; i--) {
            Particle p = mParticles.get(i);
            p.life -= dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy += 260f * dt;
            p.vx *= 1f - Math.min(0.9f, dt * 2.2f);
            if (p.life <= 0) mParticles.remove(i);
        }
        for (int i = mSpecials.size() - 1; i >= 0; i--) {
            SpecialFx fx = mSpecials.get(i);
            fx.t += dt;
            if (fx.t >= fx.dur) mSpecials.remove(i);
        }
        if (comboShow > 0) comboShow = Math.max(0, comboShow - dt);
        if (state == OVER) overT += dt;
        if (state != PLAY) return;

        if (startBanner > 0) startBanner = Math.max(0, startBanner - dt);
        if (shakeT > 0) shakeT = Math.max(0f, shakeT - dt * 3.2f);

        updatePhase(dt);
        updateBirds(dt);
        updateShuffle(dt);

        if (swapPhase != 0) {
            swapT += dt;
            if (swapPhase == 1 && swapT >= SWAP_DUR) {
                if (swMatch) {
                    swapPhase = 0;
                    startResolve();
                } else {
                    // 无效交换：反向 tween 回弹（弹簧带一点过冲，手感更接近原版）
                    doSwap(swX1, swY1, swX2, swY2);
                    swapPhase = 2;
                    swapT = 0f;
                }
            } else if (swapPhase == 2 && swapT >= SWAP_BACK_DUR) {
                swapPhase = 0;
            }
        }

        boolean busy = phase != PH_IDLE || swapPhase != 0 || shuffleT >= 0;

        if (!busy) {
            idleTime += dt;
            if (idleTime > 4.5f && hintMove == null && selX < 0) {
                hintMove = findHintMove();
                hintTimer = 3f;
                if (hintMove == null) {
                    ensurePlayable();
                    hintMove = findHintMove();
                    hintTimer = 3f;
                }
                if (hintMove != null) {
                    Log.i("BirzzleRemake", "idle hint " + hintMove[0] + "," + hintMove[1]
                            + " -> " + hintMove[2] + "," + hintMove[3]);
                }
            }
            // 死局兜底：优先顶一行新鸟上来（原版就是靠新鸟制造机会），顶两次还不行才重排
            if (fixTimer > 0) {
                fixTimer -= dt;
                if (fixTimer <= 0) {
                    if (findHintMove() != null) {
                        fixTries = 0;
                    } else if (maxH() <= rows - 2 && fixTries < 2) {
                        fixTries++;
                        Log.i("BirzzleRemake", "deadlock -> push row (" + fixTries + ")");
                        riseRows();
                    } else {
                        startShuffle();
                    }
                }
            }
        }
        if (hintTimer > 0) {
            hintTimer -= dt;
            if (hintTimer <= 0) {
                hintMove = null;
                idleTime = 0f;
            }
        }

        elapsed += dt;
        if (!classic) {
            timeLeft -= dt;
            if (timeLeft <= 10f && !hurry) {
                hurry = true;
                Audio.sfx("pandora_alert.ogg");
                Audio.bgm("Sounds/BGM/Birzzle_HurryUp.mp3");
            }
            if (timeLeft <= 0) {
                timeLeft = 0;
                endGame();
                return;
            }
        }

        // 危险度：贴着顶部就一直告警；堆满后 2.5 秒内没降下来就结束
        if (classic) {
            if (maxH() >= rows && !topAlertPlayed) {
                topAlertPlayed = true;
                Audio.sfx("event_alert.ogg");
            } else if (maxH() < rows - 1) {
                topAlertPlayed = false;
            }
        }
        if (dangerPending) {
            dangerTimer -= dt;
            if (maxH() < rows) {
                dangerPending = false;
            } else if (dangerTimer <= 0f) {
                endGame();
                return;
            }
        }

        // 升行节奏跟着棋盘密度走：棋盘越空顶得越快，避免“消完一大片只能干等”
        float interval = riseInterval();
        if (!busy) {
            riseTimer += dt;
            if (riseTimer >= interval) {
                riseTimer -= interval;
                riseRows();
            }
        } else if (riseTimer > interval - 0.5f) {
            riseTimer = interval - 0.5f;
        }
    }

    /** 棋盘密度（0..1）。 */
    private float density() {
        return totalBirds() / (float) (COLS * rows);
    }

    private int totalBirds() {
        int n = 0;
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) if (grid[x][y] != null) n++;
        }
        return n;
    }

    /**
     * 升行间隔：棋盘正常密度时保持原来的基础间隔（Classic 12s / Pandora 15s）；
     * 只有明显变空时才加速（最快 2.4s / 3s），避免“消完一大片只能干等十几秒”。
     */
    private float riseInterval() {
        float base = classic ? 12f : 15f;
        float fast = classic ? 2.4f : 3.0f;
        float d = Math.max(0f, Math.min(1f, density()));
        if (d >= 0.60f) return base;
        float k = d / 0.60f;
        k = k * k;
        return fast + (base - fast) * k;
    }

    /** 消除 -> 下落 -> 连锁 的阶段推进。 */
    private void updatePhase(float dt) {
        if (phase == PH_CLEAR) {
            phaseT += dt;
            float step = dt / CLEAR_DUR;
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird b = grid[x][y];
                    if (b != null && b.dying) b.dieT = Math.min(1f, b.dieT + step);
                }
            }
            if (phaseT >= CLEAR_DUR) {
                applyClear();
                phase = PH_FALL;
                phaseT = 0f;
            }
        } else if (phase == PH_FALL) {
            phaseT += dt;
            if (phaseT >= FALL_DUR && (phaseT >= 0.36f || birdsSettled())) {
                if (hasMatch()) stepResolve();
                else finishResolve();
            }
        }
    }

    /** 弹簧积分：视觉位置追向逻辑格，带速度上限和落位吸附。 */
    private void updateBirds(float dt) {
        float remain = dt;
        int guard = 0;
        while (remain > 0.0001f && guard++ < 10) {
            float h = Math.min(remain, 1f / 120f);
            remain -= h;
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird b = grid[x][y];
                    if (b == null) continue;
                    if (dragging && x == selX && y == selY) continue;
                    float tx = cellCx(b.gx);
                    float ty = cellCy(b.gy);
                    b.vx += ((tx - b.x) * SPRING_K - b.vx * SPRING_D) * h;
                    b.vy += ((ty - b.y) * SPRING_K - b.vy * SPRING_D) * h;
                    if (b.vy > MAX_FALL_SPEED) b.vy = MAX_FALL_SPEED;
                    if (b.vy < -MAX_FALL_SPEED) b.vy = -MAX_FALL_SPEED;
                    b.x += b.vx * h;
                    b.y += b.vy * h;
                    if (Math.abs(tx - b.x) < 0.35f && Math.abs(b.vx) < 10f) {
                        b.x = tx;
                        b.vx = 0f;
                    }
                    if (Math.abs(ty - b.y) < 0.35f && Math.abs(b.vy) < 10f) {
                        b.y = ty;
                        b.vy = 0f;
                    }
                }
            }
        }
        if (phase != PH_CLEAR) {
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird b = grid[x][y];
                    if (b == null) continue;
                    if (b.pop > 0) b.pop = Math.max(0f, b.pop - dt * 4.5f);
                    if (b.flash > 0) b.flash = Math.max(0f, b.flash - dt * 3.2f);
                }
            }
        }
    }

    private boolean birdsSettled() {
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                Bird b = grid[x][y];
                if (b == null) continue;
                if (Math.abs(b.y - cellCy(b.gy)) > 1.2f || Math.abs(b.vy) > 40f) return false;
            }
        }
        return true;
    }

    // ================================================================ 消除

    private void startResolve() {
        if (phase != PH_IDLE) return;
        chain = 0;
        stepResolve();
    }

    private void stepResolve() {
        boolean[][] remove = findMatches();
        int count = 0;
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) if (remove[x][y]) count++;
        }
        if (count == 0) {
            finishResolve();
            return;
        }
        chain++;
        int gained = count * 10 * chain;
        score += gained;
        popBirds += count;
        if (chain > maxCombo) maxCombo = chain;

        float popX = 0, popY = 0;
        int popN = 0;
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                if (remove[x][y]) {
                    popX += cellCx(x);
                    popY += cellCy(y);
                    popN++;
                }
            }
        }
        if (popN > 0) mPopups.add(new Popup(popX / popN, popY / popN, gained));

        // 4 连及以上：记录 Power Bird 生成点（等压实后再放）
        pendingPowers.clear();
        pendingPowers.addAll(mBigGroups);

        // 相邻的字母宝箱一并收走
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                Bird b = grid[x][y];
                if (b == null || remove[x][y]) continue;
                if (b.val >= LETTER_BASE && b.val < POWER_BASE && adjacentTo(remove, x, y)) {
                    remove[x][y] = true;
                    lettersGot++;
                    score += 1000;
                    mPopups.add(new Popup(cellCx(x), cellCy(y), 1000));
                    Audio.sfx("pandora_box_remove.ogg");
                }
            }
        }

        spawnClearFx(remove, pendingPowers);

        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                Bird b = grid[x][y];
                if (b != null) {
                    b.dying = true;
                    b.dieT = 0f;
                }
            }
        }
        phase = PH_CLEAR;
        phaseT = 0f;
        Audio.sfx("Bird_remove.ogg");
    }

    /** 清掉濒死鸟并向底部压实（不补鸟，新鸟只从定时升行进入）。 */
    private void applyClear() {
        for (int x = 0; x < COLS; x++) {
            int write = rows - 1;
            for (int y = rows - 1; y >= 0; y--) {
                Bird b = grid[x][y];
                if (b == null) continue;
                if (b.dying) {
                    grid[x][y] = null;
                    continue;
                }
                if (write != y) {
                    grid[x][write] = b;
                    grid[x][y] = null;
                    b.gy = write;
                }
                write--;
            }
        }
        for (int[] p : pendingPowers) {
            int px = p[0];
            int h = colHeight(px);
            if (h <= 0) {
                Bird nb = newBird(POWER_BASE + p[2], px, rows - 1);
                nb.pop = 1f;
                grid[px][rows - 1] = nb;
            } else {
                int py = Math.max(rows - h, Math.min(p[1], rows - 1));
                Bird b = grid[px][py];
                if (b != null) {
                    b.val = POWER_BASE + p[2];
                    b.pop = 1f;
                }
            }
        }
        if (!pendingPowers.isEmpty()) {
            Audio.sfx("Bird_vibration.ogg");
            Audio.sfx("item_firebomb.ogg");
        }
        pendingPowers.clear();
    }

    private void finishResolve() {
        phase = PH_IDLE;
        phaseT = 0f;
        if (chain >= 2) {
            comboVal = chain;
            comboShow = 1.4f;
            shakeT = 1f;
            Audio.sfx("pandora_up.ogg");
            for (int i = 0; i < 12; i++) {
                Region st = stars[rnd.nextInt(stars.length)];
                if (st == null) continue;
                mParticles.add(new Particle(st, 320 + (rnd.nextFloat() - 0.5f) * 300f,
                        420 + (rnd.nextFloat() - 0.5f) * 180f,
                        (rnd.nextFloat() - 0.5f) * 260f, -110f - rnd.nextFloat() * 180f,
                        0.45f + rnd.nextFloat() * 0.3f, 0.35f, 1f, 1f, 0.92f, 0.45f, true));
            }
        }
        if (chain > 0) {
            ensurePlayable();
            // 刚消掉一大片：把升行计时往前推，新鸟尽快补位（不然玩家只能干等）
            if (density() < 0.30f) {
                riseTimer = Math.max(riseTimer, riseInterval() - 0.45f);
            }
            Log.i("BirzzleRemake", "clear chain=" + chain + " score=" + score
                    + " maxH=" + maxH() + " birds=" + totalBirds()
                    + " nextRise=" + String.format("%.1f", Math.max(0f, riseInterval() - riseTimer)));
        }
        chain = 0;
    }

    private boolean adjacentTo(boolean[][] remove, int x, int y) {
        if (x > 0 && remove[x - 1][y]) return true;
        if (x < COLS - 1 && remove[x + 1][y]) return true;
        if (y > 0 && remove[x][y - 1]) return true;
        if (y < rows - 1 && remove[x][y + 1]) return true;
        return false;
    }

    /** 分层特效：每只鸟一团白雾 + 星星；整组一颗大闪光；4 连火鸟。 */
    private void spawnClearFx(boolean[][] remove, ArrayList<int[]> powers) {
        int total = 0;
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) if (remove[x][y]) total++;
        }
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                float cx = cellCx(x);
                float cy = cellCy(y);
                Region cloud = clouds[rnd.nextInt(clouds.length)];
                if (cloud != null) {
                    mParticles.add(new Particle(cloud, cx + (rnd.nextFloat() - 0.5f) * 18f,
                            cy + (rnd.nextFloat() - 0.5f) * 18f,
                            (rnd.nextFloat() - 0.5f) * 50f, -30f - rnd.nextFloat() * 60f,
                            0.34f + rnd.nextFloat() * 0.2f, 0.5f, 1.45f, 1f, 1f, 1f, true));
                }
                int n = 2 + (total >= 6 ? 1 : 0);
                for (int i = 0; i < n; i++) {
                    Region st = stars[rnd.nextInt(stars.length)];
                    if (st == null) continue;
                    float ang = rnd.nextFloat() * 6.2832f;
                    float spd = 140f + rnd.nextFloat() * 190f;
                    mParticles.add(new Particle(st, cx, cy,
                            (float) Math.cos(ang) * spd, (float) Math.sin(ang) * spd - 60f,
                            0.28f + rnd.nextFloat() * 0.22f, 0.42f, 0.05f, 1f, 0.94f, 0.45f, true));
                }
            }
        }
        // 整组的大团白雾（让 3 连也有明显的爆开感）
        if (total >= 3) {
            float ax = 0, ay = 0;
            int n = 0;
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < rows; y++) {
                    if (remove[x][y]) {
                        ax += cellCx(x);
                        ay += cellCy(y);
                        n++;
                    }
                }
            }
            if (n > 0) {
                Region cloud = clouds[0];
                if (cloud != null) {
                    mParticles.add(new Particle(cloud, ax / n, ay / n, 0f, -20f,
                            0.28f, 0.8f, 2.1f, 1f, 1f, 1f, true));
                }
            }
        }
        for (int[] p : powers) {
            float cx = cellCx(p[0]);
            float cy = cellCy(p[1]);
            mSpecials.add(new SpecialFx(firebirds, cx, cy, 0.55f, 1.2f, true));
            for (int i = 0; i < 6; i++) {
                Region st = stars[rnd.nextInt(stars.length)];
                if (st == null) continue;
                mParticles.add(new Particle(st, cx, cy,
                        (rnd.nextFloat() - 0.5f) * 300f, -120f - rnd.nextFloat() * 180f,
                        0.4f + rnd.nextFloat() * 0.25f, 0.4f, 1.1f, 1f, 0.85f, 0.3f, true));
            }
        }
    }

    /** 点击/拖动 power bird，引爆目标周围的 3×3。 */
    private void powerBlast(int cx, int cy) {
        boolean[][] remove = new boolean[COLS][ROWS];
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                int x = cx + dx, y = cy + dy;
                if (!valid(x, y)) continue;
                Bird b = grid[x][y];
                if (b == null) continue;
                remove[x][y] = true;
                count++;
                if (b.val >= LETTER_BASE && b.val < POWER_BASE) {
                    lettersGot++;
                    score += 1000;
                    Audio.sfx("pandora_box_remove.ogg");
                }
            }
        }
        if (count == 0) return;
        score += count * 20;
        popBirds += count;
        mPopups.add(new Popup(cellCx(cx), cellCy(cy), count * 20));
        spawnClearFx(remove, new ArrayList<int[]>());
        mSpecials.add(new SpecialFx(firebirds, cellCx(cx), cellCy(cy), 0.55f, 1.5f, true));
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                Bird b = grid[x][y];
                if (b != null) {
                    b.dying = true;
                    b.dieT = 0f;
                }
            }
        }
        phase = PH_CLEAR;
        phaseT = 0f;
        shakeT = 1f;
        Audio.sfx("item_lighting.ogg");
        Audio.sfx("Bird_remove.ogg");
    }

    // ================================================================ 升行

    /** 定时从底部升上一行：整列上移一格，新的鸟从棋盘下方弹入。 */
    private void riseRows() {
        if (dangerPending) return;
        if (classic && maxH() >= rows) {
            dangerPending = true;
            dangerTimer = 2.5f;
            shakeT = 1f;
            Audio.sfx("event_alert.ogg");
            return;
        }
        boolean moved = false;
        for (int x = 0; x < COLS; x++) {
            int h = colHeight(x);
            if (h >= rows) continue;
            for (int y = rows - h - 1; y < rows - 1; y++) {
                grid[x][y] = grid[x][y + 1];
                if (grid[x][y] != null) grid[x][y].gy = y;
            }
            Bird nb = newBird(rnd.nextInt(COLORS), x, rows - 1);
            // 从棋盘下沿之外弹入，弹簧会把它带到位
            nb.y = cellCy(rows - 1) + CELL * 1.25f;
            nb.vy = -120f;
            grid[x][rows - 1] = nb;
            moved = true;
        }
        if (moved) {
            shakeT = Math.max(shakeT, 0.35f);
            Audio.sfx("Bird_add.ogg");
            // 棋盘还很空：紧接着再顶一行，快速补到能正常玩的密度
            if (density() < 0.34f) {
                riseTimer = Math.max(riseTimer, riseInterval() - 1.1f);
            }
            if (hasMatch()) startResolve();
        }
    }

    // ================================================================ 绘制

    @Override
    public void draw(Gfx g) {
        if (bg != null) g.draw(bg, 0, 0, 640, 960, 1f);
        if (board != null) g.draw(board, boardX, boardY, boardW, boardH, 1f);

        float shX = shakeT > 0 ? (float) Math.sin(mTime * 54f) * 5.5f * shakeT : 0f;
        float shY = shakeT > 0 ? (float) Math.cos(mTime * 47f) * 4f * shakeT : 0f;
        float shScale = shuffleScale();

        // 1) 普通鸟
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < COLS; x++) {
                Bird b = grid[x][y];
                if (b == null || b.dying) continue;
                if (x == selX && y == selY) continue;
                float cx = b.x + shX;
                float cy = b.y + shY;
                float dx = 0f, dy = 0f;
                float sc = (1f + b.pop * 0.22f) * shScale;
                boolean hovered = (hoverX == x && hoverY == y && selX >= 0);
                if (hovered) {
                    float p2 = 0.5f + 0.5f * (float) Math.sin(mTime * 26f);
                    dx = (float) Math.sin(mTime * 62f) * (4.5f + 2.5f * p2);
                    dy = (float) Math.cos(mTime * 53f) * 3.2f;
                    sc *= 1.13f;
                    if (glowCloud != null) {
                        g.setAdditive(true);
                        g.drawCentered2(glowCloud, cx + dx, cy + dy, 2.25f, 2.25f,
                                0.30f + 0.20f * p2);
                        g.setAdditive(false);
                    }
                }
                boolean hint = hintMove != null &&
                        ((x == hintMove[0] && y == hintMove[1]) || (x == hintMove[2] && y == hintMove[3]));
                if (hint) {
                    // 原版提示：鸟身上一圈白色放射状爆闪，而不是左右抖
                    float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 8f);
                    sc *= 1.05f + 0.05f * pulse;
                    if (glowCloud != null) {
                        g.setAdditive(true);
                        float g1 = 2.05f + 0.18f * pulse;
                        g.drawCentered2(glowCloud, cx, cy, g1, g1, 0.62f + 0.28f * pulse);
                        float g2 = 2.60f + 0.26f * pulse;
                        g.drawCentered2(glowCloud, cx, cy, g2, g2, 0.16f + 0.14f * pulse);
                        g.setAdditive(false);
                    }
                }
                drawBirdValue(g, b, cx + dx, cy + dy, sc, sc, 1f);
                if (hint) {
                    float hp = 0.5f + 0.5f * (float) Math.sin(mTime * 8f);
                    drawWhiteFlash(g, b, cx + dx, cy + dy, sc, 0.18f + 0.22f * hp);
                }
                if (b.flash > 0) drawWhiteFlash(g, b, cx + dx, cy + dy, sc, b.flash * 0.75f);
            }
        }

        // 2) 正在消除的鸟（顶层，放大 + 白闪 + 抖动）
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < COLS; x++) {
                Bird b = grid[x][y];
                if (b == null || !b.dying) continue;
                drawDying(g, b, b.x + shX, b.y + shY);
            }
        }

        // 3) 选中 / 拖拽中的鸟
        if (selX >= 0 && selY >= 0 && grid[selX][selY] != null) {
            Bird b = grid[selX][selY];
            float cx = dragging ? dragX : cellCx(selX) + shX;
            float cy = dragging ? dragY - 10f : cellCy(selY) + shY;
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 10f);
            if (!dragging) cy -= 2.5f * pulse;
            if (glowCloud != null) {
                g.setAdditive(true);
                float gs = 2.45f + 0.15f * pulse;
                g.drawCentered2(glowCloud, cx, cy, gs, gs, 0.34f + 0.16f * pulse);
                g.setAdditive(false);
            }
            float sc = 1.18f + 0.03f * pulse;
            drawBirdValue(g, b, cx, cy, sc, sc, 1f);
        }

        // 重排时的一次全屏白闪，盖住“颜色被换掉”的瞬间
        if (shuffleFlash > 0f) {
            g.setAdditive(true);
            g.drawTint(assets.white(), 0, 0, 640, 960, 0.26f * shuffleFlash, 1f, 1f, 1f);
            g.setAdditive(false);
        }

        drawParticles(g);
        drawSpecials(g);

        if (classic) drawClassicHud(g);
        else drawPandoraHud(g);

        if (comboShow > 0 && comboVal >= 2) {
            float a = Math.min(1f, comboShow * 2f);
            if (comboVal - 1 < comboText.length) {
                Region img = comboText[comboVal - 1];
                if (img != null) g.draw(img, 300, 300, 224, 50, a);
            }
            drawNumberLeft(g, comboFont, Integer.toString(comboVal), 268, 294, 0.62f, a);
        }
        if (!classic && startBanner > 0) {
            float a = Math.min(1f, startBanner * 1.4f);
            Region start = assets.get(PLIST_STAGE, "pandora_start@2x.png");
            if (start != null) g.drawCentered(start, 320, 360, 1.0f, a);
        }

        drawPopups(g);
        drawDanger(g);

        if (state == PAUSED) drawPause(g);
        else if (state == OVER) drawGameOver(g);
    }

    /** 单只鸟的绘制（普通鸟/字母/Power 三种）。 */
    private void drawBirdValue(Gfx g, Bird b, float cx, float cy, float sx, float sy, float alpha) {
        float v = Math.abs(b.vy);
        float stretch = Math.min(0.09f, v / 9000f);
        sx *= 1f - stretch * 0.45f;
        sy *= 1f + stretch;
        int val = b.val;
        if (val >= POWER_BASE) {
            drawPowerBird(g, val - POWER_BASE, cx, cy, (sx + sy) * 0.5f);
        } else if (val >= LETTER_BASE) {
            Region r = letterTiles[Math.min(letterTiles.length - 1, val - LETTER_BASE)];
            g.drawCentered2(r, cx, cy, 1.05f * sx, 1.05f * sy, alpha);
        } else if (val >= 0 && val < birds.length) {
            g.drawCentered2(birds[val], cx, cy, BIRD_BASE * sx, BIRD_BASE * sy, alpha);
        }
    }

    /** 鸟身上叠一层加法白色，用于重排换色瞬间的提亮。 */
    private void drawWhiteFlash(Gfx g, Bird b, float cx, float cy, float sc, float amount) {
        int val = b.val;
        if (val < 0 || val >= birds.length || birds[val] == null) return;
        float w = birds[val].ow * BIRD_BASE * sc;
        float h = birds[val].oh * BIRD_BASE * sc;
        g.setAdditive(true);
        g.drawTint(birds[val], cx - w / 2f, cy - h / 2f, w, h, amount, 1f, 1f, 1f);
        g.setAdditive(false);
    }

    /** 消除中的鸟：先撑大再缩没，同时叠加白色闪光和云雾。 */
    private void drawDying(Gfx g, Bird b, float cx, float cy) {
        float k = b.dieT;
        float s;
        float a;
        if (k < 0.42f) {
            float u = k / 0.42f;
            s = 1f + 0.28f * u;
            a = 1f;
        } else {
            float u = (k - 0.42f) / 0.58f;
            s = 1.28f * (1f - 0.9f * u);
            a = 1f - u;
        }
        float jx = (float) Math.sin(k * 42f + b.seed) * 5f * (1f - k);
        float jy = (float) Math.cos(k * 37f + b.seed) * 3f * (1f - k);
        float px = cx + jx;
        float py = cy + jy;

        if (glowCloud != null) {
            g.setAdditive(true);
            float gs = (1.85f + k * 1.55f);
            g.drawCentered2(glowCloud, px, py, gs, gs, (1f - k) * 0.85f);
            g.setAdditive(false);
        }
        drawBirdValue(g, b, px, py, s, s, a);
        // 白色闪光叠在鸟身上，模拟原版“闪白再消失”
        if (k < 0.55f && b.val < POWER_BASE) {
            int val = b.val;
            if (val >= 0 && val < birds.length) {
                g.setAdditive(true);
                float w = birds[val].ow * BIRD_BASE * s;
                float h = birds[val].oh * BIRD_BASE * s;
                g.drawTint(birds[val], px - w / 2f, py - h / 2f, w, h,
                        (1f - k / 0.55f) * 0.85f, 1f, 1f, 1f);
                g.setAdditive(false);
            }
        }
    }

    private void drawPowerBird(Gfx g, int color, float cx, float cy, float scale) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 6.0f);
        if (glowCloud != null) {
            g.setAdditive(true);
            float g1 = 70f + 10f * pulse;
            float g2 = 52f + 8f * pulse;
            g.drawTint(glowCloud, cx - g1, cy - g1, g1 * 2, g1 * 2,
                    0.35f + 0.22f * pulse, 1f, 0.95f, 0.55f);
            g.drawTint(glowCloud, cx - g2, cy - g2, g2 * 2, g2 * 2,
                    0.30f + 0.22f * pulse, 1f, 1f, 0.85f);
            g.setAdditive(false);
        }
        if (color >= 0 && color < birds.length) {
            g.drawCentered2(birds[color], cx, cy, BIRD_BASE * 1.06f * scale,
                    BIRD_BASE * 1.06f * scale, 1f);
        }
        if (star != null) {
            g.setAdditive(true);
            g.drawCentered(star, cx + 32, cy - 30, 0.55f + 0.15f * pulse, 0.6f + 0.4f * pulse);
            g.drawCentered(star, cx - 30, cy + 32, 0.46f + 0.12f * pulse, 0.5f + 0.35f * pulse);
            g.drawCentered(star, cx - 33, cy - 22, 0.32f + 0.08f * pulse, 0.4f + 0.3f * pulse);
            g.setAdditive(false);
        }
    }

    private void drawParticles(Gfx g) {
        boolean additiveOn = false;
        for (Particle p : mParticles) {
            if (p.img == null) continue;
            float k = 1f - p.life / p.max;
            float scale = p.s0 + (p.s1 - p.s0) * k;
            float alpha = Math.max(0f, p.life / p.max);
            if (p.additive) alpha *= 0.9f;
            if (p.additive != additiveOn) {
                additiveOn = p.additive;
                g.setAdditive(additiveOn);
            }
            float w = p.img.ow * scale;
            float h = p.img.oh * scale;
            g.drawTint(p.img, p.x - w / 2f, p.y - h / 2f, w, h, alpha, p.cr, p.cg, p.cb);
        }
        if (additiveOn) g.setAdditive(false);
    }

    private void drawSpecials(Gfx g) {
        boolean additiveOn = false;
        for (SpecialFx fx : mSpecials) {
            if (fx.frames == null || fx.frames.length == 0) continue;
            if (fx.additive != additiveOn) {
                additiveOn = fx.additive;
                g.setAdditive(additiveOn);
            }
            int idx = Math.min(fx.frames.length - 1, (int) (fx.t / fx.dur * fx.frames.length));
            Region r = fx.frames[idx];
            if (r != null) g.drawCentered(r, fx.x, fx.y, fx.scale, 0.95f);
        }
        if (additiveOn) g.setAdditive(false);
    }

    /** 分数飘字：白描边 -> 粉色字，弹入后上浮淡出。 */
    private void drawPopups(Gfx g) {
        for (Popup p : mPopups) {
            float k = Math.min(1f, p.t / 1.05f);
            float inK = Math.min(1f, p.t / 0.14f);
            float s = 0.62f + 0.52f * easeOutBack(inK);
            if (p.t > 0.3f) s -= Math.min(0.12f, (p.t - 0.3f) * 0.4f);
            float a = k > 0.62f ? Math.max(0f, (1f - k) / 0.38f) : 1f;
            float py = p.y - 46f * easeOut(k) - 8f;
            String str = Integer.toString(p.value);
            float w = measure(timerFont, str, s);
            float px = p.x - w / 2f;
            drawNumberLeft(g, timerFont, str, px, py, s * 1.14f, a * 0.55f);
            drawNumberLeftTint(g, timerFont, str, px, py, s, a, 1f, 0.42f, 0.80f);
        }
    }

    private float easeOut(float t) {
        float u = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - u * u;
    }

    private float easeOutBack(float t) {
        float c = 1.70158f;
        float c3 = c + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c * u * u;
    }

    // ================================================================ HUD

    private void drawPandoraHud(Gfx g) {
        if (menubar != null) g.draw(menubar, 0, 0, 640, 144, 1f);
        if (gaugeWhite != null) g.draw(gaugeWhite, 200, 862, 232, 46, 1f);
        if (bottom != null) g.draw(bottom, 0, 760, 640, 200, 1f);

        float t = Math.max(0f, Math.min(1f, timeLeft / 120f));
        float badgeCx = 80f + 466f * t;
        drawGaugeFill(g, badgeCx);
        if (badge != null) g.drawCentered(badge, badgeCx, 170, 1f, 1f);
        drawClock(g, badgeCx, 168);

        drawScore(g);
        drawLevel(g);
    }

    private void drawClassicHud(Gfx g) {
        if (grass != null) g.draw(grass, 0, 902, 640, 88, 1f);
        drawTreeGauge(g);
        if (levelLabel != null) g.draw(levelLabel, 496, 14, 64, 20, 1f);
        Region lr = menuLevelFont[level];
        if (lr != null) {
            g.draw(lr, 566, 8, lr.ow * 1.5f, lr.oh * 1.5f, 1f);
        }
        drawNumberRight(g, menuScoreFont, Integer.toString(score), 610, 42, 1.15f, 1f);
    }

    /** Classic 顶部树形条 = 鸟群高度/危险度，越接近顶部越满、变红告警。 */
    private void drawTreeGauge(Gfx g) {
        if (gaugeBar == null) return;
        int hgt = maxH();
        float x = 30f, y = 181f, fullW = 555f, h = 24f;
        float f = Math.min(1f, hgt / (float) rows);
        if (f < 0.09f) f = 0.09f;
        float w = fullW * f;
        Region part = new Region();
        part.texture = gaugeBar.texture;
        part.u0 = gaugeBar.u0;
        part.v0 = gaugeBar.v0;
        part.u1 = gaugeBar.u0 + (gaugeBar.u1 - gaugeBar.u0) * f;
        part.v1 = gaugeBar.v1;
        part.ow = (int) w;
        part.oh = gaugeBar.oh;
        g.draw(part, x, y, w, h, 1f);
        if (gaugeHead != null) g.drawCentered(gaugeHead, x + w, y + h / 2f, 1f, 1f);
        if (hgt >= rows - 1 && gaugeAlert != null) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 8f);
            float a = dangerPending ? 0.55f + 0.40f * pulse : 0.20f + 0.28f * pulse;
            g.draw(gaugeAlert, 15, 145, 610, 117, a);
        }
    }

    /** 时间条：白色部分从左侧延伸到计时徽章，随剩余时间缩短。 */
    private void drawGaugeFill(Gfx g, float badgeCx) {
        if (gauge == null) return;
        float fullX = 70f, fullW = 500f;
        float fillW = Math.max(0f, Math.min(fullW, badgeCx - fullX));
        if (fillW < 2f) return;
        Region r = new Region();
        r.texture = gauge.texture;
        r.u0 = gauge.u0;
        r.v0 = gauge.v0;
        r.u1 = gauge.u0 + (gauge.u1 - gauge.u0) * (fillW / fullW);
        r.v1 = gauge.v1;
        r.ow = (int) fillW;
        r.oh = gauge.oh;
        g.draw(r, fullX, 164, fillW, 28, 1f);
    }

    /** 危险提示：棋盘顶部红带 + 全屏红闪 + 边框告警；满格时更急。 */
    private void drawDanger(Gfx g) {
        int h = maxH();
        boolean topRow = h >= rows - 1;
        if (!topRow && !dangerPending) {
            if (!classic && timeLeft <= 10f) drawLowTime(g);
            return;
        }
        float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * (dangerPending ? 15f : 7f));
        float topY = gridBottom - rows * CELL;
        Region grad = alertGrad;
        if (grad != null) {
            float a = dangerPending ? 0.55f + 0.35f * pulse : 0.20f + 0.22f * pulse;
            // 压在最上面那一行鸟身上，直观表示“鸟已经堆到这里”
            g.draw(grad, -20, topY - 12, 680, 96, a);
            if (dangerPending) {
                g.draw(grad, -20, gridBottom - 40, 680, 100, a * 0.85f);
            }
        }
        // 棋盘左右红边，强化“要满出来了”
        if (dangerPending) {
            float a = 0.35f + 0.35f * pulse;
            Region wp = assets.white();
            g.drawTint(wp, 0, topY, 14, gridBottom - topY, a, 1f, 0.1f, 0.1f);
            g.drawTint(wp, 626, topY, 14, gridBottom - topY, a, 1f, 0.1f, 0.1f);
            g.drawTint(wp, 0, 0, 640, 960, 0.10f + 0.10f * pulse, 1f, 0f, 0f);
            if (gaugeAlert != null) {
                g.draw(gaugeAlert, 15, 145, 610, 117, 0.45f + 0.45f * pulse);
            }
        }
        if (!classic) drawLowTime(g);
    }

    private void drawLowTime(Gfx g) {
        if (timeLeft > 10f) return;
        float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 10f);
        Region grad = alertGrad;
        if (grad != null) {
            g.draw(grad, -20, 130, 680, 70, 0.20f + 0.30f * pulse);
        }
    }

    private float cellCx(int x) {
        return GRID_LEFT + x * CELL + CELL / 2f;
    }

    private float cellCy(int y) {
        return gridBottom - (rows - 1 - y) * CELL - CELL / 2f;
    }

    private void drawScore(Gfx g) {
        String s = Integer.toString(score);
        // 顶栏右上角的黑色记分窗：x 489..624、y 16..61，文字居中
        float scale = 0.50f;
        float w = measure(scoreFont, s, scale);
        drawNumberLeft(g, scoreFont, s, 556f - w / 2f, 20f, scale, 1f);
    }

    private void drawClock(Gfx g, float cx, float cy) {
        int total = (int) Math.ceil(timeLeft);
        int mm = total / 60;
        int ss = total % 60;
        String s = mm + ":" + (ss < 10 ? "0" : "") + ss;
        float scale = 0.62f;
        float w = measure(timerFont, s, scale);
        drawNumberLeft(g, timerFont, s, cx - w / 2f, cy - 13f, scale, 1f);
    }

    private void drawLevel(Gfx g) {
        float tr = 0.10f, tg = 0.07f, tb = 0.05f;
        if (levelLabel != null) g.drawTint(levelLabel, 262, 866, 88, 28, 1f, tr, tg, tb);
        String s = Integer.toString(level);
        Region r = levelFont[level];
        if (r != null) {
            float w = r.ow * 0.8f;
            float h = r.oh * 0.8f;
            g.drawTint(r, 358f - w / 2f, 868, w, h, 1f, tr, tg, tb);
        }
    }

    private float measure(Region[] font, String s, float scale) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ':') w += 8 * scale;
            else {
                Region r = font[c - '0'];
                if (r != null) w += r.ow * scale;
            }
        }
        return w;
    }

    private void drawNumberLeft(Gfx g, Region[] font, String s, float x, float y,
                                float scale, float alpha) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ':') {
                Region wp = assets.white();
                g.draw(wp, x + 1, y + 6 * scale, 3, 3, alpha);
                g.draw(wp, x + 1, y + 15 * scale, 3, 3, alpha);
                x += 8 * scale;
                continue;
            }
            Region r = font[c - '0'];
            if (r == null) continue;
            float w = r.ow * scale;
            float h = r.oh * scale;
            g.draw(r, x, y, w, h, alpha);
            x += w;
        }
    }

    private void drawNumberLeftTint(Gfx g, Region[] font, String s, float x, float y,
                                    float scale, float alpha, float cr, float cg, float cb) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ':') {
                Region wp = assets.white();
                g.drawTint(wp, x + 1, y + 6 * scale, 3, 3, alpha, cr, cg, cb);
                g.drawTint(wp, x + 1, y + 15 * scale, 3, 3, alpha, cr, cg, cb);
                x += 8 * scale;
                continue;
            }
            Region r = font[c - '0'];
            if (r == null) continue;
            float w = r.ow * scale;
            float h = r.oh * scale;
            g.drawTint(r, x, y, w, h, alpha, cr, cg, cb);
            x += w;
        }
    }

    private void drawPause(Gfx g) {
        if (pauseBg != null) g.draw(pauseBg, 0, 248, 640, 463, 1f);
    }

    private void drawGameOver(Gfx g) {
        Region wp = assets.white();
        // Pandora 先单独亮 TIME UP，再淡入结算面板，避免两块字叠在一起
        boolean showTimeUp = !classic && overT < 1.0f;
        float fadeStart = showTimeUp ? 0.85f : 0.40f;
        float fade = Math.min(1f, Math.max(0f, (overT - fadeStart) / 0.30f));
        if (fade > 0f) {
            g.drawTint(wp, 0, 0, 640, 960, 0.5f * fade, 0f, 0f, 0f);
            if (gameoverBg != null) g.draw(gameoverBg, 68, 150, 503, 660, fade);
            float px = 68, py = 150;
            drawNumberRight(g, timerFont, Integer.toString(level), px + 452, py + 120, 0.62f, fade);
            int played = (int) elapsed;
            int mm = played / 60;
            int ss = played % 60;
            String time = mm + ":" + (ss < 10 ? "0" : "") + ss;
            drawNumberRight(g, timerFont, time, px + 456, py + 178, 0.62f, fade);
            drawNumberRight(g, timerFont, Integer.toString(popBirds), px + 456, py + 236, 0.62f, fade);
            String sc = Integer.toString(score);
            float sw = measure(scoreFont, sc, 1.05f);
            drawNumberLeft(g, scoreFont, sc, 320f - sw / 2f, 520f, 1.05f, fade);
        }
        if (showTimeUp) {
            Region tu = assets.get(PLIST_STAGE, "pandora_timeup@2x.png");
            if (tu != null) {
                float a;
                if (overT < 0.14f) a = overT / 0.14f;
                else if (overT > 0.62f) a = Math.max(0f, (1.0f - overT) / 0.38f);
                else a = 1f;
                float sc = 1f + 0.10f * Math.min(1f, overT / 0.22f);
                g.drawCentered(tu, 320, 400, sc, a);
            }
        }
    }

    private void drawNumberRight(Gfx g, Region[] font, String s, float rightX, float topY,
                                 float scale, float alpha) {
        float w = measure(font, s, scale);
        drawNumberLeft(g, font, s, rightX - w, topY, scale, alpha);
    }

    // ================================================================ 输入

    @Override
    public Scene onTouch(int action, float x, float y) {
        if (state == OVER) {
            if (action != 1) return null;
            if (overT < 1.15f) return null;
            if (x >= 328 && x <= 548 && y >= 680 && y <= 760) {
                Audio.sfx("buttonclick.ogg");
                reset();
                return null;
            }
            if (x >= 143 && x <= 353 && y >= 680 && y <= 760) {
                Audio.sfx("buttonclick.ogg");
                return new MenuScene();
            }
            return null;
        }
        if (state == PAUSED) {
            if (action != 1) return null;
            if (y >= 385 && y <= 465) { // RESUME
                Audio.sfx("buttonclick.ogg");
                Audio.resumeBgm();
                state = PLAY;
            } else if (y >= 490 && y <= 570) { // RESTART
                Audio.sfx("buttonclick.ogg");
                reset();
            } else if (y >= 595 && y <= 675) { // QUIT
                Audio.sfx("buttonclick.ogg");
                return new MenuScene();
            }
            return null;
        }

        boolean busy = phase != PH_IDLE || swapPhase != 0;

        if (action == 0) { // DOWN
            idleTime = 0f;
            hintMove = null;
            hintTimer = 0f;
            hoverX = -1;
            hoverY = -1;
            if (x >= 8 && x <= 130 && y >= 8 && y <= 130) {
                Audio.sfx("pausebuttonclick.ogg");
                Audio.pauseBgm();
                state = PAUSED;
                return null;
            }
            if (busy) return null;
            int gx = cellX(x), gy = cellY(y);
            if (valid(gx, gy) && grid[gx][gy] != null) {
                selX = gx;
                selY = gy;
                dragX = x;
                dragY = y;
                dragging = false;
            }
        } else if (action == 2) { // MOVE
            if (selX >= 0) {
                dragX = x;
                dragY = y;
                float dx = Math.abs(x - cellCx(selX));
                float dy = Math.abs(y - cellCy(selY));
                if (dx > 10 || dy > 10) dragging = true;
                int hx = cellX(x), hy = cellY(y);
                if (valid(hx, hy) && grid[hx][hy] != null && (hx != selX || hy != selY)) {
                    hoverX = hx;
                    hoverY = hy;
                } else {
                    hoverX = -1;
                    hoverY = -1;
                }
            }
        } else if (action == 1) { // UP
            if (selX < 0) return null;
            if (busy) {
                selX = -1;
                selY = -1;
                dragging = false;
                hoverX = -1;
                hoverY = -1;
                return null;
            }
            int gx = cellX(x), gy = cellY(y);
            Bird sel = grid[selX][selY];
            if (sel != null && sel.val >= POWER_BASE) {
                int bx = valid(gx, gy) ? gx : selX;
                int by = valid(gx, gy) ? gy : selY;
                powerBlast(bx, by);
                selX = -1;
                selY = -1;
                dragging = false;
                return null;
            }
            if (valid(gx, gy) && (gx != selX || gy != selY) && grid[gx][gy] != null) {
                Audio.sfx("Bird_bounce.ogg");
                fixTries = 0;
                doSwap(selX, selY, gx, gy);
                swX1 = selX; swY1 = selY;
                swX2 = gx; swY2 = gy;
                swMatch = hasMatch();
                swapT = 0f;
                swapPhase = 1;
            }
            selX = -1;
            selY = -1;
            dragging = false;
            hoverX = -1;
            hoverY = -1;
        }
        return null;
    }

    private boolean valid(int x, int y) {
        return x >= 0 && x < COLS && y >= 0 && y < rows;
    }

    private int cellX(float vx) {
        return (int) ((vx - GRID_LEFT) / CELL);
    }

    private int cellY(float vy) {
        return rows - 1 - (int) ((gridBottom - vy) / CELL);
    }

    // ================================================================ 逻辑

    private void doSwap(int x1, int y1, int x2, int y2) {
        Bird a = grid[x1][y1];
        Bird b = grid[x2][y2];
        grid[x1][y1] = b;
        grid[x2][y2] = a;
        if (a != null) { a.gx = x2; a.gy = y2; }
        if (b != null) { b.gx = x1; b.gy = y1; }
    }

    private int colorAt(int x, int y) {
        if (!valid(x, y)) return -1;
        Bird b = grid[x][y];
        return b == null ? -1 : b.val;
    }

    private int colHeight(int x) {
        int h = 0;
        for (int y = rows - 1; y >= 0; y--) {
            if (grid[x][y] == null) break;
            h++;
        }
        return h;
    }

    private int maxH() {
        int m = 0;
        for (int x = 0; x < COLS; x++) {
            int h = colHeight(x);
            if (h > m) m = h;
        }
        return m;
    }

    /**
     * 死局兜底。原版在模拟器上静止 39 秒棋盘一格不动，说明它主要靠消除驱动变化，
     * 不会出现“换色重排”这种突兀表现。这里改成：没有可消交换时，先让新一行从底部顶上来
     * （玩家熟悉的正向动作），顶不动（棋盘已满）才做带动画的重排。
     */
    private void ensurePlayable() {
        if (findHintMove() != null) return;
        fixTimer = 0.5f;
    }

    /** 重排：0.34s 收拢 → 换色 + 全屏白闪 → 0.28s 弹回。 */
    private void startShuffle() {
        if (shuffleT >= 0) return;
        shuffleT = 0f;
        shuffleChanged = false;
        Audio.sfx("event_rouletteChange.ogg");
        Log.i("BirzzleRemake", "board shuffle start (no moves)");
    }

    private void updateShuffle(float dt) {
        if (shuffleT < 0) return;
        shuffleT += dt;
        if (!shuffleChanged && shuffleT >= 0.34f) {
            shuffleChanged = true;
            applyShuffleColors();
            shuffleFlash = 1f;
        }
        if (shuffleFlash > 0) shuffleFlash = Math.max(0f, shuffleFlash - dt * 5f);
        if (shuffleT >= 0.66f) {
            shuffleT = -1f;
            Log.i("BirzzleRemake", "board shuffle done hint=" + findHint());
        }
    }

    private void applyShuffleColors() {
        for (int attempt = 0; attempt < 24; attempt++) {
            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird b = grid[x][y];
                    if (b != null && b.val >= 0 && b.val < LETTER_BASE) {
                        b.val = randomSafe(x, y);
                        b.flash = 1f;
                    }
                }
            }
            if (!hasMatch() && findHintMove() != null) return;
        }
    }

    /** 重排过程中整盘鸟的缩放：先收拢再带一点过冲弹回。 */
    private float shuffleScale() {
        if (shuffleT < 0) return 1f;
        if (shuffleT < 0.34f) {
            return 1f - 0.16f * (shuffleT / 0.34f);
        }
        float u = Math.min(1f, (shuffleT - 0.34f) / 0.28f);
        float e = 1f - (1f - u) * (1f - u);
        return 0.84f + 0.16f * e + 0.07f * (float) Math.sin(u * Math.PI);
    }

    private int[] findHintMove() {
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                if (grid[x][y] == null) continue;
                if (x + 1 < COLS && grid[x + 1][y] != null) {
                    doSwap(x, y, x + 1, y);
                    boolean ok = hasMatch();
                    doSwap(x, y, x + 1, y);
                    if (ok) return new int[]{x, y, x + 1, y};
                }
                if (y + 1 < rows && grid[x][y + 1] != null) {
                    doSwap(x, y, x, y + 1);
                    boolean ok = hasMatch();
                    doSwap(x, y, x, y + 1);
                    if (ok) return new int[]{x, y, x, y + 1};
                }
            }
        }
        return null;
    }

    private String findHint() {
        int[] h = findHintMove();
        return h == null ? "none" : h[0] + "," + h[1] + " -> " + h[2] + "," + h[3];
    }

    private boolean hasMatch() {
        boolean[][] m = findMatches();
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) if (m[x][y]) return true;
        }
        return false;
    }

    private final ArrayList<int[]> mBigGroups = new ArrayList<>();

    private boolean[][] findMatches() {
        mBigGroups.clear();
        boolean[][] mark = new boolean[COLS][ROWS];
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < rows; y++) {
                int v = colorAt(x, y);
                if (v < 0 || v >= LETTER_BASE || mark[x][y]) continue;
                ArrayList<int[]> group = new ArrayList<>();
                boolean[][] seen = new boolean[COLS][ROWS];
                collect(x, y, v, seen, group);
                if (group.size() >= 3) {
                    for (int[] p : group) mark[p[0]][p[1]] = true;
                    if (group.size() >= 4) {
                        int[] p = group.get(0);
                        mBigGroups.add(new int[]{p[0], p[1], v});
                    }
                }
            }
        }
        return mark;
    }

    private void collect(int x, int y, int color, boolean[][] seen, ArrayList<int[]> out) {
        if (!valid(x, y) || seen[x][y] || colorAt(x, y) != color) return;
        seen[x][y] = true;
        out.add(new int[]{x, y});
        collect(x + 1, y, color, seen, out);
        collect(x - 1, y, color, seen, out);
        collect(x, y + 1, color, seen, out);
        collect(x, y - 1, color, seen, out);
    }

    private void endGame() {
        if (state == OVER) return;
        state = OVER;
        overT = 0f;
        selX = -1;
        selY = -1;
        dragging = false;
        Audio.sfx("event_alert.ogg");
        Audio.pauseBgm();
    }
}
