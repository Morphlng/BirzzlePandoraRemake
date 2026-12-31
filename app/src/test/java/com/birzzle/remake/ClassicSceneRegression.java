package com.birzzle.remake;

import android.content.SharedPreferences;
import android.view.MotionEvent;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Real touch, simulation and persistence paths. No Activity, GL context or audio device. */
public final class ClassicSceneRegression {
    private static final Assets NO_TEXTURES = new Assets(null) {
        @Override public Region white() { return null; }
        @Override public Region get(String plist, String frame) { return null; }
        @Override public Region texture(String path) { return null; }
        @Override Ui ui() { return null; }
    };

    public static void main(String[] args) {
        recordedClassic();
        recordedBursts();
        linkedFire();
        rowContacts();
        previewClock();
        levelDuringCascade();
        heldGap();
        menuNavigation();
        pauseNavigation();
        openingRoundTrips();
        openingPacing(false);
        openingPacing(true);
        firstGameGuidance();
        resumeGuidance();
        invalidMoveFeedback();
        sampledDrag();
        quickRegrab();
        regrabAboveBoard();
        releaseNearBoundary();
        matchTiming();
        replaceTriple();
        comboTiming();
        queuedComboDuringFire();
        gravityDuringFire();
        gravityDuringVortex();
        mixedOpeningCombo();
        queuedThrow(3);
        queuedThrow(4);
        dragThroughClear();
        rapidThrows();
        throwAcrossCascade();
        cascadeTakesQueuedSource();
        overlappingPowers();
        simultaneousOpening();
        motionScenarios();
        incomingRow();
        lastMomentRescue();
        settlement();
        failedCheckpoint();
        retryWhenBackgrounded();
        failedEditsStayUncommitted();
        restartDuringWrite();
        restartMotion();
        failedSettlement();
        System.out.println("Classic scene input, checkpoint, rescue and settlement checks passed.");
    }

    private static final class Disk {
        final Map<String, Object> data = new HashMap<>();
        final ArrayDeque<Runnable> writes = new ArrayDeque<>();
        boolean delayed;
        boolean failCommit;

        // Only the SharedPreferences methods used by GameStore are supported.
        GameStore open() {
            var memory = new HashMap<>(data);
            var preferences = (SharedPreferences) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{SharedPreferences.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "getInt", "getLong", "getBoolean", "getString" -> memory.getOrDefault(args[0], args[1]);
                        case "edit" -> editor(memory);
                        default -> throw new AssertionError(method);
                    });
            return new GameStore(preferences, task -> {
                if (delayed) writes.addLast(task);
                else task.run();
            });
        }

