package com.birzzle.remake;

import android.view.MotionEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
    private static final float DRAG_LIFT = 10f;
    private static final float BIRTH_GLOW_DURATION = 0.35f;
    private static final float FALL_DUR = 0.20f;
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
    private final PauseMenu pauseMenu = new PauseMenu();
    private Region levelLabel, gaugeBar, gaugeHead, gaugeAlert, grass, glowCloud, star, alertGrad;
    private final Region gaugePart = new Region();
    private final Region gaugeFillPart = new Region();
    private Region[] menuScoreFont = new Region[10];
    private final Region[] burnt = new Region[COLORS];
    private final Region[] smoke = new Region[4];
    private Region[] birds = new Region[COLORS];
    private Region[] letterTiles = new Region[6];
    private Region[] scoreFont = new Region[10];
    private Region[] timerFont = new Region[10];
    private Region[] levelFont = new Region[10];
    private Region[] comboFont = new Region[10];
    private Region[] comboText = new Region[8];
    private Region[] stars = new Region[3];
    private Region[] firebirds = new Region[12];
    private final Region[] bombFx = new Region[16];
    private Region[] holeFx = new Region[24];
    private final Region[][] powerFrames = new Region[4][12];

    private final Bird[][] grid;
    private final Random rnd;
    private final Random rowRandom = new Random(0);
    private long nextRowSeed;
    private final Random visualRandom = new Random();

    private static class Bird {
        int val;
        int gx, gy;
        float x, y;
        float vx, vy;
        float seed;
        boolean dying;
        int matchGeneration;
        Bird mergeTarget;
        float birthGlow;
        float impact;
        int targetColumn = -1, targetRow;
        float dieT;
        // A negative time means this bird has not been reached by the current wave.
        float clearAt = -1, burnAt = -1;
        float matchLag;
        boolean incoming;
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

    // Keep source identities in the logical board until natural cascades finish.
    private final ArrayList<Bird> queuedThrows = new ArrayList<>();
    private final int[] freeRow = new int[ClassicRules.WIDTH];
    private boolean waitingForCascade;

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
    private int matchGeneration;
    private int classicLevel;
    private int levelCleared;
    private float dropTimer;
    private float refillTimer;
    private int consecutiveRefills;
    private boolean previewReady;
    private int[] previewColors;
    private int incomingMask;
    private float previewDelay;
    private int retainedPreview;
    private static final float PREVIEW_SLIDE = 0.27f;
    private static final float PREVIEW_Y = 130f;
    private static final float REFILL_STEP = 0.24f;
    private int space;
    private int[][] scratch;
    private final ClassicMotion motion = new ClassicMotion();
    private float autoAnticipation;
    private List<List<BoardRules.Cell>> automaticGroups;
    private List<List<BoardRules.Cell>> incomingGroups;
    private Bird vortex;
    private float clearDuration;
    private float beamCue, sweepCue, starCue;
    private float scoreCue;
    private int deferredScore;
    private static final float VORTEX_DURATION = 2.52f;
    private static final float LINKED_BEAM_DELAY = 2.25f;
    private static final float LINKED_BEAM_DURATION = 0.84f;
    private static final float LINKED_VORTEX_DURATION = LINKED_BEAM_DELAY + LINKED_BEAM_DURATION + 0.12f;
    private boolean showHelp;
    private boolean confirmingRestart;
    private boolean restartRequested;
    private boolean pauseAfterRestart;
    private float restartExit, restartEntry;
    private boolean confirmingDiscard;
    private CompletableFuture<Boolean> checkpoint;
    private CompletableFuture<Boolean> soundChange;
    private boolean newBest;
    private float downX, downY;
    private int lastScore = -1;
    private String scoreText;
    private String levelText;
    private boolean playedClear;
    private String comboTextNumber = "";
    private int lastCombo = -1;
    private boolean dangerPending;
    private float dangerTimer;
    private int lastRescueSecond = -1;
    private int lastRescueSpace;
    private String rescueText;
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
    private boolean learningClassic;
    private boolean continuingSave;
    private float blockedTipTime;
    private String blockedReason;
    private Bird blockedBird;
    private int hoverX = -1, hoverY = -1;

    private DeadlockRecovery recovery;
    private int naturalRises;
    private float shuffleT = -1f;
    private boolean shuffleChanged;
    private float shuffleFlash;

    private float shakeT;
    private final ArrayList<Popup> mPopups = new ArrayList<>();
    private static final int MAX_PARTICLES = 256;
    private final ArrayList<Particle> mParticles = new ArrayList<>(MAX_PARTICLES);
    private final ArrayDeque<Particle> spareParticles = new ArrayDeque<>(MAX_PARTICLES);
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
        float cr, cg, cb, delay;
        boolean feather;
        boolean additive;

        void set(Region img, float x, float y, float vx, float vy, float life,
                 float s0, float s1, float cr, float cg, float cb, boolean additive) {
            this.img = img;
            feather = false;
            delay = 0;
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
        float travelY;
        boolean ignition;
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
        final String text;

        Popup(float x, float y, int value) {
            this.x = x;
            this.y = y;
            this.text = Integer.toString(value);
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
        this.columns = classic ? ClassicRules.WIDTH : BoardRules.COLUMNS;
        this.cellW = classic ? 74.5f : CELL;
        this.cellH = classic ? 74.5f : CELL;
        this.gridLeft = classic ? 61f : GRID_LEFT;
        this.birdScale = classic ? 0.845f : BIRD_BASE;
        this.gridBottom = classic ? 912f : 800f;
        this.grid = new Bird[columns][rows];
    }

    @Override
    void enter(Assets assets, GameStore store) {
        super.enter(assets, store);
        reset();
        if (classic) {
            ClassicSave saved = store.savedClassic();
            if (saved != null) restoreClassic(saved);
        }
    }

    @Override
    void bindAssets(Assets assets) {
        super.bindAssets(assets);
        assets.ui();
        mParticles.clear();
        mSpecials.clear();
        if (challenge) return;
        if (classic) pauseMenu.bind(assets);
        else {
            pausePanel = assets.get(PLIST_STAGE, "stage_pause_bg_nosave@2x.png");
            pauseSoundOn = assets.get(PLIST_STAGE_CLASSIC, "stage_pause_sound_on@2x.png");
            pauseSoundOff = assets.get(PLIST_STAGE_CLASSIC, "stage_pause_sound_off@2x.png");
        }
        if (classic) {
            motion.bind(assets, PLIST_STAGE_CLASSIC, PLIST_SCORE);
            bg = assets.texture("Images/stage_classic/stage_bg_RETINA.png");
            board = assets.texture("Images/stage_classic/stage_tree_RETINA.png");
            grass = assets.texture("Images/stage_classic/stage_tree_grass_RETINA.png");
            gaugeBar = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_bar@2x.png");
            gaugeHead = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_head@2x.png");
            gaugeAlert = assets.get(PLIST_STAGE_CLASSIC, "stage_tree_gauge_alert@2x.png");
            classicGameOver = assets.get(PLIST_GAMEOVER, "stage_gameover_bg@2x.png");
            boardX = 34f; boardY = 90f; boardW = 572f; boardH = 822f;
            for (int i = 0; i < 10; i++) {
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
        }
        for (int i = 0; i < comboText.length; i++) {
            comboText[i] = assets.get(PLIST_COMBO, "pandora_combo_combo_" + (i + 1) + "@2x.png");
        }
        levelLabel = assets.get(PLIST_STAGE, "pandora_bottom_level@2x.png");
        alertGrad = assets.get(PLIST_STAGE, "pandora_alert@2x.png");
        glowCloud = assets.get(PLIST_CLOUD, "Cloud_white_01.png");
        star = assets.get(PLIST_STAR, "bomb_star_1.png");
        if (classic) {
            for (int i = 0; i < burnt.length; i++)
                burnt[i] = assets.get(PLIST_CHAR, "box0" + i + "_burn@2x.png");
            for (int i = 0; i < smoke.length; i++)
                smoke[i] = assets.get(PLIST_CLOUD, "Cloud_black_0" + (i + 1) + ".png");
        }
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
        for (int i = 0; i < bombFx.length; i++) {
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
        boolean restarting = restartRequested;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) grid[x][y] = null;
        }
        riseTimer = 0f;
        classicLevel = 1;
        levelText = "1";
        playedClear = false;
        levelCleared = 0;
        dropTimer = 0f;
        refillTimer = 0f;
        consecutiveRefills = 0;
        space = columns * (rows - (classic ? ClassicRules.OPENING_ROWS : 4));
        scratch = new int[columns][rows];
        motion.reset(0, 0);
        autoAnticipation = 0;
        automaticGroups = incomingGroups = null;
        vortex = null;
        beamCue = sweepCue = starCue = scoreCue = 0;
        deferredScore = 0;
        newBest = false;
        showHelp = false;
        confirmingRestart = false;
        restartRequested = false;
        restartExit = restartEntry = 0;
        pauseAfterRestart = false;
        confirmingDiscard = false;
        checkpoint = null;
        previewReady = false;
        previewDelay = 0;
        retainedPreview = 0;
        incomingMask = -1;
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
        matchGeneration = 0;
        chain = 0;
        pendingSrc = pendingTgt = -1;
        pendingBird = null;
        queuedThrows.clear();
        waitingForCascade = false;
        held = null;
        comboDeadline = 0f;
        idleTime = 0f;
        continuingSave = false;
        blockedBird = null;
        learningClassic = classic && !restarting && store.current().scores(mode).isEmpty();
        blockedTipTime = 0;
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
        int[][] opening = classic ? ClassicRules.opening(rnd, learningClassic)
                : BoardRules.opening(columns, rows, letter, rnd);
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (opening[x][y] == BoardRules.EMPTY) continue;
                grid[x][y] = newBird(opening[x][y], x, y);
                if (classic) grid[x][y].y += cellH * 2f;
            }
        }
        if (classic) {
            nextRowSeed = rnd.nextLong();
            motion.level(levelText);
            settleRow();
        }
    }

    private Bird newBird(int val, int gx, int gy) {
        Bird b = new Bird(val, gx, gy, cellCx(gx), cellCy(gy));
        b.seed = visualRandom.nextFloat() * 6.2832f;
        return b;
    }

    @Override
    public void update(float dt, double activeSeconds) {
        if (soundChange != null && soundChange.isDone()) {
            Audio.settingsChanged();
            soundChange = null;
        }
        if (state == PAUSED) {
            if (restartRequested && checkpoint.isDone()) {
                if (!checkpoint.getNow(false)) {
                    confirmingRestart = true;
                    return;
                }
                restartExit += dt;
                if (pauseAfterRestart || restartExit >= ClassicMotion.EXIT_SECONDS) {
                    boolean pause = pauseAfterRestart;
                    reset();
                    if (pause) setPaused(true);
                    else {
                        restartEntry = ClassicMotion.ENTRY_SECONDS;
                        for (Bird[] column : grid) {
                            for (Bird bird : column) if (bird != null) bird.y = cellCy(bird.gy);
                        }
                    }
                }
            }
            return;
        }
        if (restartEntry > 0) {
            float before = restartEntry;
            restartEntry = Math.max(0, restartEntry - dt);
            if (before > 0.84f && restartEntry <= 0.84f) Audio.sfx("tree_drop.ogg");
            if (restartEntry < 0.62f) motion.update(dt, 0);
            return;
        }
        mTime += dt;
        if (classic && state == PLAY) {
            previewDelay = Math.max(0, previewDelay - dt);
            motion.update(dt, Math.min(1f, levelCleared / (float) levelNeed()));
            if (beamCue > 0) {
                beamCue -= dt;
                if (beamCue <= 0) Audio.sfx("item_lighting.ogg");
            }
            if (scoreCue > 0) {
                scoreCue -= dt;
                if (scoreCue <= 0) motion.rollScore(score);
            }
            if (starCue > 0) {
                starCue -= dt;
                if (starCue <= 0) Audio.sfx("item_starbomb.ogg");
            }
            if (sweepCue > 0) {
                sweepCue -= dt;
                if (sweepCue <= 0) Audio.sfx("item_firebomb.ogg");
            }
        }
        for (int i = mPopups.size() - 1; i >= 0; i--) {
            Popup p = mPopups.get(i);
            p.t += dt;
            p.life -= dt;
            if (p.life <= 0) mPopups.remove(i);
        }
        for (int i = mParticles.size() - 1; i >= 0; i--) {
            Particle p = mParticles.get(i);
            float step = dt;
            if (p.delay > 0) {
                p.delay -= dt;
                if (p.delay > 0) continue;
                step = -p.delay;
            }
            p.life -= step;
            p.x += p.vx * step;
            p.y += p.vy * step;
            p.vy += (p.feather ? 415f : 260f) * step;
            p.vx *= 1f - Math.min(0.9f, step * 2.2f);
            if (p.life <= 0) {
                int last = mParticles.size() - 1;
                Particle tail = mParticles.remove(last);
                if (i != last) mParticles.set(i, tail);
                p.img = null;
                spareParticles.addLast(p);
            }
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
        // Once the board is compact, an unrelated spring need not hold up the next move.
        // A natural cascade still resolves before any queued throw can change its groups.
        if (classic && !queuedThrows.isEmpty()) {
            if (phase == PH_FALL && !waitingForCascade) {
                waitingForCascade = hasMatch();
                if (!waitingForCascade) finishResolve();
            }
            if (!busy()) commitThrows();
        }
        updateBirds(dt);
        updateShuffle(dt);
        if (matchPending) {
            // In Classic a setup throw elsewhere must not delay an existing clear.
            boolean settled = birdsSettled(classic);
            if (settled) matchGrace -= dt;
            if (classic || settled) matchPendingTotal += dt;
            if (matchGrace <= 0f || matchPendingTotal >= 3f) {
                // The bird in hand is not part of the group: it stays in hand while the board pops.
                startResolve();
            }
        }
        if (!classic && pendingSrc >= 0 && state == PLAY && !busy()) applyPendingThrow();

        if (classic) {
            // Level two has a ~25 s lead-in, then ~10.2 s between releases,
            // including time spent matching. Only insert a row at a safe boundary.
            if (classicLevel == 2 && previewReady && !dangerPending)
                dropTimer = Math.min(ClassicRules.dropInterval(2), dropTimer + dt);
            if (busy() || matchPending) incomingMask = -1;
            else updateClassic(dt);
            if (state == OVER) return;
            // A rise or drop on this frame may have changed the landing under the finger.
            if (dragging && selX >= 0) previewThrow(throwColumn(dragX));
        }
        boolean busy = busy() || (classic && matchPending);
        if (closing || objective.won()) {
            beginClosing();
            if (!busy) endGame();
            return;
        }

        if (blockedTipTime > 0) {
            blockedTipTime -= dt;
            if (blockedTipTime <= 0) blockedBird = null;
        }
        if (hintTimer > 0 && (!classic || (selX < 0 && !guidingFirstMove()))) {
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
                float delay = classic ? ClassicRules.hintDelay(space) : 4.5f;
                if (guidingFirstMove()) delay = 0.12f;
                if (idleTime >= delay && hintMove == null) {
                    hintMove = findHintMove();
                    if (hintMove != null) hintTimer = 3f;
                    else if (challenge) schedulePlayabilityFix();
                    else if (classic) idleTime = 0f;
                }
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

    private void updateClassic(float dt) {
        if (ClassicRules.critical(space)) {
            incomingMask = -1;
            if (!dangerPending) {
                dangerPending = true;
                dangerTimer = ClassicRules.RESCUE_SECONDS;
                shakeT = 1f;
                Audio.sfx("event_alert.ogg");
            }
            dangerTimer -= dt;
            if (dangerTimer <= 0f) endGame();
            return;
        }
        dangerPending = false;
        if (columns * rows - space < ClassicRules.refillBelow(classicLevel)) {
            refillTimer += dt;
            if (refillTimer >= REFILL_STEP) {
                refillTimer = 0;
                consecutiveRefills++;
                riseRows(false);
            }
            return;
        }
        refillTimer = 0;
        if (previewReady) {
            // The rescue search can take two simulated throws. Reuse it until the board changes.
            if (incomingMask < 0) incomingMask = ClassicRules.previewMask(boardView(), previewColors, space);
            if (classicLevel != 2) dropTimer += dt;
            if (dropTimer >= ClassicRules.dropInterval(classicLevel)) {
                dropTimer = 0;
                dropPreviewRow();
            }
        }
    }

    private void settleRow() {
        incomingMask = -1;
        phase = PH_FALL;
        phaseT = 0;
        if (mTime >= comboDeadline) chain = 0;
        hintMove = null;
        idleTime = 0;
    }

    private boolean busy() {
        return phase != PH_IDLE || shuffleT >= 0;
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

    float clearStart(int x, int y) {
        return classic && vortex == null ? grid[x][y].clearAt : 0;
    }

    // The same progress drives the sprite and determines when its slot is free.
    private float clearProgress(Bird b, int x, int y) {
        if (vortex != null && b.mergeTarget == null) {
            if (b == vortex) return 1;
            if (b.val >= POWER_BASE) {
                float until = switch (BoardRules.Power.of(b.val)) {
                    case PRISM -> beamCue;
                    case SWEEP -> sweepCue;
                    default -> 0;
                };
                return until > 0 ? 0 : 1;
            }
            float pull = clearDuration == LINKED_VORTEX_DURATION ? LINKED_BEAM_DELAY : 1.85f;
            float start = (b.seed / 6.284f) * (pull - 0.80f);
            return Math.min(1, Math.max(0, (phaseT - start) / 0.78f));
        }
        return Math.min(1, Math.max(0, (phaseT - clearStart(x, y)) / CLEAR_DUR));
    }

    private void updatePhase(float dt) {
        if (phase == PH_CLEAR) {
            phaseT += dt;
            for (int x = 0; x < columns; x++) {
                for (int y = 0; y < rows; y++) {
                    Bird b = grid[x][y];
                    if (b != null && b.dying) {
                        b.dieT = clearProgress(b, x, y);
                    }
                }
            }
            if (phaseT + 0.00001f >= clearDuration) {
                vortex = null;
                applyClear();
                phase = PH_FALL;
                phaseT = 0f;
            }
        } else if (phase == PH_FALL) {
            if (incomingGroups != null) {
                checkContacts();
                if (autoAnticipation == 0) return;
            }
            if (autoAnticipation > 0) {
                autoAnticipation -= dt;
                if (autoAnticipation <= 0) {
                    incomingGroups = null;
                    resolveGroups(automaticGroups, tiles());
                    automaticGroups = null;
                    autoAnticipation = 0;
                }
                return;
            }
            phaseT += dt;
            if (phaseT >= FALL_DUR && (phaseT >= (classic ? 0.62f : 0.36f) || birdsSettled(false))) {
                if (objective.won()) finishResolve();
                else stepResolve();
            }
        }
    }

    private void updateBirds(float dt) {
        // Springs are independent. Compute the shared time steps once, then visit each bird once.
        final float stepSize = 1f / 120f;
        final float stiffness = classic ? 1120f : SPRING_K;
        final float damping = classic ? 42f : SPRING_D;
        final float speedLimit = classic ? 1780f : MAX_FALL_SPEED;
        int steps = 0;
        float lastStep = 0;
        for (float remaining = dt; remaining > 0.0001f && steps < 10; steps++) {
            lastStep = Math.min(remaining, stepSize);
            remaining -= lastStep;
        }
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Bird b = grid[x][y];
                if (b == null) continue;
                if (b.impact > 0) b.impact = Math.max(0, b.impact - dt * 9f);
                if (b.birthGlow > 0) b.birthGlow = Math.max(0, b.birthGlow - dt);
                if (phase != PH_CLEAR || (classic && !b.dying)) {
                    if (b.pop > 0) b.pop = Math.max(0f, b.pop - dt * 4.5f);
                    if (b.flash > 0) b.flash = Math.max(0f, b.flash - dt * 3.2f);
                }
                if (dragging && b == held) continue;
                float tx = cellCx(b.gx);
                float ty = springTargetY(x, y);
                if (b.targetColumn >= 0) {
                    tx = cellCx(b.targetColumn);
                    // The final slot may still be occupied by a burning bird.
                    int pending = phase == PH_CLEAR ? pendingSupports(b.targetColumn) : 0;
                    ty = cellCy(b.targetRow - pending);
                }
                float px = b.x, py = b.y, pvx = b.vx, pvy = b.vy;
                if (px == tx && py == ty && pvx == 0 && pvy == 0) continue;
                for (int step = 1; step <= steps; step++) {
                    float h = step == steps ? lastStep : stepSize;
                    if (b.incoming) {
                        if (b.targetColumn < 0 && py + 1620f * h < ty) {
                            py += 1620f * h;
                            continue;
                        }
                        b.incoming = false;
                        if (b.targetColumn < 0) {
                            py = ty;
                            pvy = 310f;
                            b.impact = 1;
                            continue;
                        }
                    }
                    pvx += ((tx - px) * stiffness - pvx * damping) * h;
                    float accel = (ty - py) * stiffness - pvy * damping;
                    // Ramp into a long drop so the release stays grabbable for the first frames.
                    if (classic && accel > 34000f) accel = 34000f;
                    pvy += accel * h;
                    if (pvy > speedLimit) pvy = speedLimit;
                    if (pvy < -speedLimit) pvy = -speedLimit;
                    px += pvx * h;
                    float gap = ty - py;
                    py += pvy * h;
                    if (classic && gap > 0 && py >= ty && pvy > 130f) {
                        b.impact = Math.min(1f, pvy / 460f);
                    }
                    if (Math.abs(tx - px) < 0.35f && Math.abs(pvx) < 10f) {
                        px = tx;
                        pvx = 0f;
                    }
                    if (Math.abs(ty - py) < 0.35f && Math.abs(pvy) < 10f) {
                        py = ty;
                        pvy = 0f;
                    }
                }
                b.x = px;
                b.y = py;
                b.vx = pvx;
                b.vy = pvy;
            }
        }
    }

    // Keep logical cells stable until a wave commits. Each column can already
    // fall through released slots while other columns are still animating.
    private float springTargetY(int x, int y) {
        if (!classic) return cellCy(y);
        Bird bird = grid[x][y];
        if (bird.dying && (bird != bird.mergeTarget || bird.dieT < 1)) return cellCy(y);

        if (phase != PH_CLEAR && queuedThrows.isEmpty() && !dragging) return cellCy(y);
        int drop = 0;
        for (int i = y + 1; i < rows; i++) {
            Bird below = grid[x][i];
            if (below == null || below.targetColumn >= 0) {
                drop++;
            } else if (below.dying) {
                if (below.dieT < 1) break;
                if (below.mergeTarget != below) drop++;
            } else if (dragging && below == held && (Math.abs(dragX - downX) > cellW / 2
                    || Math.abs(dragY - downY) > cellH / 2)) {
                drop++;
            }
        }
        return cellCy(y + drop);
    }

    // A queued throw reserves its final row, but must wait above any visible
    // support and the gaps underneath that support until it disappears.
    private int pendingSupports(int column) {
        int count = 0;
        boolean blocked = false;
        for (Bird b : grid[column]) {
            if (b == null) continue;
            if (b.dying && b.dieT < 1) blocked = true;
            if (blocked && ((b.dying && b.mergeTarget != b) || b.targetColumn >= 0)) count++;
        }
        return count;
    }

    private boolean birdsSettled(boolean matchedOnly) {
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Bird b = grid[x][y];
                if (b == null || (matchedOnly && b.matchGeneration != matchGeneration)) continue;
                if (classic && (b.targetColumn >= 0 || (dragging && b == held))) continue;
                if (classic && (Math.abs(b.x - cellCx(b.gx)) > 1.2f || Math.abs(b.vx) > 40f)) return false;
                if (Math.abs(b.y - springTargetY(x, y)) > 1.2f || Math.abs(b.vy) > 40f) return false;
            }
        }
        return true;
    }

    private void startResolve() {
        if (phase != PH_IDLE) return;
        if (classic && matchPending) learningClassic = false;
        matchPending = false;
        matchPendingTotal = 0f;
        if (!classic && mTime > comboDeadline) chain = 0;
        stepResolve();
    }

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
        // Follow identities through compaction. A different triple can have the same size,
        // while an unrelated throw can shift the original triple without changing its members.
        boolean refresh = !classic || !matchPending;
        int previous = matchGeneration++;
        for (List<BoardRules.Cell> group : groups) {
            for (BoardRules.Cell cell : group) {
                Bird bird = grid[cell.x()][cell.y()];
                if (bird.matchGeneration != previous) refresh = true;
                bird.matchGeneration = matchGeneration;
            }
        }
        if (!matchPending) {
            if (classic && mTime >= comboDeadline) chain = 0;
            matchPending = true;
            matchPendingTotal = 0f;
            if (!continuingSave) Audio.sfx("Bird_vibration.ogg");
        }
        if (refresh) matchGrace = classic ? ClassicRules.MATCH_SECONDS : 0.85f;
        if (classic) {
            if (refresh) {
                motion.count(groups, gridLeft, gridBottom, cellW);
                if (!continuingSave && largeGroup(groups)) Audio.sfx("Bird_add.ogg");
            } else if (!largeGroup(groups)) motion.cancelCounts();
        }
    }

    private void cancelMatchGrace() {
        motion.cancelCounts();
        matchPending = false;
        matchGrace = 0f;
        matchPendingTotal = 0f;
    }

    private boolean largeGroup(List<List<BoardRules.Cell>> groups) {
        for (List<BoardRules.Cell> group : groups) if (group.size() >= 4) return true;
        return false;
    }

    private void stepResolve() {
        int[][] board = tiles();
        List<List<BoardRules.Cell>> groups = BoardRules.matches(board);
        if (groups.isEmpty()) {
            finishResolve();
            return;
        }
        if (classic && phase == PH_FALL) {
            // The board is compact but still resolving. Keep queued throws in release order.
            automaticGroups = groups;
            autoAnticipation = ClassicRules.MATCH_SECONDS;
            waitingForCascade = true;
            matchGeneration++;
            for (List<BoardRules.Cell> group : groups) {
                for (BoardRules.Cell cell : group) grid[cell.x()][cell.y()].matchGeneration = matchGeneration;
            }
            motion.count(groups, gridLeft, gridBottom, cellW);
            if (!continuingSave) {
                if (largeGroup(groups)) Audio.sfx("Bird_add.ogg");
                Audio.sfx("Bird_vibration.ogg");
            }
            return;
        }
        resolveGroups(groups, board);
    }

    private void resolveGroups(List<List<BoardRules.Cell>> groups, int[][] board) {
        int biggest = 0;
        boolean[][] remove = new boolean[columns][rows];
        pendingPowers.clear();
        ArrayDeque<BoardRules.Cell> trigger = new ArrayDeque<>();
        for (List<BoardRules.Cell> group : groups) {
            biggest = Math.max(biggest, group.size());
            for (BoardRules.Cell cell : group) {
                remove[cell.x()][cell.y()] = true;
                Bird b = grid[cell.x()][cell.y()];
                b.clearAt = b.matchLag;
                b.matchLag = 0;
                if (colorAt(cell.x(), cell.y()) >= POWER_BASE) trigger.add(cell);
            }
            if (classic && group.size() == 3) {
                // The lower bird releases first in the vertical triple at 49.67 s.
                int bottomRow = 0;
                for (var pos : group) bottomRow = Math.max(bottomRow, pos.y());
                for (var pos : group) {
                    Bird b = grid[pos.x()][pos.y()];
                    if (b.val < POWER_BASE) b.clearAt += (bottomRow - pos.y()) * 0.033f;
                }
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
                    BoardRules.Cell first = classic ? ClassicRules.anchor(group) : group.get(0);
                    pendingPowers.add(new PowerSpawn(first, BoardRules.Power.tileFor(color, group.size())));
                    if (classic) {
                        Bird anchor = grid[first.x()][first.y()];
                        for (BoardRules.Cell cell : group) grid[cell.x()][cell.y()].mergeTarget = anchor;
                    }
                }
            }
        }
        boolean fired = !trigger.isEmpty();
        boolean basicWave = classic && biggest <= 7;
        int initialPowers = trigger.size();
        boolean starTriple = classic && groups.size() == 1 && biggest == 3 && initialPowers == 1
                && BoardRules.Power.of(board[trigger.element().x()][trigger.element().y()]) == BoardRules.Power.EMBER;
        long linkedFire = 0;
        boolean directBeam = false, directSweep = false, hasBeam = false;
        long effects = 0;
        while (!trigger.isEmpty()) {
            BoardRules.Cell cell = trigger.removeFirst();
            BoardRules.Power kind = BoardRules.blast(board, cell, remove, trigger);
            if (classic) {
                basicWave &= kind == BoardRules.Power.EMBER;
                if (starTriple && kind == BoardRules.Power.SWEEP)
                    linkedFire |= 1L << (cell.x() * rows + cell.y());
                scheduleHits(cell, kind, remove);
                effects |= 1L << (cell.x() * rows + cell.y());
                hasBeam |= kind == BoardRules.Power.PRISM;
                if (kind == BoardRules.Power.VORTEX && vortex == null) vortex = grid[cell.x()][cell.y()];
                if (initialPowers-- > 0) {
                    directBeam |= kind == BoardRules.Power.PRISM;
                    directSweep |= kind == BoardRules.Power.SWEEP;
                }
            } else spawnPowerFx(kind, cell, 0);
        }
        clearDuration = CLEAR_DUR;
        if (vortex != null) {
            clearDuration = hasBeam && !directBeam ? LINKED_VORTEX_DURATION : VORTEX_DURATION;
        }
        if (classic && fired) classicPowerFx(effects, directBeam, directSweep);
        int count = 0;
        float popX = 0, popY = 0;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                if (classic) {
                    Bird b = grid[x][y];
                    if (vortex != null) b.clearAt = 0;
                    else clearDuration = Math.max(clearDuration, b.clearAt + CLEAR_DUR);
                }
                count++;
                popX += cellCx(x);
                popY += cellCy(y);
            }
        }
        if (count == 0) {
            finishResolve();
            return;
        }
        if (!classic) includeAdjacent(remove);
        // target_gameplay 31.83–34.20. A star triple that ignites one fire
        // adds one link. The relay itself has no separate award.
        if (linkedFire != 0 && Long.bitCount(effects) == 2) {
            basicWave = true;
            chain++;
        } else linkedFire = 0;
        // Distinct connected groups each advance Classic, independent of
        // which point formula applies to a special or unusually large group.
        chain += classic ? groups.size() : 1;
        maxCombo = Math.max(maxCombo, chain);
        if (classic) {
            playedClear = true;
            levelCleared += ClassicRules.progress(classicLevel, count, groups.size());
            // Longer power animations keep releases in the queue until compaction.
            // Give a throw the same playable window as after a normal clear.
            float extraWait = Math.max(0, clearDuration - CLEAR_DUR);
            comboDeadline = mTime + ClassicRules.COMBO_SECONDS + extraWait;
            motion.cancelCounts();
            shakeT = Math.max(shakeT, fired ? 1f : biggest >= 4 ? 0.55f : chain >= 2 ? 0.35f : 0f);
            Audio.haptic(fired ? 30 : biggest >= 4 ? 20 : 10);
            deferredScore = 0;
            awardClassic(groups, remove, effects, basicWave, linkedFire);
            motion.rollScore(score - deferredScore);
        } else {
            int gained = count * (challenge ? 10 : 100) * Math.min(10, chain);
            score += gained;
            mPopups.add(new Popup(popX / count, popY / count, gained));
        }
        markClear(remove);
    }

    private void awardClassic(List<List<BoardRules.Cell>> groups, boolean[][] remove,
                              long effects, boolean basicWave, long linkedFire) {
        long matched = linkedFire;
        for (var group : groups) {
            var anchor = ClassicRules.anchor(group);
            int points = basicWave ? ClassicRules.points(group.size(), chain)
                    : ClassicRules.legacyPoints(group.size(), chain);
            awardAt(anchor.x(), anchor.y(), points);
            if (effects == 0) continue;
            for (var cell : group) {
                long bit = 1L << (cell.x() * rows + cell.y());
                // In the three isolated star bursts the origin gets a label unless
                // it already carries the match award (Classic-target 25.5, 38.7, 107.1).
                boolean separateStar = basicWave && group.size() == 3 && !cell.equals(anchor)
                        && (effects & bit) != 0;
                if (!separateStar) matched |= bit;
            }
        }
        if (effects == 0) return;
        // The blast mask already deduplicates overlapping powers.
        int unit = basicWave ? ClassicRules.points(3, chain) : 100 * Math.min(10, chain);
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (remove[x][y] && (matched & (1L << (x * rows + y))) == 0) awardAt(x, y, unit);
            }
        }
    }

    private void awardAt(int x, int y, int points) {
        score += points;
        Bird b = grid[x][y];
        if (vortex == null && b.burnAt >= 0) {
            deferredScore += points;
            scoreCue = Math.max(scoreCue, b.clearAt);
        }
        Popup popup = new Popup(cellCx(x), cellCy(y), points);
        popup.t = -Math.max(0, b.clearAt);
        popup.life = 1.5f - popup.t;
        mPopups.add(popup);
    }

    private void includeAdjacent(boolean[][] remove) {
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
    }

    // BoardRules owns reach and deduplication. As each blast expands its mask,
    // timestamp only newly reached cells, including the next power in the queue.
    private void scheduleHits(BoardRules.Cell origin, BoardRules.Power kind, boolean[][] remove) {
        float start = grid[origin.x()][origin.y()].clearAt;
        float impact = start + fireTravel(origin.y());
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Bird b = grid[x][y];
                if (!remove[x][y] || b == null || b.clearAt >= 0) continue;
                if (kind == BoardRules.Power.EMBER) {
                    boolean diagonal = x != origin.x() && y != origin.y();
                    b.clearAt = start + (diagonal ? 0.21f : 0.15f);
                    if (b.val >= POWER_BASE) b.clearAt += 0.07f;
                } else if (kind == BoardRules.Power.SWEEP) {
                    float hit = x == origin.x() ? start + fireTravel(origin.y()) - fireTravel(y) : impact;
                    b.clearAt = hit;
                    if (b.val < POWER_BASE) {
                        b.burnAt = hit;
                        b.clearAt = impact + 1.06f + 0.04f * (rows - 1 - y);
                    }
                } else b.clearAt = start;
            }
        }
    }

    private float fireTravel(int row) { return 0.16f * (rows - 1 - row); }

    // All 63 Classic cells fit in one mask. Walk top to bottom so a single sweep covers
    // its column. This limits overdraw and sound bursts without limiting blast propagation.
    private void classicPowerFx(long effects, boolean directBeam, boolean directSweep) {
        float beamDelay = vortex != null && !directBeam ? LINKED_BEAM_DELAY : 0;
        float sweepDelay = Float.POSITIVE_INFINITY;
        float starDelay = Float.POSITIVE_INFINITY;
        int sweeps = 0, horizontal = 0, vertical = 0, embers = 0, vortices = 0;
        while (effects != 0) {
            int index = Long.numberOfTrailingZeros(effects);
            effects &= effects - 1;
            int x = index / rows, y = index % rows;
            BoardRules.Power kind = BoardRules.Power.of(grid[x][y].val);
            switch (kind) {
                case SWEEP -> {
                    if ((sweeps & (1 << x)) != 0) continue;
                    sweeps |= 1 << x;
                    sweepDelay = Math.min(sweepDelay, vortex != null ? (directSweep ? 0 : 0.98f)
                            : grid[x][y].clearAt);
                }
                case PRISM -> {
                    if ((horizontal & (1 << y)) == 0) addBeam(false, cellCy(y), beamDelay);
                    if ((vertical & (1 << x)) == 0) addBeam(true, cellCx(x), beamDelay);
                    horizontal |= 1 << y;
                    vertical |= 1 << x;
                    continue;
                }
                case EMBER -> {
                    if (++embers > 8) continue;
                    starDelay = Math.min(starDelay, grid[x][y].clearAt);
                }
                case VORTEX -> { if (++vortices > 3) continue; }
            }
            float delay = vortex == null ? grid[x][y].clearAt
                    : kind == BoardRules.Power.SWEEP ? sweepDelay : 0;
            spawnPowerFx(kind, new BoardRules.Cell(x, y), delay);
        }
        if (horizontal != 0 && beamDelay > 0) beamCue = beamDelay;
        if (embers > 0) {
            if (starDelay > 0 && vortex == null) starCue = starDelay;
            else Audio.sfx("item_starbomb.ogg");
        }
        if (horizontal != 0 && beamDelay == 0) Audio.sfx("item_lighting.ogg");
        if (sweeps != 0) {
            if (sweepDelay > 0) sweepCue = sweepDelay;
            else Audio.sfx("item_firebomb.ogg");
        }
        if (vortices > 0) Audio.sfx("item_blackhole.ogg");
    }

    private void addBeam(boolean vertical, float center, float delay) {
        BeamFx beam = new BeamFx(vertical, vertical ? center : 0, vertical ? 0 : center,
                delay > 0 ? LINKED_BEAM_DURATION : 0.61f);
        beam.t = -delay;
        mBeams.add(beam);
    }

    private void spawnPowerFx(BoardRules.Power kind, BoardRules.Cell cell, float delay) {
        float cx = cellCx(cell.x()), cy = cellCy(cell.y());
        switch (kind) {
            case EMBER -> {
                if (classic) {
                    if (star != null) {
                        for (int i = 0; i < 10; i++) {
                            double angle = i * Math.PI / 5;
                            float speed = i % 2 == 0 ? 315 : 410;
                            emitParticle(star, cx, cy, (float) Math.cos(angle) * speed,
                                    (float) Math.sin(angle) * speed - 55, 0.50f,
                                    124f / star.ow, 0.13f, 1, 1, 1, true, delay + (i % 3) * 0.04f);
                        }
                    }
                } else {
                    if (bombFx[0] != null) mSpecials.add(new SpecialFx(bombFx, cx, cy, 0.45f, 1.5f, true));
                    Audio.sfx("item_lighting.ogg");
                }
            }
            case SWEEP -> {
                if (classic) {
                    float travel = fireTravel(cell.y());
                    float floor = cellCy(rows - 1);
                    if (travel > 0) {
                        SpecialFx flame = new SpecialFx(firebirds, cx, cy, travel, 0.95f, true, delay);
                        flame.travelY = floor - cy;
                        mSpecials.add(flame);
                        SpecialFx ignition = new SpecialFx(bombFx, cx, cy, 0.72f, 0.73f, true, delay);
                        ignition.ignition = true;
                        mSpecials.add(ignition);
                    }
                    mSpecials.add(new SpecialFx(bombFx, cx, floor, 0.96f, 0.96f, true, delay + travel));
                } else {
                    for (int y = cell.y(); y < rows; y++) {
                        mSpecials.add(new SpecialFx(firebirds, cx, cellCy(y),
                                0.26f, 1.05f, true, (y - cell.y()) * 0.045f));
                    }
                    if (bombFx[0] != null) mSpecials.add(new SpecialFx(bombFx, cx, cellCy(rows - 1),
                            0.5f, 2.1f, true, (rows - cell.y()) * 0.045f));
                    Audio.sfx("item_firebomb.ogg");
                }
            }
            case PRISM -> {
                mBeams.add(new BeamFx(false, 320f, cy, 0.30f));
                mBeams.add(new BeamFx(true, cx, 480f, 0.30f));
                if (!classic) Audio.sfx("item_lighting.ogg");
            }
            case VORTEX -> {
                if (holeFx[0] != null) {
                    mSpecials.add(new SpecialFx(holeFx, cx, cy, classic ? clearDuration : 0.7f,
                            classic ? 172f / Math.max(1, holeFx[0].ow) : 2.4f, !classic));
                }
                if (!classic) Audio.sfx("event_rouletteChange.ogg");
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
        if (vortex == null) spawnClearFx(remove);
        phase = PH_CLEAR;
        phaseT = 0;
        waitingForCascade = false;
        if (!queuedThrows.isEmpty()) planThrows();
        if (classic) Audio.sfx(pendingPowers.isEmpty() ? "Bird_remove(2).ogg" : "Bird_removeitem.ogg");
        else {
            Audio.sfx("Bird_remove.ogg");
            Audio.haptic(14);
        }
    }

    private boolean isLetter(int tile) {
        return tile >= LETTER_BASE && tile < POWER_BASE;
    }

    private void applyClear() {
        for (PowerSpawn spawn : pendingPowers) {
            Bird bird = grid[spawn.cell.x()][spawn.cell.y()];
            bird.val = spawn.tile;
            bird.dying = false;
            float age = Math.max(0, phaseT - bird.clearAt - CLEAR_DUR);
            bird.clearAt = bird.burnAt = -1;
            bird.mergeTarget = null;
            bird.pop = classic ? Math.max(0, 1 - age * 4.5f) : 1;
            if (classic) bird.birthGlow = Math.max(0, BIRTH_GLOW_DURATION - age);
            else if (!challenge && BoardRules.Power.of(spawn.tile) == BoardRules.Power.EMBER) {
                mSpecials.add(new SpecialFx(firebirds, bird.x, bird.y, 0.55f, 1.2f, true));
            }
        }
        if (!classic && !pendingPowers.isEmpty()) Audio.sfx("Bird_vibration.ogg");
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
        if (classic) {
            space = columns * rows - totalBirds();
            if (!ClassicRules.critical(space)) dangerPending = false;
            advanceClassicLevel();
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
        playedClear = false;
        if (classic) return;
        if (chain >= 2) {
            comboVal = chain;
            comboShow = 1.8f;
            shakeT = 1f;
            Audio.sfx("pandora_up.ogg");
            for (int i = 0; i < 12; i++) {
                Region st = stars[visualRandom.nextInt(stars.length)];
                if (st == null) continue;
                emitParticle(st, 320 + (visualRandom.nextFloat() - 0.5f) * 300f,
                        420 + (visualRandom.nextFloat() - 0.5f) * 180f,
                        (visualRandom.nextFloat() - 0.5f) * 260f, -110f - visualRandom.nextFloat() * 180f,
                        0.45f + visualRandom.nextFloat() * 0.3f, 0.35f, 1f, 1f, 0.92f, 0.45f, true);
            }
        }
        comboDeadline = mTime + 2.5f;
        if (!closing && !objective.won()) {
            if (challenge) schedulePlayabilityFix();
            if (density() < 0.30f) {
                riseTimer = Math.max(riseTimer, riseInterval() - 0.45f);
            }
        }
    }

    private void advanceClassicLevel() {
        while (levelCleared >= levelNeed()) {
            levelCleared = classicLevel <= 3 ? 0 : levelCleared - levelNeed();
            classicLevel++;
            levelText = Integer.toString(classicLevel);
            motion.level(levelText);
            dropTimer = classicLevel == 2 ? -ClassicRules.FIRST_PREVIEW_HOLD : 0;
            if (!previewReady) {
                preparePreviewRow();
                previewDelay = PREVIEW_SLIDE;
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

    private void emitParticle(Region image, float x, float y, float vx, float vy, float duration,
                              float start, float end, float r, float g, float b, boolean additive) {
        emitParticle(image, x, y, vx, vy, duration, start, end, r, g, b, additive, 0);
    }

    private void emitParticle(Region image, float x, float y, float vx, float vy, float duration,
                              float start, float end, float r, float g, float b, boolean additive, float delay) {
        if (mParticles.size() >= MAX_PARTICLES) return;
        Particle p = spareParticles.pollLast();
        if (p == null) p = new Particle();
        p.set(image, x, y, vx, vy, duration, start, end, r, g, b, additive);
        p.delay = delay;
        mParticles.add(p);
    }

    private void spawnClearFx(boolean[][] remove) {
        Region pixel = assets.white();
        int cells = 0;
        for (boolean[] column : remove) for (boolean hit : column) if (hit) cells++;
        if (classic) {
            classicBurst(remove, cells);
            return;
        }
        int rays = Math.min(8, (MAX_PARTICLES - mParticles.size()) / Math.max(1, cells));
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                float turn = visualRandom.nextFloat() * 0.4f;
                for (int ray = 0; ray < rays; ray++) {
                    double angle = turn + ray * Math.PI * 2 / rays;
                    float speed = ray % 2 == 0 ? 255 : 155;
                    emitParticle(pixel, cellCx(x), cellCy(y),
                            (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed,
                            0.23f, ray % 2 == 0 ? 8 : 5, 1, 1, 1, 1, true);
                }
            }
        }
    }

    private static final int[] PLUMES = {
            0x55bcff, 0x95ec3b, 0xff9826, 0xff87ce, 0xac82ff, 0xff6750, 0xffffff, 0xffdf54
    };

    private void classicBurst(boolean[][] remove, int cells) {
        Ui ui = assets.ui();
        if (ui == null || cells == 0) return;
        int budget = Math.min(5, (MAX_PARTICLES - mParticles.size()) / cells);
        if (budget == 0) return;
        // Emit the two texture passes separately, even on a board-wide chain.
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                Bird hit = grid[x][y];
                if (hit.burnAt >= 0) {
                    mSpecials.add(new SpecialFx(smoke, cellCx(x), cellCy(y), 0.28f, 1, false, hit.clearAt));
                    continue;
                }
                int rgb = PLUMES[BoardRules.colorOf(hit.val)];
                for (int i = 0; i < budget - 1; i++) {
                    float vx = (i % 2 == 0 ? 1 : -1) * (65 + visualRandom.nextFloat() * 185);
                    emitParticle(ui.feather, cellCx(x), cellCy(y), vx, -60 - visualRandom.nextFloat() * 195,
                            0.56f + visualRandom.nextFloat() * 0.32f, 0.24f, 0.11f,
                            (rgb >> 16) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, false, hit.clearAt);
                    mParticles.get(mParticles.size() - 1).feather = true;
                }
            }
        }
        if (star == null) return;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!remove[x][y]) continue;
                if (grid[x][y].burnAt >= 0) continue;
                float radius = grid[x][y].val >= POWER_BASE ? 115 : 48;
                emitParticle(star, cellCx(x), cellCy(y), 0, -55, 0.25f,
                        radius / Math.max(1, star.ow), 0.12f, 1, 0.97f, 0.76f, true, grid[x][y].clearAt);
            }
        }
    }

    private void beginClassicRow() {
        rowRandom.setSeed(nextRowSeed);
        nextRowSeed = rowRandom.nextLong();
    }

    private void riseRows(boolean repair) {
        if (dangerPending) return;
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
        if (classic) beginClassicRow();
        boolean moved = false;
        for (int x = 0; x < columns; x++) {
            int h = colHeight(x);
            if (h >= rows) continue;
            for (int y = rows - h - 1; y < rows - 1; y++) {
                grid[x][y] = grid[x][y + 1];
                if (grid[x][y] != null) grid[x][y].gy = y;
            }
            int value = classic ? ClassicRules.nextColor(rowRandom, classicLevel)
                    : x == specialColumn ? special : rnd.nextInt(COLORS);
            if (classic && consecutiveRefills > 1) {
                value = ClassicRules.quietColor(value, colorAt(x - 1, rows - 1),
                        colorAt(x, rows - 2), classicLevel);
            }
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
            if (!classic) Audio.sfx("Bird_add.ogg");
            if (!classic && density() < 0.34f) {
                riseTimer = Math.max(riseTimer, riseInterval() - 1.1f);
            }
            if (classic) {
                space = columns * rows - totalBirds();
                settleRow();
            } else if (hasMatch()) autoResolve();
            else if (challenge) schedulePlayabilityFix();
        } else {
            schedulePlayabilityFix();
        }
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
        float boardOffset = ClassicMotion.boardOffset(restartExit, restartEntry);
        g.setOffsetY(boardOffset);
        if (board != null) g.draw(board, boardX, boardY, boardW, boardH, 1f);
        if (classic && grass != null) g.draw(grass, 0, 912, 640, 88, 1f);
        // Keep the alert behind the birds so top-row colors remain readable during rescue.
        if (classic && state == PLAY) drawDanger(g);
        if (classic && previewReady) {
            for (int x = 0; x < columns; x++) {
                boolean retained = (retainedPreview & (1 << x)) != 0;
                if (!retained && previewDelay > PREVIEW_SLIDE) continue;
                Region r = x < previewColors.length ? birds[previewColors[x]] : null;
                if (r == null) continue;
                boolean active = incomingMask < 0 || previewWillDrop(x);
                float bob = active ? (float) Math.sin(mTime * 2.4f + x * 0.7f) * 2f : 0f;
                float scale = active ? birdScale : birdScale * 0.76f;
                float slide = retained ? 0 : 186f * previewDelay / PREVIEW_SLIDE;
                g.drawCentered2(r, cellCx(x), PREVIEW_Y + bob - slide, scale, scale, active ? 1f : 0.4f);
            }
        }

        // The new pile rises over the last half of the tree's travel.
        if (restartEntry > 0) g.setOffsetY(260 * Math.min(1, restartEntry / 0.55f));
        float shake = classic && dragging ? 0 : shakeT;
        float shX = shake > 0 ? (float) Math.sin(mTime * 54f) * 5.5f * shake : 0f;
        float shY = shake > 0 ? (float) Math.cos(mTime * 47f) * 4f * shake : 0f;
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
                if ((matchPending || autoAnticipation > 0) && b.matchGeneration == matchGeneration) {
                    matchPulse = (float) Math.sin(mTime * 42f + x * 1.7f + y * 2.3f);
                    float ramp = classic ? 1 - Math.min(1, (matchPending ? matchGrace : autoAnticipation) / ClassicRules.MATCH_SECONDS) : 1;
                    cx += matchPulse * (1 + 2 * ramp);
                    cy += (float) Math.cos(mTime * 37f + x * 2.1f + y * 1.3f) * 2.2f;
                    sc *= 1.04f + 0.04f * matchPulse;
                }
                // Compress at contact, keeping the feet on the stack and the aura centered.
                float squash = b.impact * 0.10f;
                cy += squash * cellH * 0.5f;
                float light = classic && matchPulse != 0f ? 0.04f + 0.07f * Math.abs(matchPulse) : 0;
                drawBirdValue(g, b, cx + dx, cy + dy, sc * (1 + squash), sc * (1 - squash), 1f, light);
                if (!classic && matchPulse != 0f) {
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

        if (vortex != null) {
            float shade = Math.min(1, Math.min(phaseT, clearDuration - phaseT) / 0.25f);
            g.drawTint(assets.white(), 0, 0, 640, 960, shade * 0.64f, 0.04f, 0.03f, 0.12f);
        }
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                Bird b = grid[x][y];
                if (b == null || !b.dying) continue;
                drawDying(g, b, b.x + shX, b.y + shY);
            }
        }

        if (!classic) drawHeld(g, shX, shY);

        if (selX >= 0 && hoverX >= 0 && hoverY >= 0 && hoverY < rows && glowCloud != null) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 10f);
            g.setAdditive(true);
            float gs = 1.55f + 0.12f * pulse;
            g.drawCentered2(glowCloud, cellCx(hoverX), cellCy(hoverY), gs, gs, 0.42f + 0.18f * pulse);
            g.setAdditive(false);
        }
        if (hintMove != null && glowCloud != null && (!classic || hoverX < 0)) {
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

        if (classic) {
            g.setOffsetY(boardOffset);
            drawTreeGauge(g);
            g.setOffsetY(0);
            drawClassicHud(g);
        }
        else if (challenge) GameplayUi.challengeHud(g, assets.ui(), mode, objective,
                Ui.accent(store.current().theme()), timeLeft, score, closing);
        else drawPandoraHud(g);


        if (!classic && comboShow > 0 && comboVal >= 2) {
            float a = Math.min(1f, comboShow * 2f);
            if (challenge) {
                assets.ui().centered(g, "Chain x" + comboVal, 320, 231, 25, Ui.PAPER);
            } else {
                if (lastCombo != comboVal) {
                    lastCombo = comboVal;
                    comboTextNumber = Integer.toString(comboVal);
                }
                String number = comboTextNumber;
                float digitW = measure(comboFont, number, 0.62f);
                float x0 = 320f - (digitW + 214f) / 2f;
                Region img = comboVal <= comboText.length ? comboText[comboVal - 1] : null;
                if (img != null) g.draw(img, x0 + digitW - 6f, 300, 224, 50, a);
                drawNumberLeft(g, comboFont, number, x0, 294, 0.62f, a);
            }
        }
        if (mode == GameMode.PANDORA && startBanner > 0) {
            float a = Math.min(1f, startBanner * 1.4f);
            Region start = assets.get(PLIST_STAGE, "pandora_start@2x.png");
            if (start != null) g.drawCentered(start, 320, 360, 1.0f, a);
        }

        if (restartExit == 0) drawPopups(g);
        if (!classic && !challenge) drawDanger(g);
        if (classic && state == PLAY && restartEntry < 0.62f) {
            drawClassicFeedback(g, shX, shY);
            drawHeld(g, shX, shY);
        }

        if (state == PAUSED) {
            float shade = Math.max(0, Math.min(1, (0.44f - restartExit) / 0.12f));
            g.drawTint(assets.white(), 0, 0, 640, 960, classic ? 0.73f * shade : 0.35f, 0f, 0f, 0f);
            if (classic) {
                g.setOffsetY(560 * Math.min(1, restartExit / 0.21f));
                drawClassicPause(g);
                g.setOffsetY(0);
            } else if (pausePanel != null) {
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

    private void drawHeld(Gfx g, float shX, float shY) {
        if (selX >= 0 && selY >= 0 && grid[selX][selY] != null) {
            Bird b = grid[selX][selY];
            float cx = dragging ? dragX : (classic ? b.x : cellCx(selX)) + shX;
            float cy = dragging ? dragY - DRAG_LIFT : (classic ? b.y : cellCy(selY)) + shY;
            if (classic && dragging) {
                float weight = gripWeight(dragX, dragY);
                cx += (b.x - downX) * weight;
                cy += (b.y - downY + DRAG_LIFT) * weight;
            }
            float pulse = 0.5f + 0.5f * (float) Math.sin(mTime * 10f);
            if (!dragging) cy -= 2.5f * pulse;
            if (glowCloud != null) {
                g.setAdditive(true);
                float gs = 2.45f + 0.15f * pulse;
                g.drawCentered2(glowCloud, cx, cy, gs, gs, 0.34f + 0.16f * pulse);
                g.setAdditive(false);
            }
            float sc = classic ? 1.04f : 1.18f + 0.03f * pulse;
            drawBirdValue(g, b, cx, cy, sc, sc, 1f);
        }
    }

    private boolean at(BoardRules.Cell cell, int x, int y) {
        return cell.x() == x && cell.y() == y;
    }

    private void drawBirdValue(Gfx g, Bird b, float cx, float cy, float sx, float sy, float alpha) {
        drawBirdValue(g, b, cx, cy, sx, sy, alpha, 0);
    }

    private void drawBirdValue(Gfx g, Bird b, float cx, float cy, float sx, float sy, float alpha, float light) {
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
            float scale = (sx + sy) * 0.5f;
            drawPowerBird(g, kind, color, cx, cy, sx, sy, alpha);
            if (!b.dying) drawBirthGlow(g, cx, cy, scale, alpha, b.birthGlow);
        } else if (val >= LETTER_BASE) {
            Region r = letterTiles[Math.min(letterTiles.length - 1, val - LETTER_BASE)];
            g.drawCentered2(r, cx, cy, 1.05f * sx, 1.05f * sy, alpha);
        } else if (val >= 0 && val < birds.length) {
            if (light > 0 && birds[val] != null) {
                // Brighten in the existing sprite batch, avoiding two blend switches per bird.
                float w = birds[val].ow * birdScale * sx, h = birds[val].oh * birdScale * sy;
                g.drawTint(birds[val], cx - w / 2, cy - h / 2, w, h, alpha, 1 + light, 1 + light, 1 + light);
            } else {
                g.drawCentered2(birds[val], cx, cy, birdScale * sx, birdScale * sy, alpha);
            }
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

    private void drawBirthGlow(Gfx g, float cx, float cy, float scale, float alpha, float remaining) {
        if (remaining <= 0) return;
        float life = remaining / BIRTH_GLOW_DURATION;
        g.setAdditive(true);
        g.drawCentered(glowCloud, cx, cy, scale * (1.35f + life), alpha * life);
        g.drawCentered(star, cx, cy, scale * (0.55f + life), alpha * life);
        g.setAdditive(false);
    }

    private void drawDying(Gfx g, Bird b, float cx, float cy) {
        float k = b.dieT;
        if (vortex != null && b.mergeTarget == null) {
            if (k >= 1) return;
            if (b.val >= POWER_BASE) {
                drawBirdValue(g, b, cx, cy, 1, 1, 0.85f);
                return;
            }
            float t = k;
            float x = cellCx(vortex.gx), y = cellCy(vortex.gy);
            float angle = t * t * 3.8f;
            float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
            float distance = 1 - t * t;
            float dx = (cx - x) * distance, dy = (cy - y) * distance;
            Region body = birds[b.val];
            if (body == null) return;
            float scale = birdScale * (1 - t * t * 0.90f);
            g.rotated(body, x + dx * c - dy * s, y + dx * s + dy * c - 125 * t * (1 - t),
                    body.ow * scale, body.oh * scale, angle, 1, 1, 1, 1);
            return;
        }
        if (classic && k >= 1) {
            // Another group may still be burning. Keep a completed merge visible
            // until the single compaction commits the new tile.
            if (b == b.mergeTarget) {
                for (PowerSpawn power : pendingPowers) {
                    if (!at(power.cell(), b.gx, b.gy)) continue;
                    float age = Math.max(0, phaseT - b.clearAt - CLEAR_DUR);
                    float scale = 1 + 0.22f * Math.max(0, 1 - age * 4.5f);
                    drawPowerBird(g, BoardRules.Power.of(power.tile()).ordinal(),
                            BoardRules.colorOf(power.tile()), cx, cy, scale, 1);
                    drawBirthGlow(g, cx, cy, scale, 1, BIRTH_GLOW_DURATION - age);
                    break;
                }
            }
            return;
        }
        if (classic && b.burnAt >= 0 && phaseT >= b.burnAt) {
            Region ash = burnt[BoardRules.colorOf(b.val)];
            if (ash != null) g.drawCentered(ash, cx, cy, birdScale * (1 - k), 1 - k);
            return;
        }
        if (classic && phaseT < b.clearAt) {
            drawBirdValue(g, b, cx, cy, 1, 1, 1);
            return;
        }
        if (b.mergeTarget != null) {
            float t = k * k * (3f - 2f * k);
            boolean anchor = b == b.mergeTarget;
            float scale = anchor ? 1f + 0.22f * t : 1f - 0.65f * t;
            drawBirdValue(g, b, cx + (b.mergeTarget.x - b.x) * t,
                    cy + (b.mergeTarget.y - b.y) * t, scale, scale, anchor ? 1f : 1f - t);
            return;
        }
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

        float light = Math.max(0, 1f - k / 0.55f) * 0.85f;
        drawBirdValue(g, b, px, py, s, s, a, classic ? light : 0);
        if (!classic && light > 0) drawWhiteFlash(g, b, px, py, s, light);
    }

    private void drawPowerBird(Gfx g, int kind, int color, float cx, float cy, float scale, float alpha) {
        drawPowerBird(g, kind, color, cx, cy, scale, scale, alpha);
    }

    private void drawPowerBird(Gfx g, int kind, int color, float cx, float cy, float sx, float sy, float alpha) {
        float scale = (sx + sy) * 0.5f;
        Region[] frames = powerFrames[Math.min(3, Math.max(0, kind))];
        int idx = (int) (mTime * 12f) % frames.length;
        Region aura = frames[idx];
        if (aura != null) {
            // A dark vortex disappears with additive blending on a bright board.
            boolean glow = !classic || kind != BoardRules.Power.VORTEX.ordinal();
            float size = scale * (classic ? 0.98f : 0.82f);
            if (glow) g.setAdditive(true);
            g.drawCentered2(aura, cx, cy, size, size, 0.95f * alpha);
            if (glow) g.setAdditive(false);
        }
        Region bird = birds[color];
        if (bird != null) g.drawCentered2(bird, cx, cy, birdScale * (classic ? sx : scale),
                birdScale * (classic ? sy : scale), alpha);
    }

    private void drawParticles(Gfx g) {
        boolean additiveOn = false;
        for (int i = 0; i < mParticles.size(); i++) {
            Particle p = mParticles.get(i);
            if (p.delay > 0 || p.img == null) continue;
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
            if (p.feather) {
                float angle = k * (p.vx > 0 ? 7 : -7) + p.max * 12;
                float flutter = (float) Math.sin(angle);
                g.rotated(p.img, p.x + 7 * flutter, p.y, w * (0.8f + 0.4f * flutter), h,
                        angle, Math.min(1, alpha * 2.2f), p.cr, p.cg, p.cb);
            } else {
                g.drawTint(p.img, p.x - w / 2f, p.y - h / 2f, w, h, alpha, p.cr, p.cg, p.cb);
            }
        }
        if (additiveOn) g.setAdditive(false);
    }

    private void drawSpecials(Gfx g) {
        boolean additiveOn = false;
        for (int i = 0; i < mSpecials.size(); i++) {
            SpecialFx fx = mSpecials.get(i);
            if (fx.frames == null || fx.frames.length == 0 || fx.t < 0) continue;
            if (fx.additive != additiveOn) {
                additiveOn = fx.additive;
                g.setAdditive(additiveOn);
            }
            int idx = Math.min(fx.frames.length - 1, (int) (fx.t / fx.dur * fx.frames.length));
            Region r = fx.frames[idx];
            if (classic && fx.frames == holeFx) {
                float scale = fx.scale * Math.min(1f, Math.min(fx.t, fx.dur - fx.t) / 0.24f);
                Region swirl = holeFx[(int) (fx.t * 26) % holeFx.length];
                if (swirl != null) g.rotated(swirl, fx.x, fx.y, swirl.ow * scale, swirl.oh * scale,
                        fx.t * 3.5f, 1, 1, 1, 1);
            } else if (r != null) {
                float y = fx.y + fx.travelY * fx.t / fx.dur;
                float alpha = fx.frames == smoke ? 1 - fx.t / fx.dur : 0.95f;
                if (classic && fx.frames == bombFx) {
                    float age = fx.t / fx.dur;
                    alpha *= Math.min(1, (1 - age) * 3.5f);
                    if (fx.ignition) alpha *= 0.62f * (1 - age);
                }
                g.drawCentered(r, fx.x, y, fx.scale, alpha);
            }
        }
        if (additiveOn) g.setAdditive(false);
    }

    private void drawBeams(Gfx g) {
        if (mBeams.isEmpty()) return;
        g.setAdditive(true);
        for (int i = 0; i < mBeams.size(); i++) {
            BeamFx beam = mBeams.get(i);
            if (beam.t < 0) continue;
            if (classic) {
                float strength = Math.min(1, Math.min(beam.t / 0.07f, (beam.dur - beam.t) / 0.20f));
                float w = cellW * strength;
                beamStrip(g, beam, w * 1.3f, 0.36f * strength, 0.15f, 0.65f);
                beamStrip(g, beam, w, 0.90f * strength, 0.76f, 0.94f);
                beamStrip(g, beam, w * 0.6f, 0.98f * strength, 1, 1);
                continue;
            }
            float a = Math.max(0f, 1f - beam.t / beam.dur);
            if (a <= 0f) continue;
            if (beam.vertical) {
                g.drawTint(assets.white(), beam.x - 22, 0, 44, 960, a * 0.55f, 1f, 1f, 1f);
            } else {
                g.drawTint(assets.white(), 0, beam.y - 16, 640, 32, a * 0.55f, 1f, 1f, 1f);
            }
        }
        g.setAdditive(false);
    }

    private void beamStrip(Gfx g, BeamFx beam, float width, float alpha, float r, float green) {
        float h = rows * cellH;
        if (beam.vertical) g.drawTint(assets.white(), beam.x - width / 2, gridBottom - h,
                width, h, alpha, r, green, 1);
        else g.drawTint(assets.white(), gridLeft, beam.y - width / 2,
                columns * cellW, width, alpha, r, green, 1);
    }

    private void drawPopups(Gfx g) {
        for (int i = 0; i < mPopups.size(); i++) {
            Popup p = mPopups.get(i);
            if (p.t < 0) continue;
            float k = Math.min(1f, p.t / (classic ? 1.5f : 1.05f));
            float inK = Math.min(1f, p.t / 0.14f);
            float s = 0.62f + 0.52f * easeOutBack(inK);
            if (p.t > 0.3f) s -= Math.min(0.12f, (p.t - 0.3f) * 0.4f);
            if (classic) s *= 0.43f;
            float a = Math.min(1f, (1f - k) / (classic ? 0.2f : 0.38f));
            float py = p.y - (classic ? 94f : 46f) * easeOut(k) - 8f;
            String str = p.text;
            float w = measure(timerFont, str, s);
            float px = p.x - w / 2f;
            if (classic) px = Math.max(8f, Math.min(632 - w, px));
            if (challenge) assets.ui().centered(g, "+" + str, p.x, py, 28 * s, Ui.PAPER);
            else if (classic) {
                drawNumberLeftTint(g, timerFont, str, px + 2, py + 3, s, a * 0.88f, 0.16f, 0.06f, 0.15f);
                drawNumberLeftTint(g, timerFont, str, px, py, s, a, 1f, 0.95f, 0.74f);
            } else {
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
        if (levelLabel != null) g.draw(levelLabel, 504, 16, 64, 20, 1f);
        int displayed = motion.displayedScore();
        if (lastScore != displayed) {
            lastScore = displayed;
            scoreText = Integer.toString(displayed);
        }
        drawNumberRight(g, menuScoreFont, levelText, 600, 14, 0.78f, 1f);
        drawNumberRight(g, menuScoreFont, scoreText, 602, 46, 1.05f, 1f);
        if (previewReady && previewDelay == 0 && !dangerPending) {
            float fraction = Math.max(0, dropTimer) / ClassicRules.dropInterval(classicLevel);
            assets.ui().block(g, gridLeft, 170, columns * cellW * fraction, 5,
                    fraction > 0.8f ? 0xff7546 : 0xffda7a, 0.92f);
        }
    }

    private boolean guidingFirstMove() {
        return learningClassic && classicLevel == 1 && !dangerPending;
    }

    String classicTip() {
        if (state != PLAY) return null;
        if (blockedTipTime > 0) return blockedReason;
        if (!guidingFirstMove() || busy()) return null;
        if (matchPending) return "Add more while they shake!";
        if (selX < 0) return hintMove == null ? null : "Drag the glowing bird to the star.";
        if (dragging && hoverX >= 0) return "Release to drop in the gold frame.";
        return hintMove != null ? "Drag to the star." : "Drag to a different column.";
    }

    private void blocked(Bird bird, String reason) {
        blockedBird = bird;
        blockedReason = reason;
        blockedTipTime = 1.8f;
        Audio.sfx("Bird_bounce.ogg");
    }

    String rescueLabel() {
        if (!dangerPending || matchPending || busy() || !ClassicRules.critical(space)) return null;
        int second = (int) Math.ceil(dangerTimer);
        if (second != lastRescueSecond || space != lastRescueSpace) {
            lastRescueSecond = second;
            lastRescueSpace = space;
            rescueText = "FREE " + (ClassicRules.SAFE_SPACES - space) + " MORE   " + second + "s";
        }
        return rescueText;
    }

    private void drawClassicFeedback(Gfx g, float shX, float shY) {
        Ui ui = assets.ui();
        String tip = classicTip();
        if (tip != null) {
            // With a preview row, put brief errors between Pause and Score.
            float center = previewReady ? 246 : 320;
            float width = previewReady ? 328 : 492;
            float top = previewReady ? 22 : 106;
            ui.rounded(g, center - width / 2, top, width, 52, 18,
                    blockedTipTime > 0 ? 0x8f2e21 : 0x163d34);
            ui.centered(g, tip, center, top + 12, previewReady ? 16 : 22, 0xffedbc);
        }
        String rescue = rescueLabel();
        if (rescue != null) {
            ui.rounded(g, 154, 178, 332, 52, 18, 0x90281a);
            ui.centered(g, rescue, 320, 186, 32, 0xffedbc);
        } else {
            motion.draw(g, dragging);
        }
        if (selX < 0 && (blockedBird != null || (guidingFirstMove() && hintMove != null))) {
            drawLiftMarkers(g, ui, shX, shY);
        }
        if (selX >= 0 && hoverX >= 0 && hoverY >= 0 && held != null) {
            float x = cellCx(hoverX), y = cellCy(hoverY);
            int color = BoardRules.colorOf(held.val);
            if (held.val >= POWER_BASE) {
                drawPowerBird(g, BoardRules.Power.of(held.val).ordinal(), color, x, y, 1f, 0.42f);
            } else {
                g.drawCentered(birds[color], x, y, birdScale, 0.42f);
            }
            ClassicUi.corners(g, ui, x, y, 36, 0xffdd61, false);
            ui.block(g, x - 20, y + 32, 40, 4, 0xffdd61, 1f);
        } else if (hintMove != null && hintTimer > 0 && guidingFirstMove()) {
            drawGuidedThrow(g, ui);
        } else if (hintMove != null && hintTimer > 0) {
            float t = selX >= 0 ? 1f : Math.min(1f, (3 - hintTimer) % 1f * 1.4f);
            BoardRules.Cell a = hintMove.from(), b = hintMove.to();
            float x = cellCx(a.x()) + (cellCx(b.x()) - cellCx(a.x())) * t;
            float y = cellCy(a.y()) + (cellCy(b.y()) - cellCy(a.y())) * t - 64 * t * (1 - t);
            if (star != null) g.drawCentered(star, x, y, 0.9f, 1f);
        }
    }

    private void drawLiftMarkers(Gfx g, Ui ui, float shX, float shY) {
        int[][] view = pickupView();
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                if (!ClassicRules.canLift(view, x, y)) continue;
                Bird bird = grid[x][y];
                boolean suggested = hintMove != null && at(hintMove.from(), x, y);
                ClassicUi.corners(g, ui, bird.x + shX, bird.y + shY, 35,
                        suggested ? 0xffdd61 : 0x81ffe0, !suggested);
            }
        }
        if (blockedBird != null && !blockedBird.dying
                && grid[blockedBird.gx][blockedBird.gy] == blockedBird
                && !ClassicRules.canLift(view, blockedBird.gx, blockedBird.gy)) {
            float x = blockedBird.x + shX, y = blockedBird.y + shY;
            ClassicUi.corners(g, ui, x, y, 35, 0xff6857, false);
            ui.rounded(g, x - 14, y + 4, 28, 28, 14, 0xa32115);
            ui.centered(g, "X", x, y + 3, 26, Ui.PAPER);
        }
    }

    private void drawGuidedThrow(Gfx g, Ui ui) {
        BoardRules.Cell from = hintMove.from(), to = hintMove.to();
        float x = cellCx(to.x()), y = cellCy(to.y());
        if (selX < 0) {
            // Keep the goal fixed. A moving dot on the arc shows which way to drag.
            float pulse = mTime * 0.85f % 1f;
            for (int i = 1; i <= 9; i++) {
                float t = i * 0.1f;
                float px = cellCx(from.x()) + (x - cellCx(from.x())) * t;
                float py = cellCy(from.y()) + (y - cellCy(from.y())) * t - 320 * t * (1 - t);
                float size = 4 + 5 * Math.max(0, 1 - Math.abs(pulse - t) * 6);
                ui.block(g, px - size / 2, py - size / 2, size, size, 0xffdf78, 0.95f);
            }
        }
        ClassicUi.corners(g, ui, x, y, 34, 0xffdd61, false);
        if (star != null) g.drawCentered(star, x, y, 1.6f, 1f);
    }

    private int levelNeed() {
        return ClassicRules.goal(classicLevel);
    }

    private void preparePreviewRow() {
        if (previewReady || classicLevel < 2) return;
        beginClassicRow();
        for (int x = 0; x < columns; x++) {
            int color = ClassicRules.nextColor(rowRandom, classicLevel);
            if ((retainedPreview & (1 << x)) == 0) previewColors[x] = color;
        }
        incomingMask = -1;
        previewReady = true;
    }

    boolean previewWillDrop(int column) {
        return incomingMask > 0 && (incomingMask & (1 << column)) != 0;
    }

    private void dropPreviewRow() {
        if (!previewReady || state != PLAY) return;
        int mask = incomingMask;
        // Keep full-column birds on their perch (111.23, 141.97 and 152.20 s).
        // Rescue-only skips can still reroll to avoid repeating an impossible row.
        retainedPreview = 0;
        for (int x = 0; x < columns; x++) {
            if (colHeight(x) == rows) retainedPreview |= 1 << x;
        }
        previewReady = false;
        if (mask == 0) {
            preparePreviewRow();
            return;
        }
        for (int x = 0; x < columns; x++) {
            if ((mask & (1 << x)) == 0) continue;
            int landing = rows - 1 - colHeight(x);
            space--;
            Bird bird = newBird(previewColors[x], x, landing);
            bird.incoming = true;
            bird.y = PREVIEW_Y;
            bird.vy = 0f;
            grid[x][landing] = bird;
        }
        shakeT = Math.max(shakeT, 0.35f);
        Audio.sfx("Bird_droped.ogg");
        idleTime = 0;
        hintMove = null;
        settleRow();
        var groups = BoardRules.matches(tiles());
        if (!groups.isEmpty()) {
            incomingGroups = groups;
            waitingForCascade = true;
            matchGeneration++;
            motion.cancelCounts();
        }
        preparePreviewRow();
        previewDelay = 0.9f + PREVIEW_SLIDE;
    }

    // A row splits across uneven stacks. Only settled destinations are connected.
    // The first contact starts the wave. Later groups retain their own visual offset.
    private void checkContacts() {
        boolean pending = false;
        for (var group : incomingGroups) {
            var first = group.get(0);
            if (grid[first.x()][first.y()].matchGeneration == matchGeneration) continue;
            boolean landed = true;
            for (var cell : group) {
                Bird b = grid[cell.x()][cell.y()];
                // A held bird reserves its slot until release. Keep the queued-move
                // priority of normal cascades and never block the wave on a held sprite.
                if (b.incoming && !(b == held && dragging)) landed = false;
            }
            if (!landed) {
                pending = true;
                continue;
            }
            if (autoAnticipation == 0) {
                autoAnticipation = ClassicRules.MATCH_SECONDS;
                automaticGroups = incomingGroups;
                Audio.sfx("Bird_vibration.ogg");
            }
            for (var cell : group) {
                Bird b = grid[cell.x()][cell.y()];
                b.matchGeneration = matchGeneration;
                b.matchLag = ClassicRules.MATCH_SECONDS - autoAnticipation;
            }
            if (group.size() >= 4) {
                motion.addCount(group, gridLeft, gridBottom, cellW);
                Audio.sfx("Bird_add.ogg");
            }
        }
        if (!pending) incomingGroups = null;
    }

    private void drawTreeGauge(Gfx g) {
        if (gaugeBar == null) return;
        float x = 62f, y = 190f, fullW = 520f, h = 22f;
        float f = motion.progress();
        f = Math.max(0.003f, f);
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
        boolean topRow = classic ? ClassicRules.warning(space) : maxH() >= rows - 1;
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
            if (!classic) g.drawTint(wp, 0, 0, 640, 960, 0.10f + 0.10f * pulse, 1f, 0f, 0f);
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
        if (confirmingDiscard) {
            Ui ui = assets.ui();
            g.drawTint(assets.white(), 0, 0, 640, 960, 0.5f, 0f, 0f, 0f);
            ClassicUi.panel(g, ui);
            ui.centered(g, "SAVE FAILED", 320, 251, 42, 0xffdf80);
            ui.centered(g, "SCORE " + result.score(), 320, 324, 32, Ui.PAPER);
            ui.centered(g, "Leaving may lose this score.", 320, 380, 26, Ui.PAPER);
            ClassicUi.button(g, ui, ClassicUi.RETRY_SAVE, "RETRY SAVE", 0x99de91);
            ClassicUi.button(g, ui, ClassicUi.LEAVE_UNSAVED, "LEAVE UNSAVED", 0xffba83);
            return;
        }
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
            if (overT >= 0.8f && saving.getNow(false)) {
                String caption = (newBest ? "NEW BEST   " : "") + "MAX COMBO  x" + result.maxCombo();
                assets.ui().centered(g, caption, 320, 610, 25, 0xffdf80);
            }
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
        if (state == OVER) {
            if (!saving.isDone()) return this;
            if (!classic || saving.getNow(false)) return new MenuScene();
            confirmingDiscard = !confirmingDiscard;
            return this;
        }
        if (restartPending() || restartEntry > 0) return this;
        if (showHelp || confirmingRestart) {
            confirmingRestart = false;
            restartRequested = false;
            showHelp = false;
            return this;
        }
        if (closing) return this;
        setPaused(state == PLAY);
        return this;
    }

    // Points are awarded before PH_CLEAR. Save the compacted board with its new powers,
    // so resuming mid-animation can never award the same group twice.
    private ClassicSave snapshotClassic() {
        int[][] board = new int[columns][rows];
        ClassicSave.Throw[] moves = new ClassicSave.Throw[queuedThrows.size()];
        for (int x = 0; x < columns; x++) {
            java.util.Arrays.fill(board[x], BoardRules.EMPTY);
            int write = rows - 1;
            for (int y = rows - 1; y >= 0; y--) {
                Bird bird = grid[x][y];
                if (bird == null) continue;
                int value = bird.val;
                if (bird.dying) {
                    value = BoardRules.EMPTY;
                    for (PowerSpawn spawn : pendingPowers) {
                        if (at(spawn.cell(), x, y)) value = spawn.tile();
                    }
                    if (value == BoardRules.EMPTY) continue;
                }
                if (bird.targetColumn >= 0) {
                    moves[queuedThrows.indexOf(bird)] = new ClassicSave.Throw(x, write, bird.targetColumn);
                }
                board[x][write--] = value;
            }
        }
        float remaining = Math.min(ClassicRules.COMBO_SECONDS, Math.max(0, comboDeadline - mTime));
        return new ClassicSave(board, previewColors.clone(), classicLevel, levelCleared, score, popBirds,
                maxCombo, chain, elapsed, remaining, dropTimer, refillTimer,
                consecutiveRefills, dangerPending ? dangerTimer : 0, phase != PH_IDLE,
                matchPending ? matchGrace : autoAnticipation, matchPendingTotal, java.util.Arrays.asList(moves),
                nextRowSeed, playedClear);
    }

    private void restoreClassic(ClassicSave save) {
        learningClassic = learningClassic && save.level() == 1 && save.score() == 0;
        continuingSave = true;
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                int value = save.board()[x][y];
                grid[x][y] = value == BoardRules.EMPTY ? null : newBird(value, x, y);
            }
        }
        classicLevel = save.level();
        levelText = Integer.toString(classicLevel);
        playedClear = save.playedClear();
        nextRowSeed = save.nextRowSeed();
        levelCleared = save.progress();
        score = save.score();
        popBirds = save.removed();
        maxCombo = save.maxCombo();
        chain = save.chain();
        elapsed = save.elapsed();
        comboDeadline = mTime + save.comboRemaining();
        previewColors = save.preview();
        previewReady = classicLevel >= 2;
        dropTimer = save.dropTimer();
        refillTimer = save.refillTimer();
        consecutiveRefills = save.refills();
        space = columns * rows - totalBirds();
        dangerTimer = save.rescue();
        dangerPending = dangerTimer > 0;
        motion.reset(Math.min(1f, levelCleared / (float) levelNeed()), score);
        phase = save.resolving() ? PH_FALL : PH_IDLE;
        // A checkpoint taken during the clear already contains its compacted board.
        // Wrap now, before a cascade can add progress for the following level.
        if (playedClear) advanceClassicLevel();
        if (save.grace() > 0) {
            if (save.resolving()) {
                stepResolve();
                autoAnticipation = save.grace();
            } else {
                beginMatchGrace();
                chain = save.chain();
                matchGrace = save.grace();
                matchPendingTotal = save.pendingTime();
            }
            motion.resumeCount(save.grace());
        }
        for (ClassicSave.Throw move : save.throwsInFlight()) {
            Bird bird = grid[move.x()][move.y()];
            bird.targetColumn = move.target();
            queuedThrows.add(bird);
        }
        if (!queuedThrows.isEmpty()) planThrows();
        state = PAUSED;
        Audio.setPaused(true);
    }

    private boolean restartPending() {
        return restartRequested && (!checkpoint.isDone() || checkpoint.getNow(false));
    }

    private void drawClassicPause(Gfx g) {
        if (!showHelp && !confirmingRestart && !continuingSave) {
            pauseMenu.draw(g, this, store.current().sound(), restartRequested ? null : checkpoint);
            return;
        }
        Ui ui = assets.ui();
        ClassicUi.panel(g, ui);
        if (showHelp) {
            ui.centered(g, "HOW TO PLAY", 320, 219, 40, 0xffdf80);
            ui.centered(g, "A bird needs an empty space", 320, 270, 24, Ui.PAPER);
            ui.centered(g, "above, below, left or right.", 320, 298, 24, Ui.PAPER);
            ui.centered(g, "Drag to another column.", 320, 337, 24, Ui.PAPER);
            ui.centered(g, "The gold frame shows the drop.", 320, 365, 24, 0xffdf80);
            ui.centered(g, "Join 3 or more of one color.", 320, 394, 24, Ui.PAPER);
            for (int i = 0; i < 4; i++) {
                float x = 146 + i * 116;
                drawPowerBird(g, i, i + 1, x, 466, 0.92f, 1f);
                ui.centered(g, (i + 4) + "+", x, 515, 24, 0xffdf80);
            }
            ui.centered(g, "Match powers by color.", 320, 547, 25, Ui.PAPER);
            ui.centered(g, "Bright previews drop next.", 320, 592, 25, Ui.PAPER);
            ui.centered(g, "Keep " + ClassicRules.SAFE_SPACES + " spaces free.", 320, 627, 25, 0xffdf80);
            ClassicUi.button(g, ui, ClassicUi.EXIT, "BACK", 0xffce77);
        } else if (confirmingRestart) {
            ui.centered(g, "START OVER?", 320, 266, 42, 0xffdf80);
            if (restartPending()) {
                ui.centered(g, "Starting new game...", 320, 355, 27, Ui.PAPER);
                return;
            }
            ui.centered(g, restartRequested ? "Could not clear save." : "This run will be lost.",
                    320, 355, 27, Ui.PAPER);
            ClassicUi.button(g, ui, ClassicUi.HELP, "KEEP PLAYING", 0x99de91);
            ClassicUi.button(g, ui, ClassicUi.RESTART, restartRequested ? "RETRY NEW GAME" : "NEW GAME", 0xffba83);
        } else {
            pauseMenu.drawSaved(g, this, classicLevel, score);
        }
    }

    private void requestRestart() {
        checkpoint = store.saveClassic(null);
        restartRequested = true;
        pauseAfterRestart = false;
    }

    private Scene classicPauseTouch(int action, float x, float y) {
        if (restartPending()) return null;
        if (showHelp) {
            if (tap(action, x, y, ClassicUi.EXIT) == 0) showHelp = false;
            return null;
        }
        if (confirmingRestart) {
            int choice = tap(action, x, y, ClassicUi.HELP, ClassicUi.RESTART);
            if (choice == 0) {
                confirmingRestart = false;
                restartRequested = false;
            }
            if (choice == 1) requestRestart();
            return null;
        }
        int button = pauseMenu.touch(this, action, x, y, continuingSave);
        if (button < 0) return null;
        Audio.sfx("buttonclick.ogg");
        switch (button) {
            case 0 -> setPaused(false);
            case 1 -> showHelp = true;
            case 2 -> {
                if (soundChange == null) soundChange = store.toggleSound();
            }
            case 3 -> {
                if (continuingSave) confirmingRestart = true;
                else requestRestart();
            }
            case 4 -> {
                if (checkpoint == null || checkpoint.getNow(false)) return new MenuScene();
                if (checkpoint.isDone()) checkpoint = store.saveClassic(snapshotClassic());
            }
        }
        return null;
    }

    @Override
    boolean samplesDrag() { return classic && state == PLAY && restartEntry == 0; }

    @Override
    boolean needsFrames() {
        return state != PAUSED || soundChange != null || restartPending()
                || (checkpoint != null && !checkpoint.isDone());
    }

    @Override
    void suspend() {
        if (!classic) return;
        if (restartPending()) pauseAfterRestart = true;
        else if (state == PLAY) {
            restartEntry = 0;
            setPaused(true);
        }
        else if (state == PAUSED && !restartRequested && checkpoint != null
                && checkpoint.isDone() && !checkpoint.getNow(false)) {
            checkpoint = store.saveClassic(snapshotClassic());
        }
    }

    private void setPaused(boolean paused) {
        continuingSave = false;
        if (paused) {
            cancelSelection();
            if (classic) checkpoint = store.saveClassic(snapshotClassic());
        }
        Audio.setPaused(paused);
        state = paused ? PAUSED : PLAY;
    }

    @Override
    public Scene onTouch(int action, float x, float y) {
        if (restartEntry > 0) return null;
        if (action == MotionEvent.ACTION_CANCEL) {
            cancelSelection();
            tap(action, x, y);
            return null;
        }
        if (state == OVER) {
            if (confirmingDiscard) {
                int choice = tap(action, x, y, ClassicUi.RETRY_SAVE, ClassicUi.LEAVE_UNSAVED);
                if (choice == 1) return new MenuScene();
                if (choice == 0) {
                    confirmingDiscard = false;
                    saving = store.settle(result);
                }
                return null;
            }
            if (overT < 0.8f || !saving.isDone()) return null;
            int button = classicGameOver != null
                    ? tap(action, x, y, CLASSIC_RESULT_QUIT, CLASSIC_RESULT_RESTART)
                    : tap(action, x, y, Ui.LEFT, Ui.RIGHT);
            if (button < 0) return null;
            Audio.sfx("buttonclick.ogg");
            if (button == 0) {
                if (!classic || saving.getNow(false)) return new MenuScene();
                confirmingDiscard = true;
                return null;
            }
            if (saving.getNow(false)) reset();
            else saving = store.settle(result);
            return null;
        }
        if (state == PAUSED) {
            if (classic) return classicPauseTouch(action, x, y);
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

        if (action != MotionEvent.ACTION_MOVE && tap(action, x, y, GameplayUi.PAUSE) == 0) {
            Audio.sfx("pausebuttonclick.ogg");
            setPaused(true);
            return null;
        }

        int gx = cellX(x), gy = cellY(y);
        if (action == MotionEvent.ACTION_DOWN) {
            cancelSelection();
            if (!classic && !valid(gx, gy)) return null;
            Bird picked = classic ? visibleBirdAt(x, y) : grid[gx][gy];
            if (picked == null || picked.dying) return null;
            gx = picked.gx;
            gy = picked.gy;
            if (BoardRules.colorOf(picked.val) < 0) return null;
            if (!pickable(gx, gy)) {
                if (classic) {
                    blocked(picked, "No gap! Try a marked bird.");
                }
                return null;
            }
            downX = x;
            downY = y;
            idleTime = 0;
            blockedTipTime = 0;
            blockedBird = null;
            if (!classic || hintMove == null || !at(hintMove.from(), gx, gy)) {
                hintMove = null;
                hintTimer = 0;
            }
            selX = gx;
            selY = gy;
            held = picked;
            dragX = x;
            dragY = y;
            dragging = false;
        } else if (action == MotionEvent.ACTION_MOVE && selX >= 0) {
            dragX = x;
            dragY = y;
            dragging = classic ? dragging || Math.abs(x - downX) > 8 || Math.abs(y - downY) > 8
                    : Math.abs(x - cellCx(selX)) > 10 || Math.abs(y - cellCy(selY)) > 10;
            previewThrow(throwColumn(x));
        } else if (action == MotionEvent.ACTION_UP && selX >= 0) {
            int tgt = throwColumn(x);
            if (classic && Math.abs(x - downX) > 8) dragging = true;
            if (dragging && throwLanding(tgt) >= 0) {
                if (busy()) {
                    if (classic) {
                        launchBird(held, x, y);
                        held.targetColumn = tgt;
                        queuedThrows.add(held);
                        planThrows();
                        cancelSelection();
                    } else {
                        pendingSrc = selX;
                        pendingTgt = tgt;
                        pendingBird = grid[selX][selY];
                        throwFromX = dragX;
                        throwFromY = dragY;
                    }
                    return null;
                }
                launchBird(held, classic ? x : dragX, classic ? y : dragY);
                applyThrow(selX, selY, tgt);
            } else if (classic && dragging && held != null) {
                launchBird(held, x, y);
                held.vy = 0;
                blocked(null, !valid(tgt, 0) ? "Keep the drop inside the board."
                        : tgt == selX ? "Drop in a different column." : "That column is full.");
            }
            cancelSelection();
        }
        return null;
    }

    private boolean pickable(int x, int y) {
        return classic ? ClassicRules.canLift(pickupView(), x, y) : BoardRules.canPick(boardView(), x, y);
    }

    private int[][] pickupView() {
        int[][] view = boardView();
        for (int i = 0; i < queuedThrows.size(); i++) {
            Bird bird = queuedThrows.get(i);
            view[bird.gx][bird.gy] = BoardRules.EMPTY;
        }
        return view;
    }

    /** Tiles as the player sees them: birds already flying out of a clear no longer block a grab. */
    private int[][] boardView() {
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Bird bird = grid[x][y];
                scratch[x][y] = bird == null || bird.dying ? BoardRules.EMPTY : bird.val;
            }
        }
        return scratch;
    }

    private Bird visibleBirdAt(float x, float y) {
        // Logical cells move immediately. During flight the player still sees the old position.
        Bird nearest = null;
        float best = Float.POSITIVE_INFINITY;
        for (Bird[] column : grid) {
            for (Bird b : column) {
                if (b == null || b.dying || b.targetColumn >= 0) continue;
                float dx = b.x - x, dy = b.y - y;
                if (Math.abs(dx) > cellW * 0.5f || Math.abs(dy) > cellH * 0.5f) continue;
                float distance = dx * dx + dy * dy;
                if (distance < best) {
                    best = distance;
                    nearest = b;
                }
            }
        }
        return nearest;
    }

    private int throwColumn(float x) {
        int target = cellX(x);
        if (classic && hoverX >= 0 && valid(target, 0) && target != selX
                && Math.abs(x - cellCx(hoverX)) < cellW * 0.58f) return hoverX;
        return target;
    }

    private void previewThrow(int target) {
        hoverY = throwLanding(target);
        hoverX = hoverY >= 0 ? target : -1;
    }

    private int throwLanding(int target) {
        if (!valid(target, 0) || target == selX) return -1;
        return queuedThrows.isEmpty() ? landingAfterClear(target) : freeRow[target];
    }

    private void planThrows() {
        for (int x = 0; x < columns; x++) freeRow[x] = landingAfterClear(x);
        // Reserve in release order. A cascade can consume a source or replace it with a power.
        for (int i = 0; i < queuedThrows.size();) {
            Bird bird = queuedThrows.get(i);
            if (bird.dying || freeRow[bird.targetColumn] < 0) {
                bird.targetColumn = -1;
                queuedThrows.remove(i);
            } else {
                freeRow[bird.gx]++;
                freeRow[bird.targetColumn]--;
                i++;
            }
        }
        // A later grab from below an earlier throw lowers its final landing.
        for (int i = queuedThrows.size() - 1; i >= 0; i--) {
            Bird bird = queuedThrows.get(i);
            bird.targetRow = ++freeRow[bird.targetColumn];
        }
        for (int i = 0; i < queuedThrows.size(); i++) freeRow[queuedThrows.get(i).targetColumn]--;
    }

    private void commitThrows() {
        for (int i = 0; i < queuedThrows.size(); i++) {
            Bird bird = queuedThrows.get(i);
            moveBird(bird, bird.targetColumn);
            bird.targetColumn = -1;
        }
        queuedThrows.clear();
        resyncHeld();
        finishThrow();
    }

    private int landingAfterClear(int target) {
        if (!classic || phase != PH_CLEAR) return rows - 1 - colHeight(target);

        // Queued throws land after compaction. Each new power keeps one cleared cell.
        int landing = rows - 1;
        for (Bird b : grid[target]) if (b != null && !b.dying) landing--;
        for (int i = 0; i < pendingPowers.size(); i++) {
            if (pendingPowers.get(i).cell().x() == target) landing--;
        }
        return landing;
    }

    // Preserve an off-center grip for the first part of a drag without adding input lag.
    private float gripWeight(float x, float y) {
        float distance = Math.max(Math.abs(x - downX), Math.abs(y - downY));
        return Math.max(0f, 1f - distance / cellW);
    }

    private void launchBird(Bird bird, float fromX, float fromY) {
        if (classic) {
            float weight = gripWeight(fromX, fromY);
            fromX += (bird.x - downX) * weight;
            fromY += (bird.y - downY + DRAG_LIFT) * weight - DRAG_LIFT;
        }
        bird.x = fromX;
        bird.y = fromY;
        bird.vx = 0f;
        bird.vy = -80f;
        bird.impact = 0;
    }

    private void applyThrow(int src, int srcY, int tgt) {
        if (!valid(src, srcY) || !valid(tgt, 0) || tgt == src) return;
        Bird bird = grid[src][srcY];
        if (bird == null || bird.dying) return;
        if (colHeight(tgt) >= rows) return;
        moveBird(bird, tgt);
        finishThrow();
    }

    private void moveBird(Bird bird, int tgt) {
        int src = bird.gx;
        int landing = rows - 1 - colHeight(tgt);
        grid[src][bird.gy] = null;
        compactColumn(src);
        grid[tgt][landing] = bird;
        bird.gx = tgt;
        bird.gy = landing;
    }

    private void finishThrow() {
        Audio.sfx(classic ? "Bird_droped.ogg" : "Bird_add.ogg");
        if (classic) {
            incomingMask = -1;
            consecutiveRefills = 0;
        }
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
        launchBird(bird, throwFromX, throwFromY);
        applyThrow(src, y, tgt);
    }

    private void cancelSelection() {
        if (classic && selX >= 0) {
            hintMove = null;
            hintTimer = 0;
        }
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
        return classic ? boardView() : BoardRules.read(columns, rows, this::colorAt);
    }

    private BoardRules.Move findHintMove() {
        int[][] base = boardView();
        if (classic) return ClassicRules.hint(base, true);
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

    private boolean hasMatch() {
        return classic ? ClassicRules.hasMatch(boardView()) : !BoardRules.matches(tiles()).isEmpty();
    }

    private void endGame() {
        if (state == OVER) return;
        state = OVER;
        overT = 0f;
        cancelSelection();
        tap(MotionEvent.ACTION_CANCEL, 0, 0);
        int level = mode == GameMode.FROST ? objective.wave() : classic ? classicLevel : collection.level();
        result = new RunResult(runId, mode, score, level, maxCombo, collection.collected(),
                collection.coins(), popBirds, (int) elapsed, objective.won());
        if (classic) {
            List<Integer> previous = store.current().scores(mode);
            newBest = score > 0 && (previous.isEmpty() || score > previous.get(0));
        }
        saving = store.settle(result);
        Audio.sfx("event_alert.ogg");
        Audio.setPaused(true);
    }
}
