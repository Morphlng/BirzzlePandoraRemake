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
        openingRoundTrips();
        openingPacing();
        firstGameGuidance();
        sampledDrag();
        quickRegrab();
        regrabAboveBoard();
        releaseNearBoundary();
        matchTiming();
        replaceTriple();
        comboTiming();
        queuedThrow(3);
        queuedThrow(4);
        dragThroughClear();
        rapidThrows();
        throwAcrossCascade();
        cascadeTakesQueuedSource();
        overlappingPowers();
        incomingRow();
        lastMomentRescue();
        settlement();
        failedCheckpoint();
        retryWhenBackgrounded();
        failedEditsStayUncommitted();
        restartDuringWrite();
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
                check(disk.open().savedClassic().score() == ClassicRules.points(4), "award extended match");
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
            check(second.score() == (inTime ? 600 : 400) && second.maxCombo() == (inTime ? 2 : 1),
                    "combo determined at release across resume, inTime=" + inTime + ", score=" + second.score());
        }
    }

    private static void openingRoundTrips() {
        for (int seed = 0; seed < 100; seed++) {
            var disk = new Disk();
            var original = new PandoraScene(GameMode.CLASSIC, new Random(seed));
            original.enter(NO_TEXTURES, disk.open());
            advance(original, seed);
            original.suspend();
            var restored = disk.resume();
            original.onBack();
            advance(original, 480);
            original.suspend();
            var expected = disk.open().savedClassic();
            advance(restored, 480);
            restored.suspend();
            var actual = disk.open().savedClassic();
            check(actual != null && expected != null && !actual.resolving() && !expected.resolving()
                    && actual.score() == expected.score() && actual.progress() == expected.progress()
                    && actual.nextRowSeed() == expected.nextRowSeed()
                    && Arrays.deepEquals(actual.board(), expected.board()), "opening resume seed " + seed);
        }
    }

    private static void openingPacing() {
        int automatic = 0, multiple = 0, peakScore = 0, latestHint = 0, direct = 0;
        for (int seed = 0; seed < 1000; seed++) {
            var disk = new Disk();
            var scene = new PandoraScene(GameMode.CLASSIC, new Random(seed));
            scene.enter(NO_TEXTURES, disk.open());
            int frames = 0;
            while (frames < 600 && scene.classicTip() == null) {
                advance(scene, 1);
                frames++;
            }
            latestHint = Math.max(latestHint, frames);
            scene.suspend();
            var first = disk.open().savedClassic();
            if (first.score() > 0) automatic++;
            if (first.progress() > 1 || first.level() > 1) multiple++;
            if (ClassicRules.hint(first.board(), false) != null) direct++;
            else check(ClassicRules.hint(first.board(), true) != null, "playable settled opening " + seed);
            peakScore = Math.max(peakScore, first.score());
        }
        System.out.println("1000 openings: automatic=" + automatic + ", multiple=" + multiple
                + ", peakScore=" + peakScore + ", latestHintFrame=" + latestHint + ", direct=" + direct);
        check(automatic > 0 && automatic < 1000 && multiple == 0, "at most one short opening clear");
        check(peakScore <= ClassicRules.points(5) && latestHint <= 180, "ready to follow a hint in three seconds");
    }

    private static void firstGameGuidance() {
        int setups = 0;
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
            for (int step = 0; step < 2; step++) {
                var move = ClassicRules.hint(disk.open().savedClassic().board(), true);
                var to = move.to();
                scene.onTouch(MotionEvent.ACTION_DOWN, x(move.from().x()), y(move.from().y()));
                advance(scene, 190);
                check(scene.classicTip().contains("star"), "hold destination beyond hint timeout");
                scene.onTouch(MotionEvent.ACTION_MOVE, x(to.x()), y(to.y()));
                check(scene.classicTip().contains("Release"), "drop cue");
                scene.onTouch(MotionEvent.ACTION_UP, x(to.x()), y(to.y()));
                if (scene.classicTip() != null && scene.classicTip().contains("shake")) break;
                check(step == 0, "score in at most two throws " + seed);
                setups++;
                advance(scene, 90);
                check(scene.classicTip() != null, "second hint after setup throw");
                scene.suspend();
                scene.onBack();
            }
            check(scene.classicTip().contains("shake"), "first player match " + seed);
            advance(scene, 480);
            check(scene.classicTip() == null, "retire tips after player match");
            scene.suspend();
            check(disk.open().savedClassic().score() > initial.score(), "guided move scores " + seed);
        }
        check(setups > 0, "cover setup hints");
        System.out.println("Guided openings: " + (100 - setups) + " direct, " + setups + " with setup.");
        var disk = new Disk();
        var store = disk.open();
        store.settle(new RunResult(store.nextRun(), GameMode.CLASSIC, 200, 1, 1, 0, 0, 3, 60, false)).join();
        var veteran = new PandoraScene(GameMode.CLASSIC, new Random(17));
        veteran.enter(NO_TEXTURES, store);
        for (int i = 0; i < 600; i++) {
            advance(veteran, 1);
            check(veteran.classicTip() == null, "skip tutorial for ranked player");
        }
    }

    private static void queuedThrow(int size) {
        int[][] board = BoardRules.read(7, 9, (x, y) ->
                x == 0 || y >= 4 ? (x + 2 * y) % 6 : BoardRules.EMPTY);
        for (int y = 0; y < size; y++) board[0][y] = 6;
        board[3][4] = 7;
        var disk = new Disk();
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 14);
        scene.onTouch(MotionEvent.ACTION_DOWN, x(3), y(4));
        scene.onTouch(MotionEvent.ACTION_MOVE, x(0), y(2));
        scene.onTouch(MotionEvent.ACTION_UP, x(0), y(2));
        scene.suspend();
        var checkpoint = disk.open().savedClassic();
        check(checkpoint.throwsInFlight().equals(List.of(new ClassicSave.Throw(3, 4, 0))), "throw into clearing full column");
        check(checkpoint.score() == ClassicRules.points(size), "award the group before compaction");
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
            advance(scene, 14);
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
            check(after.score() == 300 && after.board()[0][3] == BoardRules.Power.tileFor(6, 4),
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
            advance(scene, 14);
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
                check(end.throwsInFlight().isEmpty() && end.score() == 300, "drain batch once");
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
        advance(scene, 14);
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
        check(settled.throwsInFlight().isEmpty() && settled.board()[0][4] == 6 && settled.score() == 600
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
        advance(scene, 14);
        for (int src : new int[]{1, 3}) {
            scene.onTouch(MotionEvent.ACTION_DOWN, x(src), y(4));
            scene.onTouch(MotionEvent.ACTION_UP, x(6), y(1));
        }
        scene.suspend();
        check(disk.open().savedClassic().throwsInFlight().size() == 2, "both birds released");
        scene = disk.resume();
        advance(scene, 60);
        scene.suspend();
        var after = disk.open().savedClassic();
        check(after.score() == 600 && after.removed() == 6 && after.throwsInFlight().isEmpty(),
                "cascade wins and consumes one queued source");
        check(after.board()[6][3] == 6 && after.board()[6][2] == BoardRules.EMPTY
                && after.board()[1][4] == BoardRules.EMPTY, "reclaim consumed reservation");
    }

    private static void overlappingPowers() {
        // One triple triggers all 63 powers, most of which hit one another.
        int[][] board = BoardRules.read(7, 9, (x, y) -> BoardRules.Power.tileFor((x + 2 * y) % 6, 7));
        board[0][2] = board[0][3] = board[0][4] = BoardRules.Power.tileFor(7, 4);
        var disk = new Disk();
        disk.seed(board, true);
        var scene = disk.resume();
        advance(scene, 14);
        scene.suspend();
        var saved = disk.open().savedClassic();
        check(saved.removed() == 63 && saved.score() == 6200 && saved.progress() == 1,
                "each power target scores exactly once");
        for (int[] column : saved.board()) {
            for (int tile : column) check(tile == BoardRules.EMPTY, "power cascade clears every column");
        }
    }

    private static PandoraScene nearDrop(Disk disk, int[][] board, int[] preview) {
        var run = new ClassicSave(board, preview, 2, 0, 0, 0, 0, 0, 0, 0,
                11.9f, 0, 0, 0, false, 0, 0, List.of(), 345L, false);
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

    private static Scene press(PandoraScene scene, Ui.Box button) {
        float cx = button.x() + button.w() / 2;
        float cy = button.y() + button.h() / 2;
        scene.onTouch(MotionEvent.ACTION_DOWN, cx, cy);
        return scene.onTouch(MotionEvent.ACTION_UP, cx, cy);
    }

    private static void failedCheckpoint() {
        var disk = new Disk();
        var scene = startTriple(disk);
        advance(scene, 130);
        disk.delayed = true;
        scene.suspend();
        check(press(scene, ClassicUi.EXIT) == null && disk.writes.size() == 1, "wait for checkpoint");
        disk.failCommit = true;
        disk.writes.removeFirst().run();
        check(press(scene, ClassicUi.EXIT) == null, "retry failed checkpoint before leaving");
        disk.failCommit = false;
        disk.writes.removeFirst().run();
        check(press(scene, ClassicUi.EXIT) instanceof MenuScene, "leave after checkpoint succeeds");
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

    private static void restartDuringWrite() {
        var disk = new Disk();
        var scene = startTriple(disk);
        advance(scene, 130);
        scene.suspend();
        var saved = disk.open().savedClassic();
        disk.delayed = true;
        press(scene, ClassicUi.RESTART);
        press(scene, ClassicUi.RESTART);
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
        check(press(scene, ClassicUi.EXIT) instanceof MenuScene, "fresh run is paused");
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
