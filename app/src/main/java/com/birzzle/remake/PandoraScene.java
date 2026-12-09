package com.birzzle.remake;

import android.util.Log;
import android.view.MotionEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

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
    private static final String PLIST_BOMB_FX = "Images/item_effect/effectbomb_RETINA.plist";
    private static final String PLIST_HOLE_FX = "Images/item_effect/effectblackhole_RETINA.plist";
    private static final String PLIST_ITEM_BOMB = "Images/item/itembomb_RETINA.plist";
    private static final String PLIST_ITEM_FIRE = "Images/item/itemfirebird_RETINA.plist";
    private static final String PLIST_ITEM_LIGHT = "Images/item/itemlightning_RETINA.plist";
    private static final String PLIST_ITEM_HOLE = "Images/item/itemblackhole_RETINA.plist";

    private static final int COLORS = BoardRules.COLORS;
    private static final float CELL = 90f;
    private static final float GRID_LEFT = 50f;

    private static final float BIRD_BASE = 1.08f;

    private static final float SPRING_K = 720f;
    private static final float SPRING_D = 26f;
    private static final float MAX_FALL_SPEED = 880f;

    private static final float CLEAR_DUR = 0.15f;
    private static final float FALL_DUR = 0.20f;
    private static final float SWAP_DUR = 0.14f;
    private static final float SWAP_BACK_DUR = 0.16f;

    private static final int[] LEVEL_NEED = {50, 60, 60, 50, 80, 80, 80, 90, 90};
    private static final float[] LEVEL_DROP = {1000f, 10f, 6f, 7f, 5.5f, 4.5f, 3.5f, 5f, 4f};

    private static final int PH_IDLE = 0;
    private static final int PH_CLEAR = 1;
    private static final int PH_FALL = 2;

    private final GameMode mode;
    private final boolean classic;
    private final boolean challenge;
    private final int columns;
    private final int rows;
    private final float cellW;
    private final float cellH;
    private final float gridLeft;
    private final float birdScale;
    private final float gridBottom;
    private float boardX, boardY, boardW, boardH;

    private static final int LETTER_BASE = BoardRules.LETTER;
    private static final int POWER_BASE = BoardRules.POWER;

    private static final int PLAY = 0;
    private static final int PAUSED = 1;
    private static final int OVER = 2;

    private static final Ui.Box LEGACY_RESUME = new Ui.Box(140, 388, 480, 84);
    private static final Ui.Box LEGACY_RESTART = new Ui.Box(140, 495, 480, 84);
    private static final Ui.Box LEGACY_QUIT = new Ui.Box(140, 601, 480, 84);
    private static final Ui.Box CLASSIC_RESULT_QUIT = new Ui.Box(79, 680, 238, 86);
    private static final Ui.Box CLASSIC_RESULT_RESTART = new Ui.Box(324, 680, 237, 86);

    private Region bg, menubar, board, bottom, gauge, gaugeWhite, badge;
    private Region pausePanel, classicGameOver, timeUp;
    private Region pauseSoundOn, pauseSoundOff;
    private Region levelLabel, gaugeBar, gaugeHead, gaugeAlert, grass, glowCloud, star, alertGrad;
    private final Region topStrip = new Region();
    private final Region gaugePart = new Region();
    private final Region gaugeFillPart = new Region();
    private Region[] menuLevelFont = new Region[10];
    private Region[] menuScoreFont = new Region[10];
    private Region[] birds = new Region[COLORS];
    private Region[] letterTiles = new Region[6];
    private Region[] scoreFont = new Region[10];
    private Region[] timerFont = new Region[10];
    private Region[] levelFont = new Region[10];
    private Region[] comboFont = new Region[10];
    private Region[] comboText = new Region[8];
    private Region[] stars = new Region[3];
    private Region[] firebirds = new Region[12];
    private Region[] bombFx = new Region[19];
    private Region[] holeFx = new Region[24];
    private final Region[][] powerFrames = new Region[4][12];

    private final Bird[][] grid;
    private final Random rnd;
    private final Random visualRandom = new Random();

    private static class Bird {
        int val;
        int gx, gy;
        float x, y;
        float vx, vy;
        float seed;
        boolean dying;
        float dieT;
        float pop;
        float flash;

        Bird(int val, int gx, int gy, float x, float y) {
            this.val = val;
            this.gx = gx;
            this.gy = gy;
            this.x = x;
            this.y = y;
            this.seed = 0f;
        }
    }

    private int phase = PH_IDLE;
    private float phaseT;
    private int chain;
    private record PowerSpawn(BoardRules.Cell cell, int tile) {}
    private final ArrayList<PowerSpawn> pendingPowers = new ArrayList<>();

    private int swapPhase;
    private float swapT;
    private boolean swMatch;
    private int swX1, swY1, swX2, swY2;
    private int pendingSrc = -1, pendingTgt = -1;
    private Bird pendingBird;
    private float throwFromX, throwFromY;
    /** The bird in hand. It is still in the grid, but it is drawn at the finger only. */
    private Bird held;
    private float comboDeadline;

    private float riseTimer;
    private boolean matchPending;
    private float matchGrace;
    private float matchPendingTotal;
    private boolean[][] pendingMatch;
    private int classicLevel;
    private int levelCleared;
    private float dropTimer;
    private float refillTimer;
    private int refillRows;
    private boolean previewReady;
    private int[] previewColors;
    private static final float PREVIEW_Y = 130f;
    /**
     * A sparse Classic board is topped up the way the original does it: whole rows come up from
     * under the floor and lift the pile, one or two at a time, never single birds dropped in.
     */
    private static final int REFILL_MIN = 12;
    private static final float REFILL_STEP = 0.26f;
    private boolean dangerPending;
    private float dangerTimer;
    private boolean topAlertPlayed;
    private int score;
    private int popBirds;
    private int maxCombo;
    private CollectionProgress collection;
    private ModeObjective objective;
    private long runId;
    private RunResult result;
    private CompletableFuture<Boolean> saving;
    private double timeLeft;
    private double elapsed;
    private boolean closing;
    private boolean hurry;
    private float comboShow;
    private int comboVal;
    private float startBanner = 1.6f;
    private int state = PLAY;
    private float overT;

    private int selX = -1, selY = -1;
    private float dragX, dragY;
    private boolean dragging;
    private float mTime;
    private float idleTime;
    private BoardRules.Move hintMove;
    private float hintTimer;
    private int hoverX = -1, hoverY = -1;

    private DeadlockRecovery recovery;
    private int naturalRises;
    private float shuffleT = -1f;
    private boolean shuffleChanged;
    private float shuffleFlash;

    private float shakeT;
    private final ArrayList<Popup> mPopups = new ArrayList<>();
    private final ArrayList<Particle> mParticles = new ArrayList<>();
    private final ArrayList<SpecialFx> mSpecials = new ArrayList<>();
    private final ArrayList<BeamFx> mBeams = new ArrayList<>();

    private static class BeamFx {
        boolean vertical;
        float x, y, t, dur;

        BeamFx(boolean vertical, float x, float y, float dur) {
            this.vertical = vertical;
            this.x = x;
            this.y = y;
            this.dur = dur;
        }
    }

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
            this(frames, x, y, dur, scale, additive, 0f);
        }

        SpecialFx(Region[] frames, float x, float y, float dur, float scale, boolean additive, float delay) {
            this.frames = frames;
            this.x = x;
            this.y = y;
            this.t = -delay;
            this.dur = dur;
            this.scale = scale;
            this.additive = additive;
        }
    }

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

    PandoraScene(GameMode mode) {
        this(mode, new Random());
    }

    PandoraScene(GameMode mode, Random random) {
        this.mode = mode;
        this.rnd = random;
        this.classic = mode == GameMode.CLASSIC;
        this.challenge = mode == GameMode.FROST || mode == GameMode.CANOPY;
        this.rows = mode.rows;
        this.columns = classic ? 7 : BoardRules.COLUMNS;
        this.cellW = classic ? 74.5f : CELL;
        this.cellH = classic ? 74.5f : CELL;
        this.gridLeft = classic ? 61f : GRID_LEFT;
        this.birdScale = classic ? 0.74f : BIRD_BASE;
        this.gridBottom = classic ? 912f : 800f;
        this.grid = new Bird[columns][rows];
    }

    @Override
    void enter(Assets assets, GameStore store) {
        super.enter(assets, store);
        reset();
    }

    @Override
    void bindAssets(Assets assets) {
        super.bindAssets(assets);
        assets.ui();
        mParticles.clear();
        mSpecials.clear();
        if (challenge) return;
        pausePanel = assets.get(PLIST_STAGE, "stage_pause_bg_nosave@2x.png");
        pauseSoundOn = assets.get(PLIST_STAGE_CLASSIC, "stage_pause_sound_on@2x.png");
        pauseSoundOff = assets.get(PLIST_STAGE_CLASSIC, "stage_pause_sound_off@2x.png");
        if (classic) {
            bg = assets.texture("Images/stage_classic/stage_bg_RETINA.png");
            board = assets.texture("Images/stage_classic/stage_tree_RETINA.png");
            grass = assets.texture("Images/stage_classic/stage_tree_grass_RETINA.png");
            gaugeBar = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_bar@2x.png");
            gaugeHead = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_head@2x.png");
            gaugeAlert = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_alert@2x.png");
            classicGameOver = assets.get(PLIST_GAMEOVER, "stage_gameover_bg@2x.png");
            boardX = 34f; boardY = 90f; boardW = 572f; boardH = 822f;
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
            timeUp = assets.get(PLIST_STAGE, "pandora_timeup@2x.png");
            boardX = 10f; boardY = 150f; boardW = 620f; boardH = 736f;
            for (int i = 0; i < 10; i++) {
                levelFont[i] = assets.get(PLIST_NUMBERS, "pandora_bottom_level_" + i + "@2x.png");
            }
        }
        for (int i = 0; i < 10; i++) {
            scoreFont[i] = assets.get(PLIST_NUMBERS, "pandora_score_c_a" + i + "@2x.png");
            comboFont[i] = assets.get(PLIST_NUMBERS, "pandora_combo_" + i + "@2x.png");
            menuScoreFont[i] = assets.get(PLIST_SCORE, "stage_menubar_score_" + i + "@2x.png");
            menuLevelFont[i] = assets.get(PLIST_SCORE, "stage_menubar_level_" + i + "@2x.png");
        }
        for (int i = 0; i < comboText.length; i++) {
            comboText[i] = assets.get(PLIST_COMBO, "pandora_combo_combo_" + (i + 1) + "@2x.png");
        }
        levelLabel = assets.get(PLIST_STAGE, "pandora_bottom_level@2x.png");
        alertGrad = assets.get(PLIST_STAGE, "pandora_alert@2x.png");
        glowCloud = assets.get(PLIST_CLOUD, "Cloud_white_01.png");
        star = assets.get(PLIST_STAR, "bomb_star_1.png");
        for (int i = 0; i < COLORS; i++) {
            birds[i] = assets.get(PLIST_CHAR, String.format(Locale.ROOT, "box%02d_normal_00@2x.png", i));
        }
        for (int i = 0; i < 6; i++) {
            letterTiles[i] = assets.get(PLIST_LETTER, "pandora_itembox_" + i + "@2x.png");
        }
        for (int i = 0; i < 10; i++) {
            timerFont[i] = assets.get(PLIST_SCORE, "stage_score_" + i + "@2x.png");
        }
        for (int i = 0; i < 3; i++) {
            stars[i] = assets.get(PLIST_STAR, "bomb_star_" + (i + 1) + ".png");
        }
        for (int i = 0; i < 12; i++) {
            firebirds[i] = assets.get(PLIST_FIREBIRD, String.format(Locale.ROOT, "firebird_%03d.png", i));
        }
        for (int i = 0; i < 19; i++) {
            bombFx[i] = assets.get(PLIST_BOMB_FX, String.format(Locale.ROOT, "bomb_%03d.png", i + 1));
        }
        for (int i = 0; i < 24; i++) {
            holeFx[i] = assets.get(PLIST_HOLE_FX, String.format(Locale.ROOT, "Blackhole_%03d.png", i));
        }
        String[] itemPlists = {PLIST_ITEM_BOMB, PLIST_ITEM_FIRE, PLIST_ITEM_LIGHT, PLIST_ITEM_HOLE};
        String[] itemPrefix = {"itemBomb_", "itemFirebird_", "itemLightning_", "itemBlackhole_"};
        for (int kind = 0; kind < 4; kind++) {
            for (int i = 0; i < 12; i++) {
                powerFrames[kind][i] = assets.get(itemPlists[kind],
                        String.format(Locale.ROOT, "%s%03d.png", itemPrefix[kind], i));
            }
        }
    }

    private void reset() {
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) grid[x][y] = null;
        }
        riseTimer = 0f;
        classicLevel = 1;
        levelCleared = 0;
        dropTimer = 0f;
        refillTimer = 0f;
        refillRows = 0;
        previewReady = false;
        previewColors = new int[columns];
        score = 0;
        popBirds = 0;
        maxCombo = 0;
        collection = new CollectionProgress();
        objective = new ModeObjective(mode);
        runId = store.nextRun();
        result = null;
        saving = null;
        timeLeft = mode.seconds;
        elapsed = 0;
        closing = false;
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
        mBeams.clear();
        pendingPowers.clear();
        phase = PH_IDLE;
        phaseT = 0f;
        matchPending = false;
        matchGrace = 0f;
        matchPendingTotal = 0f;
        pendingMatch = new boolean[columns][rows];
        chain = 0;
        swapPhase = 0;
        swapT = 0f;
        pendingSrc = pendingTgt = -1;
        pendingBird = null;
        held = null;
        comboDeadline = 0f;
        idleTime = 0f;
        hintMove = null;
        hintTimer = 0f;
        hoverX = -1;
        hoverY = -1;
        recovery = new DeadlockRecovery();
        naturalRises = 0;
        shuffleT = -1f;
        shuffleChanged = false;
        shuffleFlash = 0f;
        Audio.setPaused(false);
        Audio.bgm(classic ? "Sounds/BGM/Play_bgm_long.mp3"
                : challenge ? "Sounds/BGM/Main_bgm.mp3" : "Sounds/BGM/pandora_bgm.mp3");
        int letter = mode == GameMode.PANDORA
                ? LETTER_BASE + collection.nextMissing(rnd) : BoardRules.EMPTY;
        int[][] opening = BoardRules.opening(columns, rows, letter, rnd);
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (opening[x][y] != BoardRules.EMPTY) grid[x][y] = newBird(opening[x][y], x, y);
            }
        }
    }

    private Bird newBird(int val, int gx, int gy) {
        Bird b = new Bird(val, gx, gy, cellCx(gx), cellCy(gy));
        b.seed = visualRandom.nextFloat() * 6.2832f;
        return b;
    }

    @Override
    public void update(float dt, double activeSeconds) {
        if (state == PAUSED) return;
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
        for (int i = mBeams.size() - 1; i >= 0; i--) {
            BeamFx beam = mBeams.get(i);
            beam.t += dt;
            if (beam.t >= beam.dur) mBeams.remove(i);
        }
        if (comboShow > 0) comboShow = Math.max(0, comboShow - dt);
        if (state == OVER) overT += dt;
        if (state != PLAY) return;

        if (!closing) {
            if (classic) {
                elapsed += activeSeconds;
            } else {
                timeLeft = Math.max(0, timeLeft - activeSeconds);
                elapsed = mode.seconds - timeLeft;
                if (timeLeft == 0) beginClosing();
                else if (timeLeft <= 10 && !hurry) {
                    hurry = true;
                    Audio.sfx("pandora_alert.ogg");
                    if (!challenge) Audio.bgm("Sounds/BGM/Birzzle_HurryUp.mp3");
                }
            }
        }

        if (startBanner > 0) startBanner = Math.max(0, startBanner - dt);
        if (shakeT > 0) shakeT = Math.max(0f, shakeT - dt * 3.2f);

        updatePhase(dt);
        updateBirds(dt);
        updateShuffle(dt);
        if (matchPending && birdsSettled()) {
            matchGrace -= dt;
            matchPendingTotal += dt;
            if (matchGrace <= 0f || matchPendingTotal >= 3f) {
                // The bird in hand is not part of the group: it stays in hand while the board pops.
                startResolve();
            }
        }
        if (classic && state == PLAY && classicLevel >= 2 && !busy() && !matchPending) {
            dropTimer += dt;
            if (previewReady && dropTimer >= levelDrop()) {
                dropTimer = 0f;
                dropPreviewRow();
            }
        }
        if (classic && state == PLAY && !busy() && !matchPending) {
            if (refillRows <= 0 && birdCount() < REFILL_MIN) armRefill();
            if (refillRows > 0) {
                refillTimer += dt;
                if (refillTimer >= REFILL_STEP) {
                    refillTimer = 0f;
                    refillRows--;
                    riseRows(false);
                }
            } else {
                refillTimer = 0f;
            }
        }

        if (pendingSrc >= 0 && state == PLAY && !busy()) applyPendingThrow();

        boolean busy = busy();
        if (closing || objective.won()) {
            beginClosing();
            if (!busy) endGame();
            return;
        }

        if (hintTimer > 0) {
            hintTimer -= dt;
            if (hintTimer <= 0) {
                hintMove = null;
                idleTime = 0f;
            }
        }

        if (!busy) {
            if (recovery.due(dt) && repairBoard()) return;
            if (selX < 0 && !recovery.pending() && !recovery.waitingForRise()) {
                idleTime += dt;
                if (idleTime > 4.5f && hintMove == null) {
                    hintMove = findHintMove();
                    if (hintMove != null) hintTimer = 3f;
                    else if (challenge) schedulePlayabilityFix();
                }
            }
        }

        if (classic) {
            if (maxH() >= rows) {
                if (!topAlertPlayed) {
                    topAlertPlayed = true;
                    Audio.sfx("event_alert.ogg");
                }
                if (!dangerPending) {
                    dangerPending = true;
                    dangerTimer = 2.5f;
                    shakeT = 1f;
                }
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

        if (!classic) {
            float interval = riseInterval();
            if (!busy) {
                riseTimer += dt;
                if (riseTimer >= interval) {
                    riseTimer -= interval;
                    riseRows(false);
                }
            } else if (riseTimer > interval - 0.5f) {
                riseTimer = interval - 0.5f;
            }
        }
    }

    private boolean busy() {
        return phase != PH_IDLE || swapPhase != 0 || shuffleT >= 0;
    }

    private void beginClosing() {
        closing = true;
        cancelSelection();
        hintMove = null;
    }

    private float density() {
        return totalBirds() / (float) (columns * rows);
    }

    private int totalBirds() {
        int n = 0;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) if (grid[x][y] != null) n++;
        }
        return n;
    }

    private float riseInterval() {
        return challenge ? 9f : 15f;
    }

    private void updatePhase(float dt) {
        if (phase == PH_CLEAR) {
            phaseT += dt;
            float step = dt / CLEAR_DUR;
            for (int x = 0; x < columns; x++) {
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
                if (objective.won()) finishResolve();
                else stepResolve();
            }
        }
    }

    private void updateBirds(float dt) {
        float remain = dt;
        int guard = 0;
        while (remain > 0.0001f && guard++ < 10) {
            float h = Math.min(remain, 1f / 120f);
            remain -= h;
            for (int x = 0; x < columns; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird b = grid[x][y];
                    if (b == null) continue;
                    if (dragging && b == held) continue;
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
            for (int x = 0; x < columns; x++) {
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
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Bird b = grid[x][y];
                if (b == null) continue;
                if (Math.abs(b.y - cellCy(b.gy)) > 1.2f || Math.abs(b.vy) > 40f) return false;
            }
        }
        return true;
    }

    private void startResolve() {
        if (phase != PH_IDLE) return;
        matchPending = false;
        matchPendingTotal = 0f;
        if (pendingMatch != null) {
            for (int x = 0; x < columns; x++) {
                for (int y = 0; y < rows; y++) pendingMatch[x][y] = false;
            }
        }
        if (mTime > comboDeadline) chain = 0;
        stepResolve();
    }

    /**
     * A match the board made by itself (a rising row, the upper row, a refill) explodes right away:
     * the original gives the 0.85 s hesitation to the player's own throw, not to the board.
     */
    private void autoResolve() {
        if (phase == PH_IDLE) startResolve();
        else beginMatchGrace();
    }

    private void beginMatchGrace() {
        if (phase != PH_IDLE) return;
        List<List<BoardRules.Cell>> groups = BoardRules.matches(tiles());
        if (groups.isEmpty()) {
            cancelMatchGrace();
            return;
        }
        if (pendingMatch == null) pendingMatch = new boolean[columns][rows];
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) pendingMatch[x][y] = false;
        }
        for (List<BoardRules.Cell> group : groups) {
            for (BoardRules.Cell cell : group) pendingMatch[cell.x()][cell.y()] = true;
        }
        if (!matchPending) {
            matchPending = true;
            matchPendingTotal = 0f;
            Audio.sfx("Bird_vibration.ogg");
        }
        matchGrace = 0.85f;
    }

    private void cancelMatchGrace() {
        matchPending = false;
        matchGrace = 0f;
        matchPendingTotal = 0f;
        if (pendingMatch != null) {
            for (int x = 0; x < columns; x++) {
                for (int y = 0; y < rows; y++) pendingMatch[x][y] = false;
            }
        }
    }

    private void stepResolve() {
        List<List<BoardRules.Cell>> groups = BoardRules.matches(tiles());
        if (groups.isEmpty()) {
            finishResolve();
            return;
        }
        if (classic) levelCleared += groups.size();
        boolean[][] remove = new boolean[columns][rows];
        pendingPowers.clear();
        ArrayDeque<BoardRules.Cell> trigger = new ArrayDeque<>();
        HashSet<BoardRules.Cell> fired = new HashSet<>();
        for (List<BoardRules.Cell> group : groups) {
            for (BoardRules.Cell cell : group) {
                remove[cell.x()][cell.y()] = true;
                if (colorAt(cell.x(), cell.y()) >= POWER_BASE) trigger.add(cell);
            }
            if (group.size() >= 4) {
                boolean hasPower = false;
                int color = -1;
                for (BoardRules.Cell cell : group) {
                    int tile = colorAt(cell.x(), cell.y());
                    if (tile >= POWER_BASE) hasPower = true;
                    else if (color < 0) color = tile;
                }
                if (!hasPower && color >= 0) {
                    pendingPowers.add(new PowerSpawn(group.get(0),
                            BoardRules.Power.tileFor(color, group.size())));
                }
            }
        }
        while (!trigger.isEmpty()) {
            BoardRules.Cell cell = trigger.poll();
            int tile = colorAt(cell.x(), cell.y());
            if (tile < POWER_BASE || !fired.add(cell)) continue;
            BoardRules.Power kind = BoardRules.Power.of(tile);
            boolean[][] blast = BoardRules.blast(tiles(), cell);
            for (int x = 0; x < columns; x++) {
                for (int y = 0; y < rows; y++) {
                    if (!blast[x][y]) continue;
                    remove[x][y] = true;
                    if (colorAt(x, y) >= POWER_BASE) trigger.add(new BoardRules.Cell(x, y));
                }
            }
            spawnPowerFx(kind, cell);
        }
        int count = 0;
        float popX = 0, popY = 0;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                count++;
                popX += cellCx(x);
                popY += cellCy(y);
            }
        }
        if (count == 0) {
            finishResolve();
            return;
        }
        ArrayList<BoardRules.Cell> adjacentTiles = new ArrayList<>();
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                int tile = colorAt(x, y);
                if ((isLetter(tile) || tile == BoardRules.BRAMBLE) && adjacentTo(remove, x, y)) {
                    adjacentTiles.add(new BoardRules.Cell(x, y));
                }
            }
        }
        for (BoardRules.Cell cell : adjacentTiles) remove[cell.x()][cell.y()] = true;
        chain++;
        maxCombo = Math.max(maxCombo, chain);
        int gained = count * (challenge ? 10 : 100) * Math.min(10, Math.max(1, chain));
        score += gained;
        mPopups.add(new Popup(popX / count, popY / count, gained));
        markClear(remove);
    }

    private void spawnPowerFx(BoardRules.Power kind, BoardRules.Cell cell) {
        float cx = cellCx(cell.x()), cy = cellCy(cell.y());
        switch (kind) {
            case EMBER -> {
                if (bombFx[0] != null) mSpecials.add(new SpecialFx(bombFx, cx, cy, 0.45f, 1.5f, true));
                Audio.sfx("item_lighting.ogg");
            }
            case SWEEP -> {
                for (int y = cell.y(); y < rows; y++) {
                    mSpecials.add(new SpecialFx(firebirds, cellCx(cell.x()), cellCy(y),
                            0.26f, 1.05f, true, (y - cell.y()) * 0.045f));
                }
                if (bombFx[0] != null) {
                    mSpecials.add(new SpecialFx(bombFx, cellCx(cell.x()), cellCy(rows - 1),
                            0.5f, 2.1f, true, (rows - cell.y()) * 0.045f));
                }
                Audio.sfx("item_firebomb.ogg");
            }
            case PRISM -> {
                mBeams.add(new BeamFx(false, 320f, cy, 0.30f));
                mBeams.add(new BeamFx(true, cx, 480f, 0.30f));
                Audio.sfx("item_lighting.ogg");
            }
            case VORTEX -> {
                if (holeFx[0] != null) mSpecials.add(new SpecialFx(holeFx, cx, cy, 0.7f, 2.4f, true));
                Audio.sfx("event_rouletteChange.ogg");
            }
        }
    }

    private void markClear(boolean[][] remove) {
        if (held != null && selX >= 0 && remove[selX][selY]) cancelSelection();
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Bird bird = grid[x][y];
                if (!remove[x][y] || bird == null) continue;
                if (isLetter(bird.val)) {
                    if (collection.collect(bird.val - LETTER_BASE)) {
                        score += 1000;
                        mPopups.add(new Popup(cellCx(x), cellCy(y), 1000));
                        Audio.sfx("pandora_box_remove.ogg");
                    }
                } else {
                    popBirds++;
                }
                objective.clear(x, y, bird.val);
                bird.dying = true;
                bird.dieT = 0;
            }
        }
        spawnClearFx(remove);
        phase = PH_CLEAR;
        phaseT = 0;
        Audio.sfx("Bird_remove.ogg");
        Audio.haptic(14);
    }

    private boolean isLetter(int tile) {
        return tile >= LETTER_BASE && tile < POWER_BASE;
    }

    private void applyClear() {
        for (PowerSpawn spawn : pendingPowers) {
            Bird bird = grid[spawn.cell.x()][spawn.cell.y()];
            bird.val = spawn.tile;
            bird.dying = false;
            bird.pop = 1;
            if (!challenge && BoardRules.Power.of(spawn.tile) == BoardRules.Power.EMBER) {
                mSpecials.add(new SpecialFx(firebirds, bird.x, bird.y, 0.55f, 1.2f, true));
            }
        }
        if (!pendingPowers.isEmpty()) Audio.sfx("Bird_vibration.ogg");
        pendingPowers.clear();
        for (int x = 0; x < columns; x++) {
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
        objective.finishClear();
        resyncHeld();
    }

    /** A clear can shift or remove the cell under a held bird; follow it, or drop the hold. */
    private void resyncHeld() {
        if (held == null) return;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (grid[x][y] == held) {
                    selX = x;
                    selY = y;
                    return;
                }
            }
        }
        cancelSelection();
    }

    private void finishResolve() {
        phase = PH_IDLE;
        phaseT = 0f;
        if (chain >= 2) {
            comboVal = chain;
            comboShow = 1.8f;
            shakeT = 1f;
            Audio.sfx("pandora_up.ogg");
            for (int i = 0; i < 12; i++) {
                Region st = stars[visualRandom.nextInt(stars.length)];
                if (st == null) continue;
                mParticles.add(new Particle(st, 320 + (visualRandom.nextFloat() - 0.5f) * 300f,
                        420 + (visualRandom.nextFloat() - 0.5f) * 180f,
                        (visualRandom.nextFloat() - 0.5f) * 260f, -110f - visualRandom.nextFloat() * 180f,
                        0.45f + visualRandom.nextFloat() * 0.3f, 0.35f, 1f, 1f, 0.92f, 0.45f, true));
            }
        }
        comboDeadline = mTime + 2.5f;
        if (classic && !closing && state == PLAY) {
            while (levelCleared >= levelNeed()) {
                levelCleared -= levelNeed();
                classicLevel++;
                dropTimer = 0f;
                Audio.sfx("pandora_up.ogg");
                preparePreviewRow();
            }
            if (hasMatch()) autoResolve();
            return;
        }
        if (!closing && !objective.won()) {
            if (challenge) schedulePlayabilityFix();
            if (!classic && density() < 0.30f) {
                riseTimer = Math.max(riseTimer, riseInterval() - 0.45f);
            }
        }
    }

    private boolean adjacentTo(boolean[][] remove, int x, int y) {
        if (x > 0 && remove[x - 1][y]) return true;
        if (x < columns - 1 && remove[x + 1][y]) return true;
        if (y > 0 && remove[x][y - 1]) return true;
        if (y < rows - 1 && remove[x][y + 1]) return true;
        return false;
    }

    private void spawnClearFx(boolean[][] remove) {
        Region pixel = assets.white();
        int rays = 8;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                float turn = visualRandom.nextFloat() * 0.4f;
                for (int ray = 0; ray < rays; ray++) {
                    double angle = turn + ray * Math.PI * 2 / rays;
                    float speed = ray % 2 == 0 ? 255 : 155;
                    mParticles.add(new Particle(pixel, cellCx(x), cellCy(y),
                            (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed,
                            0.23f, ray % 2 == 0 ? 8 : 5, 1, 1, 1, 1, true));
                }
            }
        }
    }

    private void powerBlast(int cx, int cy) {
        boolean[][] remove = BoardRules.blast(tiles(), new BoardRules.Cell(cx, cy));
        int count = 0;
        for (boolean[] column : remove) {
            for (boolean target : column) if (target) count++;
        }
        int blastScore = count * (challenge ? 20 : 200);
        score += blastScore;
        mPopups.add(new Popup(cellCx(cx), cellCy(cy), blastScore));
        if (!challenge && BoardRules.Power.of(colorAt(cx, cy)) == BoardRules.Power.EMBER) {
            mSpecials.add(new SpecialFx(firebirds, cellCx(cx), cellCy(cy), 0.55f, 1.5f, true));
        }
        chain = 0;
        markClear(remove);
        shakeT = 1f;
        Audio.sfx("item_lighting.ogg");
    }

    private void riseRows(boolean repair) {
        if (dangerPending) return;
        if (classic && maxH() >= rows) {
            dangerPending = true;
            dangerTimer = 2.5f;
            shakeT = 1f;
            Audio.sfx("event_alert.ogg");
            return;
        }
        int specialColumn = -1;
        int special = BoardRules.EMPTY;
        if (!repair) naturalRises++;
        if (!repair && mode == GameMode.PANDORA && !hasTile(LETTER_BASE, POWER_BASE)) {
            special = LETTER_BASE + collection.nextMissing(rnd);
        } else if (!repair && mode == GameMode.CANOPY && naturalRises % 3 == 0
                && !hasTile(BoardRules.BRAMBLE, BoardRules.BRAMBLE + 1)) {
            special = BoardRules.BRAMBLE;
        }
        if (special != BoardRules.EMPTY) {
            int start = rnd.nextInt(columns);
            for (int i = 0; i < columns; i++) {
                int column = (start + i) % columns;
                if (colHeight(column) >= rows) continue;
                specialColumn = column;
                break;
            }
        }
        boolean moved = false;
        for (int x = 0; x < columns; x++) {
            int h = colHeight(x);
            if (h >= rows) continue;
            for (int y = rows - h - 1; y < rows - 1; y++) {
                grid[x][y] = grid[x][y + 1];
                if (grid[x][y] != null) grid[x][y].gy = y;
            }
            int value = x == specialColumn ? special : rnd.nextInt(COLORS);
            Bird nb = newBird(value, x, rows - 1);
            nb.y = cellCy(rows - 1) + cellH * 1.25f;
            nb.vy = -120f;
            grid[x][rows - 1] = nb;
            moved = true;
        }
        if (moved) {
            // A row sliding in under the finger must not drop the bird in hand; just re-anchor it.
            resyncHeld();
            hintMove = null;
            idleTime = 0;
            hintTimer = 0;
            recovery.rowAdded();
            shakeT = Math.max(shakeT, 0.35f);
            Audio.sfx("Bird_add.ogg");
            if (!classic && density() < 0.34f) {
                riseTimer = Math.max(riseTimer, riseInterval() - 1.1f);
            }
            if (hasMatch()) autoResolve();
            else if (challenge) schedulePlayabilityFix();
        } else {
            schedulePlayabilityFix();
        }
    }

    /**
     * Books the rows a sparse board is missing. The original lifts the pile from underneath, one or
     * two rows at a time; the count only decides <em>whether</em> to refill, never that birds
     * should trickle in one by one. Rows that would not fit under the tallest column are dropped,
     * so a tall stack is never shoved into the ceiling by a top-up.
     */
    private void armRefill() {
        int headroom = rows - 1 - maxH();
        if (headroom <= 0) return;
        refillTimer = REFILL_STEP;
        refillRows = Math.min(1 + rnd.nextInt(2), headroom);
    }

    private boolean hasTile(int min, int max) {
        for (Bird[] column : grid) {
            for (Bird bird : column) if (bird != null && bird.val >= min && bird.val < max) return true;
        }
        return false;
    }

    @Override
    public void draw(Gfx g) {
        if (challenge) GameplayUi.challengeBoard(g, assets.ui(), mode, objective, gridLeft, gridBottom, columns, cellW);
        if (bg != null) g.draw(bg, 0, 0, 640, 960, 1f);
        if (board != null) g.draw(board, boardX, boardY, boardW, boardH, 1f);
        if (classic && grass != null) g.draw(grass, 0, 912, 640, 88, 1f);
        if (classic && bg != null) {
            topStrip.texture = bg.texture;
            topStrip.u0 = 0f;
            topStrip.v0 = 0f;
            topStrip.u1 = 1f;
            topStrip.v1 = 170f / 960f;
            topStrip.ow = 640;
            topStrip.oh = 170;
            g.draw(topStrip, 0, 0, 640, 170, 1f);
        }
        if (classic && previewReady && previewColors != null) {
            for (int x = 0; x < columns; x++) {
                Region r = x < previewColors.length ? birds[previewColors[x]] : null;
                if (r == null) continue;
                float bob = (float) Math.sin(mTime * 2.4f + x * 0.7f) * 2f;
                g.drawCentered2(r, cellCx(x), PREVIEW_Y + bob, birdScale, birdScale, 1f);
            }
        }

        float shX = shakeT > 0 ? (float) Math.sin(mTime * 54f) * 5.5f * shakeT : 0f;
        float shY = shakeT > 0 ? (float) Math.cos(mTime * 47f) * 4f * shakeT : 0f;
        float shScale = shuffleScale();

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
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
                boolean hint = hintMove != null && (at(hintMove.from(), x, y) || at(hintMove.to(), x, y));
                if (hint) {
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
                float matchPulse = 0f;
                if (matchPending && pendingMatch != null && pendingMatch[x][y]) {
                    matchPulse = (float) Math.sin(mTime * 42f + x * 1.7f + y * 2.3f);
                    cx += matchPulse * 3.0f;
                    cy += (float) Math.cos(mTime * 37f + x * 2.1f + y * 1.3f) * 2.2f;
                    sc *= 1.04f + 0.04f * matchPulse;
                }
                drawBirdValue(g, b, cx + dx, cy + dy, sc, sc, 1f);
                if (matchPulse != 0f) {
                    drawWhiteFlash(g, b, cx + dx, cy + dy, sc, 0.22f + 0.10f * Math.abs(matchPulse));
                }
                if (hint) {
                    if (challenge) assets.ui().block(g, cx - 21, cy - 34, 42, 4, 0xffffff, 0.8f);
                    float hp = 0.5f + 0.5f * (float) Math.sin(mTime * 8f);
                    drawWhiteFlash(g, b, cx + dx, cy + dy, sc, 0.18f + 0.22f * hp);
                }
                if (b.flash > 0) drawWhiteFlash(g, b, cx + dx, cy + dy, sc, b.flash * 0.75f);
            }
        }

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                Bird b = grid[x][y];
                if (b == null || !b.dying) continue;
                drawDying(g, b, b.x + shX, b.y + shY);
            }
        }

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

        if (selX >= 0 && hoverX >= 0 && hoverY >= 0 && hoverY < rows && glowCloud != null) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 10f);
            g.setAdditive(true);
            float gs = 1.55f + 0.12f * pulse;
            g.drawCentered2(glowCloud, cellCx(hoverX), cellCy(hoverY), gs, gs, 0.42f + 0.18f * pulse);
            g.setAdditive(false);
        }
        if (hintMove != null && glowCloud != null) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 8f);
            int hx = hintMove.to().x(), hy = hintMove.to().y();
            g.setAdditive(true);
            g.drawCentered2(glowCloud, cellCx(hx), cellCy(hy), 1.9f, 1.9f, 0.30f + 0.20f * pulse);
            g.setAdditive(false);
        }

        if (shuffleFlash > 0f) {
            g.setAdditive(true);
            g.drawTint(assets.white(), 0, 0, 640, 960, 0.26f * shuffleFlash, 1f, 1f, 1f);
            g.setAdditive(false);
        }

        drawParticles(g);
        drawSpecials(g);
        drawBeams(g);

        if (classic) drawClassicHud(g);
        else if (challenge) GameplayUi.challengeHud(g, assets.ui(), mode, objective,
                Ui.accent(store.current().theme()), timeLeft, score, closing);
        else drawPandoraHud(g);

        if (comboShow > 0 && comboVal >= 2) {
            float a = Math.min(1f, comboShow * 2f);
            if (challenge) {
                assets.ui().centered(g, "Chain x" + comboVal, 320, 231, 25, Ui.PAPER);
            } else {
                String number = Integer.toString(comboVal);
                float digitW = measure(comboFont, number, 0.62f);
                float wordW = 224f;
                float x0 = 320f - (digitW + wordW - 10f) / 2f;
                Region img = comboVal - 1 < comboText.length ? comboText[comboVal - 1] : null;
                if (img != null) g.draw(img, x0 + digitW - 6f, 300, wordW, 50, a);
                drawNumberLeft(g, comboFont, number, x0, 294, 0.62f, a);
            }
        }
        if (mode == GameMode.PANDORA && startBanner > 0) {
            float a = Math.min(1f, startBanner * 1.4f);
            Region start = assets.get(PLIST_STAGE, "pandora_start@2x.png");
            if (start != null) g.drawCentered(start, 320, 360, 1.0f, a);
        }

        drawPopups(g);
        if (!challenge) drawDanger(g);

        if (state == PAUSED) {
            g.drawTint(assets.white(), 0, 0, 640, 960, 0.35f, 0f, 0f, 0f);
            if (pausePanel != null) {
                g.draw(pausePanel, 0, 248, 640, 463, 1f);
                Region snd = store.current().effects() ? pauseSoundOn : pauseSoundOff;
                if (snd != null) g.drawCentered(snd, 68, 462, 1.25f, 1f);
            } else {
                GameplayUi.pause(g, assets.ui(), Ui.accent(store.current().theme()));
            }
        } else if (state == OVER) {
            drawResult(g);
        }
    }

    private boolean at(BoardRules.Cell cell, int x, int y) {
        return cell.x() == x && cell.y() == y;
    }

    private void drawBirdValue(Gfx g, Bird b, float cx, float cy, float sx, float sy, float alpha) {
        float v = Math.abs(b.vy);
        float stretch = Math.min(0.09f, v / 9000f);
        sx *= 1f - stretch * 0.45f;
        sy *= 1f + stretch;
        int val = b.val;
        if (challenge) {
            GameplayUi.token(g, assets.ui(), val, cx, cy, (sx + sy) * 0.5f, alpha);
        } else if (val >= POWER_BASE) {
            int kind = BoardRules.Power.of(val).ordinal();
            int color = (val - POWER_BASE) % COLORS;
            drawPowerBird(g, kind, color, cx, cy, (sx + sy) * 0.5f, alpha);
        } else if (val >= LETTER_BASE) {
            Region r = letterTiles[Math.min(letterTiles.length - 1, val - LETTER_BASE)];
            g.drawCentered2(r, cx, cy, 1.05f * sx, 1.05f * sy, alpha);
        } else if (val >= 0 && val < birds.length) {
            g.drawCentered2(birds[val], cx, cy, birdScale * sx, birdScale * sy, alpha);
        }
    }

    private void drawWhiteFlash(Gfx g, Bird b, float cx, float cy, float sc, float amount) {
        int val = b.val;
        if (val < 0 || val >= birds.length || birds[val] == null) return;
        float w = birds[val].ow * birdScale * sc;
        float h = birds[val].oh * birdScale * sc;
        g.setAdditive(true);
        g.drawTint(birds[val], cx - w / 2f, cy - h / 2f, w, h, amount, 1f, 1f, 1f);
        g.setAdditive(false);
    }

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

        drawBirdValue(g, b, px, py, s, s, a);
        if (k < 0.55f) drawWhiteFlash(g, b, px, py, s, (1f - k / 0.55f) * 0.85f);
    }

    private void drawPowerBird(Gfx g, int kind, int color, float cx, float cy, float scale, float alpha) {
        Region[] frames = powerFrames[Math.min(3, Math.max(0, kind))];
        int idx = (int) (mTime * 12f) % frames.length;
        Region aura = frames[idx];
        if (aura != null) {
            g.setAdditive(true);
            g.drawCentered2(aura, cx, cy, scale * 0.82f, scale * 0.82f, 0.95f * alpha);
            g.setAdditive(false);
        }
        Region bird = birds[color];
        if (bird != null) g.drawCentered2(bird, cx, cy, birdScale * scale, birdScale * scale, alpha);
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
            if (fx.frames == null || fx.frames.length == 0 || fx.t < 0) continue;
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

    private void drawBeams(Gfx g) {
        for (BeamFx beam : mBeams) {
            float a = Math.max(0f, 1f - beam.t / beam.dur);
            if (a <= 0f) continue;
            g.setAdditive(true);
            if (beam.vertical) {
                g.drawTint(assets.white(), beam.x - 22, 0, 44, 960, a * 0.55f, 1f, 1f, 1f);
            } else {
                g.drawTint(assets.white(), 0, beam.y - 16, 640, 32, a * 0.55f, 1f, 1f, 1f);
            }
            g.setAdditive(false);
        }
    }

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
            if (challenge) assets.ui().centered(g, "+" + str, p.x, py, 28 * s, Ui.PAPER);
            else {
                drawNumberLeft(g, timerFont, str, px, py, s * 1.14f, a * 0.55f);
                drawNumberLeftTint(g, timerFont, str, px, py, s, a, 1f, 0.42f, 0.80f);
            }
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

    private void drawPandoraHud(Gfx g) {
        if (menubar != null) g.draw(menubar, 0, 0, 640, 144, 1f);
        if (gaugeWhite != null) g.draw(gaugeWhite, 200, 862, 232, 46, 1f);
        if (bottom != null) g.draw(bottom, 0, 760, 640, 200, 1f);

        float t = (float) (timeLeft / mode.seconds);
        float badgeCx = 80f + 466f * t;
        drawGaugeFill(g, badgeCx);
        if (badge != null) g.drawCentered(badge, badgeCx, 170, 1f, 1f);
        drawClock(g, badgeCx, 168);

        drawScore(g);
        drawLevel(g);
        Ui ui = assets.ui();
        ui.block(g, 151, 907, 338, 46, 0x253343, 0.92f);
        for (int slot = 0; slot < CollectionProgress.SLOTS; slot++) {
            float center = 186 + 54 * slot;
            if (collection.has(slot)) ui.block(g, center - 20, 911, 40, 37, Ui.accent(store.current().theme()), 1);
            g.drawCentered(letterTiles[slot], center, 930, 0.34f, collection.has(slot) ? 1 : 0.34f);
        }
    }

    private void drawClassicHud(Gfx g) {
        drawTreeGauge(g);
        if (levelLabel != null) g.draw(levelLabel, 504, 16, 64, 20, 1f);
        int level = classicLevel();
        Region lr = menuLevelFont[Math.min(9, level)];
        if (lr != null) {
            g.draw(lr, 580, 14, lr.ow * 1.0f, lr.oh * 1.0f, 1f);
        }
        drawNumberRight(g, menuScoreFont, Integer.toString(score), 584, 46, 1.05f, 1f);
    }

    private int classicLevel() {
        return classicLevel;
    }

    private int levelNeed() {
        if (classicLevel >= 10) return 120;
        return LEVEL_NEED[Math.min(LEVEL_NEED.length - 1, Math.max(0, classicLevel - 1))];
    }

    private float levelDrop() {
        if (classicLevel >= 10) return 1.7f;
        return LEVEL_DROP[Math.min(LEVEL_DROP.length - 1, Math.max(0, classicLevel - 1))];
    }

    private void preparePreviewRow() {
        if (previewReady || classicLevel < 2) return;
        if (previewColors == null) previewColors = new int[columns];
        for (int x = 0; x < columns; x++) previewColors[x] = rnd.nextInt(COLORS);
        previewReady = true;
    }

    private void dropPreviewRow() {
        if (!previewReady || state != PLAY) return;
        for (int x = 0; x < columns; x++) {
            if (colHeight(x) >= rows) {
                endGame();
                return;
            }
        }
        for (int x = 0; x < columns; x++) {
            int landing = rows - 1 - colHeight(x);
            Bird bird = newBird(previewColors[x], x, landing);
            bird.y = PREVIEW_Y;
            bird.vy = 0f;
            grid[x][landing] = bird;
        }
        previewReady = false;
        shakeT = Math.max(shakeT, 0.35f);
        Audio.sfx("Bird_add.ogg");
        idleTime = 0;
        hintMove = null;
        if (hasMatch()) autoResolve();
        preparePreviewRow();
    }

    private void drawTreeGauge(Gfx g) {
        if (gaugeBar == null) return;
        float x = 62f, y = 190f, fullW = 520f, h = 22f;
        float f = Math.min(1f, levelCleared / (float) levelNeed());
        if (f < 0.08f) f = 0.08f;
        float w = fullW * f;
        Region part = gaugePart;
        part.texture = gaugeBar.texture;
        part.u0 = gaugeBar.u0;
        part.v0 = gaugeBar.v0;
        part.u1 = gaugeBar.u0 + (gaugeBar.u1 - gaugeBar.u0) * f;
        part.v1 = gaugeBar.v1;
        part.ow = (int) w;
        part.oh = gaugeBar.oh;
        g.draw(part, x, y, w, h, 1f);
        if (gaugeHead != null) g.drawCentered(gaugeHead, x + w, y + h / 2f, 1f, 1f);
        if (dangerPending && gaugeAlert != null) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 8f);
            g.draw(gaugeAlert, 15, 145, 610, 117, 0.55f + 0.40f * pulse);
        }
    }

    private void drawGaugeFill(Gfx g, float badgeCx) {
        if (gauge == null) return;
        float fullX = 70f, fullW = 500f;
        float fillW = Math.max(0f, Math.min(fullW, badgeCx - fullX));
        if (fillW < 2f) return;
        Region r = gaugeFillPart;
        r.texture = gauge.texture;
        r.u0 = gauge.u0;
        r.v0 = gauge.v0;
        r.u1 = gauge.u0 + (gauge.u1 - gauge.u0) * (fillW / fullW);
        r.v1 = gauge.v1;
        r.ow = (int) fillW;
        r.oh = gauge.oh;
        g.draw(r, fullX, 164, fillW, 28, 1f);
    }

    private void drawDanger(Gfx g) {
        int h = maxH();
        boolean topRow = h >= rows - 1;
        if (!topRow && !dangerPending) {
            if (!classic && timeLeft <= 10f) drawLowTime(g);
            return;
        }
        float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * (dangerPending ? 15f : 7f));
        float topY = gridBottom - rows * cellH;
        Region grad = alertGrad;
        if (grad != null) {
            float a = dangerPending ? 0.55f + 0.35f * pulse : 0.20f + 0.22f * pulse;
            g.draw(grad, -20, topY - 12, 680, 96, a);
            if (dangerPending) {
                g.draw(grad, -20, gridBottom - 40, 680, 100, a * 0.85f);
            }
        }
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
        return gridLeft + x * cellW + cellW / 2f;
    }

    private float cellCy(int y) {
        return gridBottom - (rows - 1 - y) * cellH - cellH / 2f;
    }

    private void drawScore(Gfx g) {
        drawNumberRight(g, menuScoreFont, Integer.toString(score), 604, 18, 1.15f, 1f);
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
        String digits = Integer.toString(collection.level());
        float width = measure(levelFont, digits, 0.8f);
        drawNumberLeftTint(g, levelFont, digits, 358 - width / 2, 868, 0.8f, 1f, tr, tg, tb);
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

    private void drawNumberRight(Gfx g, Region[] font, String s, float rightX, float topY,
                                 float scale, float alpha) {
        float w = measure(font, s, scale);
        drawNumberLeft(g, font, s, rightX - w, topY, scale, alpha);
    }

    private void drawResult(Gfx g) {
        if (classicGameOver != null) {
            float fade = Math.min(1f, Math.max(0f, (overT - 0.4f) / 0.3f));
            g.drawTint(assets.white(), 0, 0, 640, 960, 0.5f * fade, 0f, 0f, 0f);
            g.draw(classicGameOver, 68, 150, 503, 660, fade);
            drawNumberRight(g, timerFont, Integer.toString(result.level()), 520, 270, 0.62f, fade);
            int seconds = result.seconds() % 60;
            String time = result.seconds() / 60 + ":" + (seconds < 10 ? "0" : "") + seconds;
            drawNumberRight(g, timerFont, time, 524, 328, 0.62f, fade);
            drawNumberRight(g, timerFont, Integer.toString(result.removed()), 524, 386, 0.62f, fade);
            String points = Integer.toString(result.score());
            drawNumberLeft(g, scoreFont, points, 320 - measure(scoreFont, points, 1.05f) / 2f,
                    520, 1.05f, fade);
            if (overT >= 0.8f && !saving.getNow(false)) {
                String status = saving.isDone() ? "Save failed. Tap Restart to retry." : "Saving result...";
                assets.ui().centered(g, status, 320, 620, 20, Ui.PAPER);
            }
        } else if (timeUp != null && overT < 0.8f) {
            float alpha = Math.min(1f, Math.min(overT / 0.14f, (0.8f - overT) / 0.18f));
            g.drawCentered(timeUp, 320, 400, 1f + 0.1f * Math.min(1f, overT / 0.22f), alpha);
        } else {
            GameplayUi.result(g, assets.ui(), result, store.current(), overT, saving.isDone(), saving.getNow(false));
        }
    }

    @Override
    Scene onBack() {
        if (state == OVER) return saving.isDone() ? new MenuScene() : this;
        if (closing) return this;
        setPaused(state == PLAY);
        return this;
    }

    private void setPaused(boolean paused) {
        if (paused) cancelSelection();
        Audio.setPaused(paused);
        state = paused ? PAUSED : PLAY;
    }

    @Override
    public Scene onTouch(int action, float x, float y) {
        if (action == MotionEvent.ACTION_CANCEL) {
            cancelSelection();
            tap(action, x, y);
            return null;
        }
        if (state == OVER) {
            if (overT < 0.8f || !saving.isDone()) return null;
            int button = classicGameOver != null
                    ? tap(action, x, y, CLASSIC_RESULT_QUIT, CLASSIC_RESULT_RESTART)
                    : tap(action, x, y, Ui.LEFT, Ui.RIGHT);
            if (button < 0) return null;
            Audio.sfx("buttonclick.ogg");
            if (button == 0) return new MenuScene();
            if (saving.getNow(false)) reset();
            else saving = store.settle(result);
            return null;
        }
        if (state == PAUSED) {
            int button = pausePanel != null
                    ? tap(action, x, y, LEGACY_RESUME, LEGACY_RESTART, LEGACY_QUIT)
                    : tap(action, x, y, GameplayUi.RESUME, GameplayUi.RESTART, GameplayUi.MENU);
            if (button < 0) return null;
            Audio.sfx("buttonclick.ogg");
            if (button == 2) return new MenuScene();
            if (button == 1) reset();
            else setPaused(false);
            return null;
        }
        if (closing) return null;

        if (tap(action, x, y, GameplayUi.PAUSE) == 0) {
            Audio.sfx("pausebuttonclick.ogg");
            setPaused(true);
            return null;
        }

        int gx = cellX(x), gy = cellY(y);
        if (action == MotionEvent.ACTION_DOWN) {
            cancelSelection();
            if (!valid(gx, gy) || grid[gx][gy] == null) return null;
            Bird picked = grid[gx][gy];
            if (picked.dying) return null;
            if (BoardRules.colorOf(picked.val) < 0) return null;
            if (!pickable(gx, gy)) return null;
            idleTime = 0;
            hintMove = null;
            hintTimer = 0;
            selX = gx;
            selY = gy;
            held = picked;
            dragX = x;
            dragY = y;
            dragging = false;
        } else if (action == MotionEvent.ACTION_MOVE && selX >= 0) {
            dragX = x;
            dragY = y;
            dragging = Math.abs(x - cellCx(selX)) > 10 || Math.abs(y - cellCy(selY)) > 10;
            int tgt = cellX(x);
            if (canThrowTo(tgt)) {
                hoverX = tgt;
                hoverY = rows - 1 - colHeight(tgt);
            } else {
                hoverX = -1;
                hoverY = -1;
            }
        } else if (action == MotionEvent.ACTION_UP && selX >= 0) {
            int tgt = cellX(x);
            if (dragging && canThrowTo(tgt)) {
                if (busy()) {
                    pendingSrc = selX;
                    pendingTgt = tgt;
                    pendingBird = grid[selX][selY];
                    throwFromX = dragX;
                    throwFromY = dragY;
                    return null;
                }
                applyThrow(selX, selY, tgt, dragX, dragY);
            }
            cancelSelection();
        }
        return null;
    }

    private boolean pickable(int x, int y) {
        return BoardRules.canPick(boardView(), x, y);
    }

    /** Tiles as the player sees them: birds already flying out of a clear no longer block a grab. */
    private int[][] boardView() {
        return BoardRules.read(columns, rows, (x, y) -> {
            Bird bird = grid[x][y];
            return bird == null || bird.dying ? BoardRules.EMPTY : bird.val;
        });
    }

    private int topIndex(int x) {
        if (!valid(x, 0)) return -1;
        for (int y = 0; y < rows; y++) if (grid[x][y] != null) return y;
        return -1;
    }

    private boolean canThrowTo(int tgt) {
        if (!valid(tgt, 0) || tgt == selX) return false;
        return colHeight(tgt) < rows;
    }

    private void applyThrow(int src, int srcY, int tgt, float fromX, float fromY) {
        if (!valid(src, srcY) || !valid(tgt, 0) || tgt == src) return;
        Bird bird = grid[src][srcY];
        if (bird == null || bird.dying) return;
        int height = colHeight(tgt);
        if (height >= rows) return;
        int landing = rows - 1 - height;
        grid[src][srcY] = null;
        compactColumn(src);
        grid[tgt][landing] = bird;
        bird.gx = tgt;
        bird.gy = landing;
        // Start the flight where the finger let go, not back at the bird's old cell.
        bird.x = fromX;
        bird.y = fromY;
        bird.vx = 0f;
        bird.vy = -80f;
        Audio.sfx("Bird_add.ogg");
        StringBuilder dump = new StringBuilder();
        for (int y = 0; y < rows; y++) {
            Bird bb = grid[tgt][y];
            if (bb != null) dump.append(y).append(':').append(bb.val).append(' ');
        }
        Log.i("BirzzleMove", "throw " + src + " -> " + tgt + " h=" + height + " col=" + dump);
        if (hasMatch()) beginMatchGrace();
        else cancelMatchGrace();
    }

    private void applyPendingThrow() {
        if (pendingSrc < 0) return;
        cancelSelection();
        int src = pendingSrc, tgt = pendingTgt;
        Bird expected = pendingBird;
        pendingSrc = pendingTgt = -1;
        pendingBird = null;
        int y = -1;
        for (int i = 0; i < rows; i++) if (grid[src][i] == expected) { y = i; break; }
        if (y < 0) return;
        Bird bird = grid[src][y];
        if (bird == null || bird.dying) return;
        applyThrow(src, y, tgt, throwFromX, throwFromY);
    }

    private void cancelSelection() {
        selX = selY = hoverX = hoverY = -1;
        held = null;
        dragging = false;
    }

    private boolean valid(int x, int y) {
        return x >= 0 && x < columns && y >= 0 && y < rows;
    }

    private int cellX(float vx) {
        return (int) Math.floor((vx - gridLeft) / cellW);
    }

    private int cellY(float vy) {
        return (int) Math.floor((vy - (gridBottom - rows * cellH)) / cellH);
    }

    private void compactColumn(int x) {
        int write = rows - 1;
        for (int y = rows - 1; y >= 0; y--) {
            Bird bird = grid[x][y];
            if (bird == null) continue;
            if (y != write) {
                grid[x][write] = bird;
                grid[x][y] = null;
                bird.gy = write;
            }
            write--;
        }
        for (int y = write; y >= 0; y--) grid[x][y] = null;
    }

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
        for (int x = 0; x < columns; x++) {
            int h = colHeight(x);
            if (h > m) m = h;
        }
        return m;
    }

    private void schedulePlayabilityFix() {
        recovery.schedule(findHintMove() != null);
    }

    private boolean repairBoard() {
        switch (recovery.choose(findHintMove() != null, !dangerPending && maxH() <= rows - 2)) {
            case NONE -> { return false; }
            case RISE -> riseRows(true);
            case SHUFFLE -> {
                cancelSelection();
                shuffleT = 0;
                shuffleChanged = false;
                Audio.sfx("event_rouletteChange.ogg");
            }
        }
        return true;
    }

    private void updateShuffle(float dt) {
        if (shuffleT < 0) return;
        shuffleT += dt;
        if (!shuffleChanged && shuffleT >= 0.34f) {
            shuffleChanged = true;
            int[][] recolored = tiles();
            recovery.shuffled(BoardRules.recolor(recolored, rnd));
            for (int x = 0; x < columns; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird bird = grid[x][y];
                    if (bird == null) continue;
                    bird.val = recolored[x][y];
                    bird.flash = 1;
                }
            }
            shuffleFlash = 1f;
        }
        if (shuffleFlash > 0) shuffleFlash = Math.max(0f, shuffleFlash - dt * 5f);
        if (shuffleT >= 0.66f) {
            shuffleT = -1;
            idleTime = 0;
            if (recovery.waitingForRise()) riseTimer = Math.max(riseTimer, riseInterval() - 0.45f);
        }
    }

    private float shuffleScale() {
        if (shuffleT < 0) return 1f;
        if (shuffleT < 0.34f) {
            return 1f - 0.16f * (shuffleT / 0.34f);
        }
        float u = Math.min(1f, (shuffleT - 0.34f) / 0.28f);
        float e = 1f - (1f - u) * (1f - u);
        return 0.84f + 0.16f * e + 0.07f * (float) Math.sin(u * Math.PI);
    }

    private int[][] tiles() {
        return BoardRules.read(columns, rows, this::colorAt);
    }

    private BoardRules.Move findHintMove() {
        int[][] base = boardView();
        for (int sx = 0; sx < columns; sx++) {
            for (int sy = 0; sy < rows; sy++) {
                int value = base[sx][sy];
                if (BoardRules.colorOf(value) < 0) continue;
                if (!BoardRules.canPick(base, sx, sy)) continue;
                int[][] after = copy(base);
                for (int y = sy; y > 0; y--) after[sx][y] = after[sx][y - 1];
                after[sx][0] = BoardRules.EMPTY;
                for (int tx = 0; tx < columns; tx++) {
                    if (tx == sx) continue;
                    int height = 0;
                    for (int y = rows - 1; y >= 0 && after[tx][y] != BoardRules.EMPTY; y--) height++;
                    if (height >= rows) continue;
                    int landing = rows - 1 - height;
                    after[tx][landing] = value;
                    boolean match = !BoardRules.matches(after).isEmpty();
                    after[tx][landing] = BoardRules.EMPTY;
                    if (match) {
                        return new BoardRules.Move(new BoardRules.Cell(sx, sy),
                                new BoardRules.Cell(tx, landing));
                    }
                }
            }
        }
        return null;
    }

    private static int[][] copy(int[][] source) {
        int[][] result = new int[source.length][source[0].length];
        for (int x = 0; x < source.length; x++) result[x] = source[x].clone();
        return result;
    }

    private int birdCount() {
        int count = 0;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) if (grid[x][y] != null) count++;
        }
        return count;
    }

    private boolean hasMatch() {
        return !BoardRules.matches(tiles()).isEmpty();
    }

    private void endGame() {
        if (state == OVER) return;
        state = OVER;
        overT = 0f;
        cancelSelection();
        tap(MotionEvent.ACTION_CANCEL, 0, 0);
        int level = mode == GameMode.FROST ? objective.wave() : classic ? classicLevel() : collection.level();
        result = new RunResult(runId, mode, score, level, maxCombo, collection.collected(),
                collection.coins(), popBirds, (int) elapsed, objective.won());
        saving = store.settle(result);
        Audio.sfx("event_alert.ogg");
        Audio.setPaused(true);
    }
}