        private Object editor(Map<String, Object> memory) {
            var pending = new HashMap<String, Object>();
            return Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{SharedPreferences.Editor.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "putInt", "putLong", "putBoolean", "putString" -> pending.put((String) args[0], args[1]);
                            case "remove" -> pending.put((String) args[0], null);
                            case "commit" -> {
                                pending.forEach((key, value) -> {
                                    if (value == null) memory.remove(key);
                                    else memory.put(key, value);
                                });
                                if (failCommit) return false;
                                data.clear();
                                data.putAll(memory);
                                return true;
                            }
                            default -> throw new AssertionError(method);
                        }
                        return proxy;
                    });
        }

        void seed(int[][] board, boolean falling) {
            var run = new ClassicSave(board, new int[7], 1, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, falling, 0, 0, List.of(), 345L, false);
            check(open().saveClassic(run).join(), "seed checkpoint");
        }

        PandoraScene resume() {
            var scene = new PandoraScene(GameMode.CLASSIC, new Random(17));
            var store = open();
            check(store.savedClassic() != null, "readable checkpoint");
            scene.enter(NO_TEXTURES, store);
            scene.onBack();
            return scene;
        }
    }

    private static void advance(PandoraScene scene, int frames) {
        for (int i = 0; i < frames; i++) scene.update(1f / 60, 1d / 60);
    }

    private static float x(int column) { return 61 + (column + 0.5f) * 74.5f; }
    private static float y(int row) { return 912 - (8.5f - row) * 74.5f; }

    private static int[][] fourRows() {
        int[][] board = BoardRules.read(7, 9, (x, y) -> y < 5 ? BoardRules.EMPTY : (x + 2 * y) % 6);
        board[3][5] = 7;
        return board;
    }

    private static PandoraScene recording(Disk disk, int level, int progress, int score, String... rows) {
        return recordingWithChain(disk, level, progress, score, 0, rows);
    }

    private static PandoraScene recordingWithChain(Disk disk, int level, int progress, int score, int chain,
                                                    String... rows) {
        int[][] board = BoardRules.read(7, 9, (x, y) -> {
            if (y < 9 - rows.length) return BoardRules.EMPTY;
            char c = rows[y + rows.length - 9].charAt(x);
            return switch (c) {
                case '-' -> BoardRules.EMPTY;
                case 'E' -> BoardRules.Power.tileFor(2, 4);
                case 'S' -> BoardRules.Power.tileFor(0, 5);
                case 'B' -> BoardRules.Power.tileFor(0, 4);
                case 'P' -> BoardRules.Power.tileFor(3, 4);
                default -> c - '0';
            };
        });
        var run = new ClassicSave(board, new int[]{1, 3, 2, 2, 3, 0, 1}, level, progress, score,
                0, chain, chain, 0, 0, 0, 0, 0, 0, ClassicRules.hasMatch(board), 0, 0, List.of(), 345L, false);
        check(disk.open().saveClassic(run).join(), "recording fixture");
        return disk.resume();
    }

    private static void recordedClassic() {
        // Classic-target 105.4 s. Orange from column 1 lands above the glowing orange in 6.
        var disk = new Disk();
        var scene = recording(disk, 3, 0, 42100,
                "-----E2", "2----13", "2--1-01", "0-03012", "2332310");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(5));
        scene.onTouch(MotionEvent.ACTION_UP, x(5), y(3));
        advance(scene, 65);
        scene.suspend();
        var blast = disk.open().savedClassic();
        check(blast.score() == 42900 && blast.removed() == 5 && blast.progress() == 5,
                "orange blast: score=" + blast.score() + ", removed=" + blast.removed()
                        + ", progress=" + blast.progress());
        check(blast.board()[5][6] == 0 && blast.board()[6][6] == 1 && blast.board()[4][7] == 0,
                "retain both birds below the burst and the left blue");
        scene.onBack();
        advance(scene, 45);
        scene.suspend();
        check(disk.open().savedClassic().refills() == 1, "one bottom row after 22 falls to 17");

        // 113.4–116.9 s. Side pickup under an orange, then an L-shaped green four.
        scene = recording(disk, 3, 0, 42900,
                "-----0-", "2--1-01", "0--3012", "2332310", "0201221");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(6));
        scene.onTouch(MotionEvent.ACTION_MOVE, x(2), y(3));
        scene.onTouch(MotionEvent.ACTION_UP, x(5), y(3));
        advance(scene, 108);
        scene.suspend();
        var triple = disk.open().savedClassic();
        check(triple.score() == 43100 && triple.board()[0][6] == 2 && triple.refills() == 0,
                "side lift, source gravity and no refill at 21");
        scene.onBack();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
        scene.onTouch(MotionEvent.ACTION_UP, x(5), y(5));
        advance(scene, 62);
        scene.suspend();
        var four = disk.open().savedClassic();
        check(four.board()[6][5] == BoardRules.Power.tileFor(1, 4) && four.board()[5][7] == -1,
                "merge into column seven above the orange");
        check(four.score() == 43700 && four.maxCombo() == 2 && four.progress() == 7,
                "200 then 600 for a linked four");

        // Two independent fours. The topmost row wins, with a rightward tie at 30 s.
        scene = recording(disk, 1, 0, 800, "13---3-", "13---11", "003--20", "3213211", "0322302");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(5), y(4));
        scene.onTouch(MotionEvent.ACTION_UP, x(2), y(5));
        advance(scene, 65);
        scene.suspend();
        var pink = disk.open().savedClassic();
        check(pink.score() == 1200 && pink.board()[1][5] == BoardRules.Power.tileFor(3, 4),
                "10.6 s: pink four falls onto the blue in column two");
        scene = recording(disk, 1, 0, 2700, "-----2-", "----21-", "0322302", "2003123", "1231032");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(5), y(4));
        scene.onTouch(MotionEvent.ACTION_UP, x(3), y(5));
        advance(scene, 65);
        scene.suspend();
        var orange = disk.open().savedClassic();
        check(orange.score() == 3100 && orange.board()[4][5] == BoardRules.Power.tileFor(2, 4),
                "30.8 s: orange four merges above the pink in column five");

        // 3.82–5.0 s. Both triples shake together before the two 300 labels appear.
        scene = recording(disk, 1, 0, 0, "1221003", "1323011", "0031120");
        advance(scene, 48);
        scene.suspend();
        check(disk.open().savedClassic().score() == 0, "automatic triples have anticipation");
        scene.onBack();
        advance(scene, 22);
        scene.suspend();
        var pair = disk.open().savedClassic();
        check(pair.score() == 600 && pair.progress() == 6 && pair.maxCombo() == 2,
                "two simultaneous triples at the same rate");
    }

    private static void recordedBursts() {
        var disk = new Disk();
        var pink = recordingWithChain(disk, 1, 0, 1900, 2,
                "3P---2-", "32--21-", "0322302", "2003123");
        advance(pink, 65);
        pink.suspend();
        var saved = disk.open().savedClassic();
        check(saved.score() == 2700 && saved.removed() == 4, "25.5 s: two 400 awards");
        var orange = recordingWithChain(disk, 1, 0, 3300, 1,
                "----2--", "----2--", "----E1-", "----30-", "-3-3123", "1231032", "0123201");
        advance(orange, 65);
        orange.suspend();
        saved = disk.open().savedClassic();
        check(saved.score() == 4800 && saved.removed() == 6, "38.7 s: five 300 awards");
    }

    private static void linkedFire() {
        for (int hz : new int[]{30, 60, 120}) {
            var disk = new Disk();
            var scene = recording(disk, 1, 18, 3700,
                    "----1--", "2---1--", "1S-E3B-", "2321131", "0323010");
            scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(6));
            scene.onTouch(MotionEvent.ACTION_UP, x(2), y(5));
            for (int i = 0; i < hz * 1.4; i++) scene.update(1f / hz, 1d / hz);
            check(scene.clearStart(2, 6) == 0 && scene.clearStart(1, 7) > 0.18f
                    && scene.clearStart(1, 6) > 0.2f && scene.clearStart(0, 8) > 1.5f,
                    "31.83 s: star, diagonal, relay, charred birds at " + hz);
            scene.suspend();
            var during = disk.open().savedClassic();
            check(during.score() == 5500 && during.removed() == 9 && during.board()[5][6] == 200,
                    "34.2 s: two sets of 900, untouched blue star at " + hz + " " + during);
            var resumed = disk.resume();
            scene.onBack();
            for (var play : new PandoraScene[]{scene, resumed}) {
                for (int i = 0; i < hz * 2; i++) play.update(1f / hz, 1d / hz);
                play.suspend();
                check(disk.open().savedClassic().score() == 5500, "no double fire award " + hz);
            }
            var blue = recordingWithChain(disk, 1, 0, 5900, 1,
                    "-----0-", "-----0-", "-----B-", "2---33-", "1---11-", "31-3232", "02-2131");
            for (int i = 0; i < hz * 1.16; i++) blue.update(1f / hz, 1d / hz);
            check(blue.clearStart(5, 4) == 0 && blue.clearStart(5, 5) < blue.clearStart(4, 5),
                    "51.73 s: adjacent before diagonal at " + hz);
            blue.suspend();
            check(disk.open().savedClassic().score() == 7100, "blue star awards four 300s");
        }
    }

    private static void rowContacts() {
        // 121.43 s. The three pink previews split. The green four lands first.
        String[] rows = {"2------", "1-----2", "2-----0", "10--2-3",
                "31--1-1", "03-3201", "1132132", "3202303"};
        int[][] board = BoardRules.read(7, 9, (x, y) -> y == 0 || rows[y - 1].charAt(x) == '-'
                ? BoardRules.EMPTY : rows[y - 1].charAt(x) - '0');
        for (int hz : new int[]{30, 60, 120}) {
            var disk = new Disk();
            var scene = nearDrop(disk, board, new int[]{3, 3, 3, 2, 1, 1, 1});
            for (int i = 0; i < hz * 0.24; i++) scene.update(1f / hz, 1d / hz);
            scene.suspend();
            check(disk.open().savedClassic().grace() == 0, "no unsupported pink match");
            scene.onBack();
            for (int i = 0; i < hz * 1.1; i++) scene.update(1f / hz, 1d / hz);
            check(scene.clearStart(2, 6) > scene.clearStart(5, 5), "offset the two counts " + hz);
            scene.suspend();
            var saved = disk.open().savedClassic();
            check(saved.removed() == 8 && saved.score() == 1200 && saved.board()[0][0] == 3,
                    "two independent fours at " + hz + " " + saved);
            scene.onBack();
            for (int i = 0; i < hz * 2; i++) scene.update(1f / hz, 1d / hz);
            scene.suspend();
            saved = disk.open().savedClassic();
            check(saved.score() == 2200 && saved.removed() == 14 && saved.dropTimer() > 3,
                    "124.6 s: two more triples, next row clock kept running");
        }
    }

    private static void previewClock() {
        var disk = new Disk();
        var scene = recording(disk, 1, 47, 5500, "1------", "0------", "0------",
                "0113021", "2321032", "3210321", "2103210", "1032103");
        advance(scene, 180);
        scene.suspend();
        var after = disk.open().savedClassic();
        check(after.level() == 2 && after.dropTimer() < -12, "level two lead-in saved");
        scene = disk.resume();
        advance(scene, 22 * 60);
        scene.suspend();
        var before = disk.open().savedClassic();
        check(before.dropTimer() > 8 && before.dropTimer() < 10.2f, "lead-in resumes");
        scene.onBack();
        advance(scene, 120);
        scene.suspend();
        var dropped = disk.open().savedClassic();
        check(dropped.dropTimer() < 1 && dropped.nextRowSeed() != before.nextRowSeed(),
                "first preview drops after roughly 25 seconds");
    }

    private static void levelDuringCascade() {
        for (int checkpoint : new int[]{48, 65, 104}) {
            var disk = new Disk();
            var scene = recording(disk, 1, 47, 5500, "1------", "0------", "0------",
                    "0113021", "2321032", "3210321", "2103210", "1032103");
            advance(scene, checkpoint);
            scene.suspend();
            var resumed = disk.resume();
            scene.onBack();
            for (var play : new PandoraScene[]{scene, resumed}) {
                advance(play, 153 - checkpoint);
                play.suspend();
                var saved = disk.open().savedClassic();
                check(saved.score() == 6000 && saved.level() == 2 && saved.progress() == 3
                                && saved.chain() == 2 && saved.removed() == 6,
                        "carry cascade into next level exactly once at frame " + checkpoint + " " + saved);
            }
        }
    }

    private static void heldGap() {
        var canceled = new Disk();
        var held = recording(canceled, 3, 0, 42900,
                "-----0-", "2--1-01", "0--3012", "2332310", "0201221");
        var initial = canceled.open().savedClassic().board();
        held.onTouch(MotionEvent.ACTION_DOWN, x(0), y(6));
        held.onTouch(MotionEvent.ACTION_MOVE, x(3), y(3));
        advance(held, 25);
        held.onTouch(MotionEvent.ACTION_CANCEL, 0, 0);
        advance(held, 25);
        held.suspend();
        check(Arrays.deepEquals(initial, canceled.open().savedClassic().board()),
                "cancel returns the stack without a throw");

        var disk = new Disk();
        var scene = recording(disk, 3, 0, 42900,
                "-----0-", "2--1-01", "0--3012", "2332310", "0201221");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(6));
        scene.onTouch(MotionEvent.ACTION_MOVE, x(3), y(3));
        advance(scene, 25);
        scene.onTouch(MotionEvent.ACTION_UP, x(5), y(3));
        // The orange above the blue is already at row 6 on the release frame.
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(6));
        scene.onTouch(MotionEvent.ACTION_UP, x(2), y(4));
        scene.suspend();
        check(disk.open().savedClassic().board()[2][6] == 2, "source closes while held");
    }

    private static void sampledDrag() {
        var disk = new Disk();
        disk.seed(fourRows(), false);
        var scene = disk.resume();
        check(scene.samplesDrag() && !new PandoraScene(GameMode.PANDORA).samplesDrag(),
                "sample moves only in Classic");
        var sample = new DragSample();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
        for (int i = 0; i < 1000; i++) sample.offer(x(i % 7), y(i % 9));
        sample.offer(x(0), y(4));
        check(sample.poll() && sample.x == x(0) && sample.y == y(4), "last position wins");
        scene.onTouch(MotionEvent.ACTION_MOVE, sample.x, sample.y);
        check(!sample.poll(), "consume once per frame");
        scene.onTouch(MotionEvent.ACTION_UP, (x(0) + x(1)) / 2 + 2, y(4));
        scene.suspend();
        check(disk.open().savedClassic().board()[0][4] == 7, "release uses the most recent preview");
    }

    private static void quickRegrab() {
        for (boolean touchVisibleBird : new boolean[]{true, false}) {
            var disk = new Disk();
            disk.seed(fourRows(), false);
            var scene = disk.resume();
            scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
            scene.onTouch(MotionEvent.ACTION_UP, x(0), y(1));
            advance(scene, 2);
            scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(touchVisibleBird ? 1 : 4));
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(2));
            scene.suspend();
            int[][] board = disk.open().savedClassic().board();
            check(board[touchVisibleBird ? 6 : 0][4] == 7, "regrab only at the visible position");
        }
    }

    private static void regrabAboveBoard() {
        var disk = new Disk();
        disk.seed(fourRows(), false);
        var scene = disk.resume();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(-1));
        advance(scene, 2);
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(-1));
        scene.onTouch(MotionEvent.ACTION_UP, x(6), y(2));
        scene.suspend();
        check(disk.open().savedClassic().board()[6][4] == 7, "grab a visible bird above the board");
    }

    private static void releaseNearBoundary() {
        for (int offset : new int[]{2, 15}) {
            var disk = new Disk();
            disk.seed(fourRows(), false);
            var scene = disk.resume();
            scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
            scene.onTouch(MotionEvent.ACTION_MOVE, x(0), y(4));
            scene.onTouch(MotionEvent.ACTION_UP, (x(0) + x(1)) / 2 + offset, y(4));
            scene.suspend();
            int[][] board = disk.open().savedClassic().board();
            check(board[offset == 2 ? 0 : 1][4] == 7, "retain preview on jitter but accept a real crossing");
        }
    }

    private static PandoraScene startTriple(Disk disk) {
        int[][] board = fourRows();
        board[0][5] = board[0][6] = board[4][5] = 7;
        board[6][5] = board[6][6] = board[2][5] = 6;
        disk.seed(board, false);
        var scene = disk.resume();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(4));
        return scene;
    }

    private static void matchTiming() {
        float baseline = 0;
        for (int source : new int[]{-1, 5, 4}) {
            var disk = new Disk();
            var scene = startTriple(disk);
            advance(scene, 35);
            if (source >= 0) {
                scene.onTouch(MotionEvent.ACTION_DOWN, x(source), y(5));
                scene.onTouch(MotionEvent.ACTION_UP, x(source == 5 ? 6 : 0), y(0));
            }
            advance(scene, 12);
            scene.suspend();
            var saved = disk.open().savedClassic();
            if (source == -1) {
                baseline = saved.grace();
                check(baseline > 0 && baseline < 0.5f, "triple countdown in progress");
            } else if (source == 5) {
                check(saved.board()[6][4] == 3, "unrelated throw accepted");
                check(saved.grace() == baseline, "unrelated flight must not stall triple");
            } else {
                check(saved.board()[0][3] == 7 && saved.grace() > 0.8f, "extend grace for fourth bird");
                scene.onBack();
                advance(scene, 100);
                scene.suspend();
                check(disk.open().savedClassic().score() == ClassicRules.points(4, 1), "award extended match");
            }
        }
    }

    private static void replaceTriple() {
        var disk = new Disk();
        int[][] board = fourRows();
        board[0][5] = board[0][6] = board[6][5] = board[6][6] = 7;
        disk.seed(board, false);
        var scene = disk.resume();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(4));
        advance(scene, 48);
        scene.suspend();
        float before = disk.open().savedClassic().grace();
        check(before > 0 && before < 0.25f, "first triple nearly due");
        scene.onBack();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(4));
        scene.onTouch(MotionEvent.ACTION_UP, x(6), y(4));
        scene.suspend();
        var replacement = disk.open().savedClassic();
        check(replacement.board()[6][4] == 7 && replacement.grace() == 0.85f,
                "replacement triple has its own extension window");
        scene.onBack();
        advance(scene, 90);
        scene.suspend();
        check(disk.open().savedClassic().score() == 200, "score only the surviving triple");
    }

    private static void comboTiming() {
        for (boolean inTime : new boolean[]{true, false}) {
            var disk = new Disk();
            var scene = startTriple(disk);
            advance(scene, 130);
            scene.suspend();
            var first = disk.open().savedClassic();
            check(first.score() == 200 && first.comboRemaining() > 0, "first clear opens combo window");
            scene = disk.resume();
            advance(scene, (int) (first.comboRemaining() * 60) + (inTime ? -3 : 3));
            // Accept input on the same frame as resume, including an expired window.
            scene.suspend();
            scene = disk.resume();
            scene.onTouch(MotionEvent.ACTION_DOWN, x(2), y(5));
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(0));
            advance(scene, 12);
            scene.suspend();
            scene = disk.resume();
            advance(scene, 54);
            scene.suspend();
            var second = disk.open().savedClassic();
            check(second.score() == (inTime ? 500 : 400) && second.maxCombo() == (inTime ? 2 : 1),
                    "combo determined at release across resume, inTime=" + inTime + ", score=" + second.score());
        }
    }

    // A variation on the 31.83 s relay. Column four loses three supports early.
    // Column one still has two burnt birds. The last column is ready for a six.
    private static PandoraScene fireWithThrow(Disk disk, int hz) {
        var scene = recording(disk, 1, 0, 0, "---46--", "2--71--", "1SE53-6", "2321136", "0323010");
        for (int i = 0; i < hz * 1.65; i++) scene.update(1f / hz, 1d / hz);
        return scene;
    }

    private static void queuedComboDuringFire() {
        for (int hz : new int[]{30, 60, 120}) {
            var disk = new Disk();
            var scene = fireWithThrow(disk, hz);
            scene.onTouch(MotionEvent.ACTION_DOWN, x(4), y(4));
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(5));
            scene.suspend();
            var saved = disk.open().savedClassic();
            check(saved.score() == 2400 && saved.throwsInFlight().size() == 1,
                    "release during fire before compaction " + saved);
            var reloaded = disk.resume();
            scene.onBack();
            for (var play : new PandoraScene[]{scene, reloaded}) {
                for (int i = 0; i < 3 * hz; i++) play.update(1f / hz, 1d / hz);
                play.suspend();
                var after = disk.open().savedClassic();
                check(after.score() == 2800 && after.maxCombo() == 3 && after.throwsInFlight().isEmpty(),
                        "queued triple retains the fire combo at " + hz + " Hz, got " + after.score());
            }
        }
    }

    private static void gravityDuringFire() {
        for (int hz : new int[]{30, 60, 120}) {
            var disk = new Disk();
            var scene = fireWithThrow(disk, hz);
            // Pick up by rendered position, before the last charred cells disappear.
            scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(7));
            scene.onTouch(MotionEvent.ACTION_UP, x(1), y(6));
            scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(5));
            scene.onTouch(MotionEvent.ACTION_UP, x(1), y(5));
            scene.suspend();
            var moves = disk.open().savedClassic().throwsInFlight();
            check(moves.equals(List.of(new ClassicSave.Throw(3, 7, 1), new ClassicSave.Throw(0, 7, 1))),
                    "early support removal and delayed burn tracked independently at " + hz + " " + moves);

            scene = fireWithThrow(disk, hz);
            scene.onTouch(MotionEvent.ACTION_DOWN, x(4), y(6));
            scene.onTouch(MotionEvent.ACTION_MOVE, x(5), y(3));
            scene.onTouch(MotionEvent.ACTION_UP, x(5), y(3));
            for (int i = 0; i < hz / 4; i++) scene.update(1f / hz, 1d / hz);
            scene.onTouch(MotionEvent.ACTION_DOWN, x(4), y(5));
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(5));
            scene.suspend();
            moves = disk.open().savedClassic().throwsInFlight();
            check(moves.equals(List.of(new ClassicSave.Throw(4, 6, 5), new ClassicSave.Throw(4, 4, 6))),
                    "queued release leaves no floating stack at " + hz + " " + moves);
        }
    }

    private static void gravityDuringVortex() {
        var disk = new Disk();
        int[][] board = BoardRules.read(7, 9, (x, y) ->
                x > 1 || y < 2 ? BoardRules.EMPTY : (x + 2 * y) % 6);
        board[0][6] = board[0][7] = 7;
        board[0][8] = BoardRules.Power.tileFor(7, 7);
        disk.seed(board, true);
        var scene = disk.resume();
        // Even the latest inward spiral ends by 1.83 s. The effect lasts 2.52 s.
        advance(scene, 207);
        scene.onTouch(MotionEvent.ACTION_DOWN, x(1), y(8));
        scene.onTouch(MotionEvent.ACTION_UP, x(3), y(2));
        scene.suspend();
        var saved = disk.open().savedClassic();
        check(saved.removed() == 13 && saved.throwsInFlight().equals(List.of(new ClassicSave.Throw(1, 8, 3))),
                "survivor falls through vanished vortex cells before the backdrop fades " + saved);
    }

    private static void mixedOpeningCombo() {
        // target_gameplay 8.17–11.73 s. Five blues, four blues, four oranges,
        // followed by the orange triple made by the falling columns.
        var disk = new Disk();
        var scene = recording(disk, 1, 0, 0, "2022102", "1010002", "0002322");
        advance(scene, 65);
        scene.suspend();
        var first = disk.open().savedClassic();
        check(first.score() == 3200 && first.chain() == 3
                        && first.board()[1][8] == BoardRules.Power.tileFor(0, 5),
                "count all three groups and keep fire in column two " + first);
        scene.onBack();
        advance(scene, 80);
        scene.suspend();
        var next = disk.open().savedClassic();
        check(next.score() == 3700 && next.maxCombo() == 4, "fourth link is worth 500 " + next);
    }

    private static void openingRoundTrips() {
        for (int seed = 0; seed < 100; seed++) {
            var disk = new Disk();
            var original = new PandoraScene(GameMode.CLASSIC, new Random(seed));
            var store = disk.open();
            if (seed % 2 == 1) rankPlayer(store);
            original.enter(NO_TEXTURES, store);
            advance(original, seed);
            original.suspend();
            var restored = disk.resume();
            original.onBack();
            // Seed 59 reaches another refill near 8 s. Compare through the
            // same full opening window used by openingPacing.
            advance(original, 720);
            original.suspend();
            var expected = disk.open().savedClassic();
            advance(restored, 720);
            restored.suspend();
            var actual = disk.open().savedClassic();
            check(actual != null && expected != null && !actual.resolving() && !expected.resolving()
                    && actual.score() == expected.score() && actual.progress() == expected.progress()
                    && actual.nextRowSeed() == expected.nextRowSeed()
                    && Arrays.deepEquals(actual.board(), expected.board()), "opening resume seed " + seed);
        }
    }

    private static void openingPacing(boolean ranked) {
        int automatic = 0, multiple = 0, peakScore = 0, latestHint = 0, direct = 0, large = 0;
        for (int seed = 0; seed < 1000; seed++) {
            var disk = new Disk();
            var scene = new PandoraScene(GameMode.CLASSIC, new Random(seed));
            var store = disk.open();
            if (ranked) rankPlayer(store);
            scene.enter(NO_TEXTURES, store);
            int frames = 0;
            // Each automatic triple now spends 0.85 s shaking. Seed 410 chains six clears.
            while (frames < (ranked ? 720 : 600) && scene.classicTip() == null) {
                advance(scene, 1);
                frames++;
            }
            latestHint = Math.max(latestHint, frames);
            scene.suspend();
            var first = disk.open().savedClassic();
            check(!first.resolving() && first.level() == 1, "bounded opening before player input " + seed + " " + first);
            for (int[] column : first.board()) for (int tile : column) {
                if (tile >= BoardRules.POWER && BoardRules.Power.of(tile).ordinal() >= 2) large++;
            }
            if (first.score() > 0) automatic++;
            if (first.maxCombo() > 1 || first.level() > 1) multiple++;
            if (ClassicRules.hint(first.board(), false) != null) direct++;
            else check(ClassicRules.hint(first.board(), true) != null, "playable settled opening " + seed);
            peakScore = Math.max(peakScore, first.score());
        }
        System.out.println("1000 openings: ranked=" + ranked + ", automatic=" + automatic
                + ", multiple=" + multiple + ", peakScore=" + peakScore + ", direct=" + direct);
        if (ranked) {
            check(automatic > 0 && automatic < 1000 && multiple > 0, "varied opening waves");
            check(large > 0, "natural openings can leave higher powers");
            return;
        }
        check(automatic == 0 && direct == 1000, "first clear belongs to the player");
        check(latestHint <= 45, "first move visible within 0.75 seconds");
    }

    private static void firstGameGuidance() {
        for (int seed = 0; seed < 100; seed++) {
            var disk = new Disk();
            var scene = new PandoraScene(GameMode.CLASSIC, new Random(seed));
            scene.enter(NO_TEXTURES, disk.open());
            for (int i = 0; i < 600 && scene.classicTip() == null; i++) advance(scene, 1);
            check(scene.classicTip() != null, "first hint after opening " + seed);
            scene.suspend();
            var initial = disk.open().savedClassic();
            scene.onBack();
            if (seed == 0) {
                scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(8));
                check(scene.classicTip().contains("gap"), "explain blocked grab");
                scene.onTouch(MotionEvent.ACTION_UP, x(3), y(8));
            }
            var move = ClassicRules.hint(initial.board(), false);
            var to = move.to();
            scene.onTouch(MotionEvent.ACTION_DOWN, x(move.from().x()), y(move.from().y()));
            advance(scene, 190);
            check(scene.classicTip().contains("star"), "hold destination beyond hint timeout");
            scene.onTouch(MotionEvent.ACTION_MOVE, x(to.x()), y(to.y()));
            check(scene.classicTip().contains("Release"), "drop cue");
            scene.onTouch(MotionEvent.ACTION_UP, x(to.x()), y(to.y()));
            check(scene.classicTip().contains("shake"), "first player match " + seed);
            advance(scene, 480);
            check(scene.classicTip() == null, "retire tips after player match");
            scene.suspend();
            check(disk.open().savedClassic().score() > initial.score(), "guided move scores " + seed);
        }
        var disk = new Disk();
        var store = disk.open();
        rankPlayer(store);
        var veteran = new PandoraScene(GameMode.CLASSIC, new Random(17));
        veteran.enter(NO_TEXTURES, store);
        for (int i = 0; i < 600; i++) {
            advance(veteran, 1);
            check(veteran.classicTip() == null, "skip tutorial for ranked player");
        }
    }

    private static void rankPlayer(GameStore store) {
        store.settle(new RunResult(store.nextRun(), GameMode.CLASSIC, 200, 1, 1, 0, 0, 3, 60, false)).join();
    }

    private static void resumeGuidance() {
        var disk = new Disk();
        var scene = new PandoraScene(GameMode.CLASSIC, new Random(27));
        scene.enter(NO_TEXTURES, disk.open());
        advance(scene, 360);
        check(scene.classicTip().contains("star"), "fresh launch plays and keeps the first hint visible");
        scene.suspend();
        check(scene.classicTip() == null, "background pauses");
        var save = disk.open().savedClassic();
        var loaded = new PandoraScene(GameMode.CLASSIC, new Random(28));
        loaded.enter(NO_TEXTURES, disk.open());
        advance(loaded, 240);
        check(loaded.classicTip() == null, "restored game waits for Continue");
        press(loaded, PauseMenu.CONTINUE);
        advance(loaded, 15);
        check(loaded.classicTip().contains("star"), "retain guidance after an early save");
        loaded.suspend();
        check(disk.open().savedClassic().elapsed() - save.elapsed() < 0.26, "no clock drift while paused");
    }

    private static void invalidMoveFeedback() {
        var disk = new Disk();
        rankPlayer(disk.open());
        int[][] board = fourRows();
        for (int y = 0; y < 5; y++) board[0][y] = (2 * y) % 6;
        disk.seed(board, false);
        var scene = disk.resume();
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(8));
        check(scene.classicTip().contains("gap"), "explain a blocked grab even after tutorial");
        scene.onTouch(MotionEvent.ACTION_UP, x(6), y(4));
        advance(scene, 120);
        check(scene.classicTip() == null, "temporary cue");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(5));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(1));
        check(scene.classicTip().contains("full"), "explain a full destination");
        scene.suspend();
        check(Arrays.deepEquals(board, disk.open().savedClassic().board()), "invalid drags preserve the board");
    }

    private static void queuedThrow(int size) {
        int[][] board = BoardRules.read(7, 9, (x, y) ->
                x == 0 || y >= 4 ? (x + 2 * y) % 6 : BoardRules.EMPTY);
        for (int y = 0; y < size; y++) board[0][y] = 6;
        board[3][4] = 7;
        var disk = new Disk();
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 65);
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(4));
        scene.onTouch(MotionEvent.ACTION_MOVE, x(0), y(2));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(2));
        scene.suspend();
        var checkpoint = disk.open().savedClassic();
        check(checkpoint.throwsInFlight().equals(List.of(new ClassicSave.Throw(3, 4, 0))), "throw into clearing full column");
        check(checkpoint.score() == ClassicRules.points(size, 1), "award the group before compaction");
        var reloaded = disk.resume();
        scene.onBack();
        advance(scene, 120);
        scene.suspend();
        var uninterrupted = disk.open().savedClassic();
        advance(reloaded, 120);
        reloaded.suspend();
        var restored = disk.open().savedClassic();
        check(Arrays.deepEquals(uninterrupted.board(), restored.board()), "restored board after compaction");
        check(restored.board()[0][2] == 7 && restored.throwsInFlight().isEmpty(), "apply queued throw once");
        check(restored.score() == checkpoint.score() && uninterrupted.score() == restored.score(),
                "do not award a cleared group twice");
        if (size == 4) check(restored.board()[0][3] == BoardRules.Power.tileFor(6, 4), "preserve power");
    }

    private static void dragThroughClear() {
        for (int hz : new int[]{30, 60, 120}) {
            int[][] board = BoardRules.read(7, 9, (x, y) ->
                    x == 0 || y >= 4 ? (x + 2 * y) % 6 : BoardRules.EMPTY);
            for (int y = 0; y < 4; y++) board[0][y] = 6;
            board[3][4] = 7;
            board[4][4] = 6;
            var disk = new Disk();
            disk.seed(board, true);
            var scene = disk.resume();
            advance(scene, 65);
            scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(4));
            scene.onTouch(MotionEvent.ACTION_UP, x(0), y(0));
            scene.onTouch(MotionEvent.ACTION_DOWN, x(4), y(4));
            scene.onTouch(MotionEvent.ACTION_MOVE, x(6), y(1));
            for (int i = 0; i < hz / 5; i++) scene.update(1f / hz, 1d / hz);
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(2));
            scene.update(1f / hz, 1d / hz);
            scene.suspend();
            var after = disk.open().savedClassic();
            check(after.throwsInFlight().isEmpty() && after.board()[0][2] == 7,
                    "release as soon as the power column compacts at " + hz);
            check(after.board()[6][3] == 6 && after.board()[4][4] == BoardRules.EMPTY,
                    "retain a second drag started during the clear at " + hz);
            check(after.score() == 400 && after.board()[0][3] == BoardRules.Power.tileFor(6, 4),
                    "preserve the newly formed power and score");
        }
    }

    private static void rapidThrows() {
        for (int hz : new int[]{30, 60, 120}) {
            int[][] board = BoardRules.read(7, 9, (x, y) ->
                    x == 0 || y >= 4 ? (x + 2 * y) % 6 : BoardRules.EMPTY);
            for (int y = 0; y < 4; y++) board[0][y] = 6;
            board[3][4] = 7;
            var disk = new Disk();
            disk.seed(board, true);
            var scene = disk.resume();
            advance(scene, 65);
            // All four releases arrive before one render. Only three slots will open.
            for (int src : new int[]{3, 4, 5, 6}) {
                scene.onTouch(MotionEvent.ACTION_DOWN, x(src), y(4));
                scene.onTouch(MotionEvent.ACTION_UP, x(0), y(1));
            }
            scene.suspend();
            var mid = disk.open().savedClassic();
            check(mid.throwsInFlight().size() == 3, "reserve only free slots");
            var restored = disk.resume();
            scene.onBack();
            for (var play : new PandoraScene[]{scene, restored}) {
                for (int i = 0; i < hz / 5; i++) play.update(1f / hz, 1d / hz);
                play.suspend();
                var end = disk.open().savedClassic();
                check(end.throwsInFlight().isEmpty() && end.score() == 400, "drain batch once");
                check(end.board()[0][3] == BoardRules.Power.tileFor(6, 4), "leave room for power");
                for (int src = 3; src <= 5; src++) {
                    check(end.board()[0][5 - src] == board[src][4]
                            && end.board()[src][4] == BoardRules.EMPTY, "release order at " + hz);
                }
                check(end.board()[6][4] == board[6][4], "full destination returns last bird");
            }
        }
    }

    private static void throwAcrossCascade() {
        int[][] board = BoardRules.read(7, 9, (x, y) ->
                y >= (x == 0 ? 1 : 4) ? (x + 2 * y) % 6 : BoardRules.EMPTY);
        board[0][2] = board[0][3] = board[0][4] = 6;
        // The top bird drops next to a pair after the first clear.
        board[0][1] = board[1][4] = board[2][4] = 7;
        board[3][4] = 6;
        var disk = new Disk();
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 65);
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(4));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(1));
        advance(scene, 12);
        scene.suspend();
        var mid = disk.open().savedClassic();
        check(mid.throwsInFlight().equals(List.of(new ClassicSave.Throw(3, 4, 0))) && mid.score() == 200, "natural match has priority over queued throw");
        scene = disk.resume();
        advance(scene, 120);
        scene.suspend();
        var settled = disk.open().savedClassic();
        check(settled.throwsInFlight().isEmpty() && settled.board()[0][4] == 6 && settled.score() == 500
                && settled.maxCombo() == 2, "finish cascade then commit throw once");
    }

    private static void cascadeTakesQueuedSource() {
        int[][] board = BoardRules.read(7, 9, (x, y) ->
                y >= (x == 0 ? 1 : 4) ? (x + 2 * y) % 6 : BoardRules.EMPTY);
        board[0][2] = board[0][3] = board[0][4] = 6;
        board[0][1] = board[1][4] = board[2][4] = 7;
        board[3][4] = 6;
        var disk = new Disk();
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 65);
        for (int src : new int[]{1, 3}) {
            scene.onTouch(MotionEvent.ACTION_DOWN, x(src), y(4));
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(1));
        }
        scene.suspend();
        check(disk.open().savedClassic().throwsInFlight().size() == 2, "both birds released");
        scene = disk.resume();
        advance(scene, 130);
        scene.suspend();
        var after = disk.open().savedClassic();
        check(after.score() == 500 && after.removed() == 6 && after.throwsInFlight().isEmpty(),
                "cascade wins and consumes one queued source");
        check(after.board()[6][3] == 6 && after.board()[6][2] == BoardRules.EMPTY
                && after.board()[1][4] == BoardRules.EMPTY, "reclaim consumed reservation");
    }

    private static void simultaneousOpening() {
        // Three visible rows at 4.55 s in the Classic playtest, before replenishment.
        String[] rows = {"0322011", "3330101", "3302111"};
        var disk = new Disk();
        disk.seed(BoardRules.read(7, 9, (x, y) ->
                y < 6 ? BoardRules.EMPTY : rows[y - 6].charAt(x) - '0'), true);
        var scene = disk.resume();
        advance(scene, 65);
        scene.suspend();
        var saved = disk.open().savedClassic();
        check(saved.progress() == 13 && saved.score() == 5700 && saved.maxCombo() == 2,
                "score the simultaneous six and seven separately in one wave");
        int pink = 0, green = 0;
        for (int[] column : saved.board()) {
            for (int tile : column) {
                if (tile == BoardRules.Power.tileFor(3, 6)) pink++;
                if (tile == BoardRules.Power.tileFor(1, 7)) green++;
            }
        }
        check(pink == 1 && green == 1 && saved.board()[1][8] == BoardRules.Power.tileFor(3, 6)
                        && saved.board()[6][8] == BoardRules.Power.tileFor(1, 7),
                "5.79 s: pink and green powers remain in columns two and seven");
    }

    private static void motionScenarios() {
        for (int hz : new int[]{30, 60, 120}) {
            for (int n = 4; n <= 7; n++) {
                var disk = new Disk();
                int[][] board = BoardRules.read(7, 9, (x, y) ->
                        y < 4 ? BoardRules.EMPTY : (x + 2 * y) % 6);
                for (int x = 0; x < n; x++) board[x][4] = 7;
                disk.seed(board, true);
                var scene = disk.resume();
                for (int i = 0; i < hz / 2; i++) scene.update(1f / hz, 1d / hz);
                scene.suspend();
                check(disk.open().savedClassic().score() == 0, "show count before automatic clear");
                scene.onBack();
                for (int i = 0; i < hz; i++) scene.update(1f / hz, 1d / hz);
                scene.suspend();
                ClassicSave result = disk.open().savedClassic();
                check(result.score() == ClassicRules.points(n, 1) && result.progress() == n
                        && result.board()[n - 1][4] == BoardRules.Power.tileFor(7, n),
                        "one award and one power for " + n + " birds at " + hz);
            }
        }
        var disk = new Disk();
        int[][] board = BoardRules.read(7, 9, (x, y) -> y < 5 ? BoardRules.EMPTY : (x + 2 * y) % 6);
        board[3][5] = BoardRules.Power.tileFor(7, 7);
        board[2][5] = board[4][5] = 7;
        board[1][6] = BoardRules.Power.tileFor(1, 6);
        board[6][5] = BoardRules.Power.tileFor(2, 5);
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 80);
        scene.suspend();
        var mid = disk.open().savedClassic();
        check(mid.resolving() && mid.removed() == 28, "vortex is still playing after award");
        scene.onBack();
        advance(scene, 155);
        scene.suspend();
        check(disk.open().savedClassic().score() == mid.score(), "delayed visuals never re-award");
        var motion = new ClassicMotion();
        motion.reset(0.92f, 42100);
        motion.rollScore(42900);
        motion.update(0.09f, 1);
        check(motion.progress() > 0.92f && motion.progress() < 1, "gauge interpolates");
        motion.update(0.10f, 1);
        check(motion.progress() == 1, "gauge fills");
        motion.update(0.016f, 0);
        check(motion.progress() == 0, "gauge resets");
        check(motion.displayedScore() > 42100 && motion.displayedScore() < 42900, "roll HUD only");
        motion.update(0.6f, 0);
        check(motion.displayedScore() == 42900, "finish displaying award");
    }

    private static void overlappingPowers() {
        // One triple triggers all 63 powers, most of which hit one another.
        int[][] board = BoardRules.read(7, 9, (x, y) -> BoardRules.Power.tileFor((x + 2 * y) % 6, 7));
        board[0][2] = board[0][3] = board[0][4] = BoardRules.Power.tileFor(7, 4);
        var disk = new Disk();
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 65);
        scene.suspend();
        var saved = disk.open().savedClassic();
        check(saved.removed() == 63 && saved.score() == 6200 && saved.progress() == 63,
                "each power target scores exactly once");
        for (int[] column : saved.board()) {
            for (int tile : column) check(tile == BoardRules.EMPTY, "power cascade clears every column");
        }
    }

    private static PandoraScene nearDrop(Disk disk, int[][] board, int[] preview) {
        var run = new ClassicSave(board, preview, 2, 0, 0, 0, 0, 0, 0, 0,
                ClassicRules.dropInterval(2) - 0.1f, 0, 0, 0, false, 0, 0, List.of(), 345L, false);
        check(disk.open().saveClassic(run).join(), "seed incoming row");
        var scene = disk.resume();
        advance(scene, 1);
        return scene;
    }

    private static void incomingRow() {
        int[][] board = BoardRules.read(7, 9, (x, y) ->
                y < (x == 0 ? 0 : x == 1 ? 1 : 5) ? BoardRules.EMPTY : (x + 2 * y) % 6);
        var disk = new Disk();
        var scene = nearDrop(disk, board, new int[]{7, 6, 1, 2, 3, 4, 5});
        check(!scene.previewWillDrop(0) && scene.previewWillDrop(1), "dim full column");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(0), y(0));
        scene.onTouch(MotionEvent.ACTION_UP, x(1), y(0));
        advance(scene, 1);
        check(scene.previewWillDrop(0) && !scene.previewWillDrop(1), "update preview on throw");
        scene.suspend();
        scene = disk.resume();
        advance(scene, 1);
        check(scene.previewWillDrop(0) && !scene.previewWillDrop(1), "restore preview after pause");
        advance(scene, 5);
        scene.suspend();
        var dropped = disk.open().savedClassic();
        check(dropped.preview()[1] == 6, "full-column preview survives the next row");
        check(dropped.board()[0][0] == 7 && dropped.board()[1][0] == 0, "drop into newly opened slot");

        int skipped = 0;
        for (int seed = 0; seed < 100; seed++) {
            var rng = new Random(seed);
            int[][] packed = BoardRules.read(7, 9, (x, y) -> y == 0 ? BoardRules.EMPTY : (x + 2 * y) % 8);
            int[] preview = rng.ints(7, 0, 8).toArray();
            disk = new Disk();
            scene = nearDrop(disk, packed, preview);
            int expected = ClassicRules.previewMask(packed, preview, 7);
            for (int x = 0; x < 7; x++) {
                boolean active = scene.previewWillDrop(x);
                check(active == ((expected & (1 << x)) != 0), "show only safe arrivals");
                if (active) packed[x][0] = preview[x];
                else skipped++;
            }
            advance(scene, 7);
            scene.suspend();
            check(Arrays.deepEquals(disk.open().savedClassic().board(), packed), "drop matches preview " + seed);
        }
        check(skipped >= 300, "reserve three empty cells on every packed board");
        System.out.println("Incoming rows: " + skipped + " of 700 preview birds held back.");
    }

    private static int[][] crowded() {
        return BoardRules.read(7, 9, (x, y) -> y == 0 && x < 5 ? BoardRules.EMPTY : (x + 2 * y) % 6);
    }

    private static void lastMomentRescue() {
        int[][] board = crowded();
        board[0][1] = board[0][2] = board[3][1] = 7;
        var disk = new Disk();
        disk.seed(board, false);
        var scene = disk.resume();
        advance(scene, 238);
        check("FREE 1 MORE   1s".equals(scene.rescueLabel()), "show rescue deficit and remaining second");
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(1));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(0));
        advance(scene, 15);
        check(scene.rescueLabel() == null, "hide frozen timer while a match is pending");
        scene.suspend();
        var pending = disk.open().savedClassic();
        check(pending != null && pending.grace() > 0 && pending.rescue() > 0, "freeze rescue during grace");
        var resumed = disk.resume();
        advance(resumed, 180);
        resumed.suspend();
        var safe = disk.open().savedClassic();
        check(safe != null && safe.rescue() == 0 && safe.score() == 200, "honor last valid throw");
        check(disk.open().current().scores(GameMode.CLASSIC).isEmpty(), "no premature settlement");
    }

    private static void settlement() {
        var disk = new Disk();
        disk.seed(crowded(), false);
        var scene = disk.resume();
        advance(scene, 120);
        scene.suspend();
        var saved = disk.open().savedClassic();
        advance(scene, 300);
        check(saved.rescue() > 1.9f && saved.rescue() < 2.1f, "checkpoint rescue clock");
        check(disk.open().savedClassic().encode().equals(saved.encode()), "pause freezes play");
        var store = disk.open();
        var other = new RunResult(store.nextRun(), GameMode.FROST, 100, 1, 1, 0, 0, 3, 90, false);
        check(store.settle(other).join(), "intervening result");
        var resumed = disk.resume();
        advance(resumed, 360);
        var after = disk.open();
        check(after.savedClassic() == null, "settlement removes checkpoint");
        check(after.current().scores(GameMode.CLASSIC).size() == 1, "one Classic result");
        check(after.current().scores(GameMode.FROST).size() == 1, "other result intact");
    }

    private static Scene press(Scene scene, Ui.Box button) {
        return press(scene, button.x() + button.w() / 2, button.y() + button.h() / 2);
    }

    private static Scene press(Scene scene, float cx, float cy) {
        scene.onTouch(MotionEvent.ACTION_DOWN, cx, cy);
        return scene.onTouch(MotionEvent.ACTION_UP, cx, cy);
    }

    private static void menuNavigation() {
        var disk = new Disk();
        var store = disk.open();
        var menu = new MenuScene();
        menu.enter(NO_TEXTURES, store);
        for (int y : new int[]{445, 558, 674, 797}) {
            check(press(menu, 415, y) instanceof PandoraScene, "mode target at " + y);
        }
        menu.onTouch(MotionEvent.ACTION_DOWN, 310, 506);
        check(menu.onTouch(MotionEvent.ACTION_UP, 498, 490) instanceof PandoraScene,
                "both lower corners of tilted Classic stay inside");
        menu.onTouch(MotionEvent.ACTION_DOWN, 411, 445);
        check(menu.onTouch(MotionEvent.ACTION_UP, 420, 556) == null, "crossing modes cancels");
        menu.onTouch(MotionEvent.ACTION_DOWN, 82, 862);
        menu.onTouch(MotionEvent.ACTION_CANCEL, 82, 862);
        check(menu.onTouch(MotionEvent.ACTION_UP, 82, 862) == null, "cancelled footer tap");
        check(press(menu, 241, 404) == null, "wood border is inert");

        var options = press(menu, 82, 862);
        options.enter(NO_TEXTURES, store);
        check(!options.needsFrames(), "settings idle");
        disk.delayed = true;
        boolean sound = store.current().sound();
        press(options, 460, 102);
        press(options, 490, 508);
        press(options, 490, 602);
        check(disk.writes.isEmpty(), "about page cannot change hidden settings");
        press(options, 188, 102);
        press(options, 490, 508);
        check(options.needsFrames() && options.onBack() == options, "wait for setting write");
        disk.writes.removeFirst().run();
        options.update(0, 0);
        check(!options.needsFrames() && disk.open().current().sound() != sound, "sound persists");
        check(press(options, 570, 890) instanceof MenuScene, "options home");

        var rank = press(menu, 209, 852);
        rank.enter(NO_TEXTURES, store);
        check(!rank.needsFrames() && press(rank, 147, 260) == null
                && press(rank, 496, 260) == null, "rank cycles in both directions");
        check(press(rank, 320, 851) instanceof MenuScene, "rank home");
    }

    private static void pauseNavigation() {
        var disk = new Disk();
        var scene = startTriple(disk);
        scene.onBack();
        check(!scene.needsFrames() && !scene.samplesDrag(), "paused board sleeps");
        scene.onTouch(MotionEvent.ACTION_DOWN, 370, 696);
        check(scene.pressed(PauseMenu.RESUME), "resume feedback");
        scene.onTouch(MotionEvent.ACTION_MOVE, 372, 801);
        check(!scene.pressed(PauseMenu.RESUME), "release feedback outside");
        scene.onTouch(MotionEvent.ACTION_UP, 372, 801);
        check(!scene.needsFrames(), "cross-button release stays paused");
        press(scene, PauseMenu.HELP);
        scene.onBack();
        check(!scene.samplesDrag(), "back from instructions returns to pause");
        var restored = new PandoraScene(GameMode.CLASSIC, new Random(4));
        restored.enter(NO_TEXTURES, disk.open());
        press(restored, PauseMenu.NEW_GAME);
        press(restored, ClassicUi.HELP);
        check(!restored.samplesDrag() && disk.open().savedClassic() != null, "saved-game prompt can be cancelled");
        press(scene, PauseMenu.RESUME);
        check(scene.needsFrames() && scene.samplesDrag(), "resume wakes rendering and drag sampling");
    }

    private static void failedCheckpoint() {
        var disk = new Disk();
        var scene = startTriple(disk);
        advance(scene, 130);
        disk.delayed = true;
        scene.suspend();
        check(press(scene, PauseMenu.EXIT) == null && disk.writes.size() == 1, "wait for checkpoint");
        disk.failCommit = true;
        disk.writes.removeFirst().run();
        check(press(scene, PauseMenu.EXIT) == null, "retry failed checkpoint before leaving");
        disk.failCommit = false;
        disk.writes.removeFirst().run();
        check(press(scene, PauseMenu.EXIT) instanceof MenuScene, "leave after checkpoint succeeds");
        check(disk.open().savedClassic().score() == 200, "checkpoint retry persists new score");
    }

    private static void retryWhenBackgrounded() {
        var disk = new Disk();
        var scene = startTriple(disk);
        advance(scene, 130);
        disk.failCommit = true;
        scene.onBack();
        check(disk.open().savedClassic().score() == 0, "pause write failed");
        disk.failCommit = false;
        scene.suspend();
        check(disk.open().savedClassic().score() == 200, "background retries a failed pause");
    }

    private static void failedEditsStayUncommitted() {
        var disk = new Disk();
        disk.seed(fourRows(), false);
        var store = disk.open();
        disk.failCommit = true;
        check(!store.saveClassic(null).join() && store.savedClassic() != null,
                "failed restart keeps the confirmed save in memory");
        disk.failCommit = false;
        check(store.toggleSound().join() && disk.open().savedClassic() != null,
                "sound write cannot persist a failed restart");
        disk.failCommit = true;
        var result = new RunResult(store.nextRun(), GameMode.CLASSIC, 200, 1, 1, 0, 0, 3, 60, false);
        check(!store.settle(result).join() && store.savedClassic() != null, "settlement failed");
        disk.failCommit = false;
        check(store.saveClassic(store.savedClassic()).join()
                && disk.open().current().scores(GameMode.CLASSIC).isEmpty(),
                "checkpoint cannot persist a failed ranking");
    }

    private static void restartMotion() {
        for (int hz : new int[]{30, 60, 120}) {
            var disk = new Disk();
            var scene = startTriple(disk);
            scene.onBack();
            press(scene, PauseMenu.RESTART);
            check(scene.needsFrames() && disk.open().savedClassic() == null, "single-tap restart");
            for (int i = 0; i < hz * 2; i++) scene.update(1f / hz, 1d / hz);
            check(!scene.samplesDrag() && scene.needsFrames(), "board still entering at two seconds");
            for (int i = 0; i < hz / 4; i++) scene.update(1f / hz, 1d / hz);
            check(scene.samplesDrag(), "play resumes after slide");
            scene.suspend();
            check(disk.open().savedClassic().score() == 0, "new run after one press");
        }
    }

    private static void restartDuringWrite() {
        var disk = new Disk();
        var scene = startTriple(disk);
        advance(scene, 130);
        scene.suspend();
        var saved = disk.open().savedClassic();
        disk.delayed = true;
        press(scene, PauseMenu.RESTART);
        scene.onBack();
        advance(scene, 5);
        check(disk.writes.size() == 1, "restart waits for deletion without queuing a new pause");
        disk.failCommit = true;
        disk.writes.removeFirst().run();
        advance(scene, 1);
        check(disk.open().savedClassic().encode().equals(saved.encode()), "failed deletion preserves run");
        press(scene, ClassicUi.RESTART);
        scene.suspend();
        disk.failCommit = false;
        disk.writes.removeFirst().run();
        advance(scene, 1);
        check(disk.open().savedClassic() == null, "successful deletion precedes restart");
        disk.writes.removeFirst().run();
        var fresh = disk.open().savedClassic();
        check(fresh.score() == 0 && fresh.elapsed() == 0, "suspending during restart pauses new run");
        check(press(scene, PauseMenu.EXIT) instanceof MenuScene, "fresh run is paused");
    }

    private static void failedSettlement() {
        var disk = new Disk();
        disk.seed(crowded(), false);
        var scene = disk.resume();
        disk.delayed = true;
        advance(scene, 360);
        check(scene.onBack() == scene && disk.writes.size() == 1, "wait for settlement");
        disk.failCommit = true;
        disk.writes.removeFirst().run();
        check(scene.onBack() == scene, "back must not silently lose an unsaved result");
        check(scene.onBack() == scene, "cancel discard");
        check(press(scene, Ui.LEFT) == null, "quit must confirm discard");
        press(scene, ClassicUi.RETRY_SAVE);
        press(scene, ClassicUi.RETRY_SAVE);
        check(disk.writes.size() == 1, "only retry once while saving");
        disk.failCommit = false;
        disk.writes.removeFirst().run();
        check(scene.onBack() instanceof MenuScene, "leave after retry");
        var after = disk.open();
        check(after.savedClassic() == null && after.current().scores(GameMode.CLASSIC).size() == 1,
                "retry consumes the checkpoint and adds exactly one result");

        disk.delayed = false;
        disk.seed(crowded(), false);
        scene = disk.resume();
        disk.failCommit = true;
        advance(scene, 360);
        scene.onBack();
        check(press(scene, ClassicUi.LEAVE_UNSAVED) instanceof MenuScene, "explicitly leave when storage stays full");
        check(disk.open().current().scores(GameMode.CLASSIC).size() == 1, "discard does not add a result");
    }

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
