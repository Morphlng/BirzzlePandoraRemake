package com.birzzle.remake;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Random;

final class BoardRegression {
    private static final BoardRules.Cell ORIGIN = new BoardRules.Cell(2, 2);

    public static void main(String[] args) {
        openingsAndHints();
        swapsAndRecoloring();
        freeMoves();
        deadlockScheduling();
        powerTargets();
        stackingPicks();
        classicPlay();
        classicRescue();
        classicSave();
        collectionAndSettlement();
        objectives();
        System.out.println("Board, objectives, collection and settlement checks passed.");
    }

    private static void stackingPicks() {
        int[][] tiles = BoardRules.read(7, 5, (x, y) -> BoardRules.EMPTY);
        tiles[3][4] = 0;
        tiles[2][4] = 1;
        tiles[4][4] = 2;
        tiles[3][3] = 3;
        check(!BoardRules.canPick(tiles, 3, 4),
                "a floor bird boxed in on three sides stays put: the floor is not a gap");
        tiles[3][3] = BoardRules.EMPTY;
        check(BoardRules.canPick(tiles, 3, 4), "an empty cell above frees the bird");
        check(!BoardRules.canPick(tiles, 3, 3), "an empty cell is not pickable");
        check(!BoardRules.canPick(tiles, 7, 4) && !BoardRules.canPick(tiles, -1, 4),
                "out-of-board cells are not pickable");

        int[][] wall = BoardRules.read(7, 5, (x, y) -> BoardRules.EMPTY);
        for (int y = 0; y < 5; y++) {
            wall[0][y] = y % BoardRules.COLORS;
            wall[1][y] = (y + 1) % BoardRules.COLORS;
        }
        check(!BoardRules.canPick(wall, 0, 0), "the frame and the sky above row 0 are walls");
        check(!BoardRules.canPick(wall, 0, 4), "so is the floor: edge birds get no free pass");
        check(BoardRules.canPick(wall, 1, 2), "a bird beside an empty column is liftable");
    }

    private static void classicPlay() {
        check(ClassicRules.colors(1) == 4 && ClassicRules.colors(2) == 4
                && ClassicRules.colors(3) == 5 && ClassicRules.colors(20) == 8, "level palettes");
        check(ClassicRules.goal(1) == 50 && ClassicRules.goal(2) == 60 && ClassicRules.goal(3) == 60 && ClassicRules.dropInterval(1) == 0
                && ClassicRules.dropInterval(2) == 10.2f && ClassicRules.dropInterval(12) == 4,
                "untimed opening and bounded late pressure");
        // Level two runs its clock during matches. Later levels still time idle play.
        check(ClassicRules.dropInterval(3) == 11.5f && ClassicRules.goal(3) >= ClassicRules.goal(2),
                "keep the existing level-three idle interval");
        for (int level = 4; level <= 20; level++) {
            float acceleration = ClassicRules.dropInterval(level - 1) - ClassicRules.dropInterval(level);
            check(acceleration >= 0 && (level == 4 || ClassicRules.goal(level) >= ClassicRules.goal(level - 1)),
                    "progressive difficulty");
            if (ClassicRules.colors(level) > ClassicRules.colors(level - 1)) {
                check(acceleration <= 0.5f, "moderate acceleration on new colors");
            }
        }
        check(ClassicRules.points(3, 1) == 200 && ClassicRules.points(4, 1) == 400
                && ClassicRules.points(5, 1) > ClassicRules.points(4, 1),
                "reward growing a group");
        check(!ClassicRules.warning(54) && !ClassicRules.critical(6) && ClassicRules.critical(5),
                "room is measured across columns");
        int[][] fallback = ClassicRules.opening(new Random(0) {
            @Override public int nextInt(int bound) { return 0; }
        }, true);
        check(!ClassicRules.hasMatch(fallback), "bounded fallback rejects an all-one-color opening");
        playHint(fallback, ClassicRules.hint(fallback, false));
        check(ClassicRules.hasMatch(fallback), "forced fallback still offers a scoring throw");
        for (int seed = 0; seed < 1000; seed++) {
            Random random = new Random(seed);
            int[][] board = ClassicRules.opening(random, false);
            int palette = 0;
            for (int[] column : board) {
                check(column.length == 9 && column[5] == -1 && column[6] >= 0, "three rows at start");
                for (int tile : column) if (tile >= 0) palette |= 1 << tile;
            }
            check(Integer.bitCount(palette) <= 4, "opening palette");
            boolean match = ClassicRules.hasMatch(board);
            check(match == !BoardRules.matches(board).isEmpty(), "quick group check agrees with resolver");
            if (!match) {
                var hint = ClassicRules.hint(board, false);
                check(hint != null, "opening offers a real throw");
                playHint(board, hint);
                check(!BoardRules.matches(board).isEmpty(), "first throw pops");
            }
            for (int[] column : board) {
                java.util.Arrays.fill(column, BoardRules.EMPTY);
                int height = random.nextInt(10);
                for (int i = 0; i < height; i++) column[8 - i] = ClassicRules.nextColor(random, 10);
            }
            board[0][8] = BoardRules.Power.tileFor(seed % 8, 4 + seed % 4);
            check(ClassicRules.hasMatch(board) == !BoardRules.matches(board).isEmpty(), "uneven board");
            if (ClassicRules.hasMatch(board)) continue;
            int[][] before = BoardRules.read(7, 9, (x, y) -> board[x][y]);
            var move = ClassicRules.hint(board, true);
            check(java.util.Arrays.deepEquals(before, board), "search must not mutate a live column");
            if (move == null) continue;
            playHint(board, move);
            if (!ClassicRules.hasMatch(board)) playHint(board, ClassicRules.hint(board, false));
            check(!BoardRules.matches(board).isEmpty(), "setup throw leads to match");
        }
        int[][] tall = BoardRules.read(7, 9, (x, y) -> x == 0 ? y % 8 : BoardRules.EMPTY);
        check(ClassicRules.landing(tall, 0) < 0 && ClassicRules.canLift(tall, 0, 4),
                "full column rejects landings but has liftable side");
        check(ClassicRules.hint(tall, true) == null, "no fake hint on isolated colors");
        for (int i = 0; i < 8; i++) {
            int value = ClassicRules.quietColor(i, i, BoardRules.Power.tileFor((i + 1) % 8, 4), 1);
            check(value != i && value != (i + 1) % 8, "refill can settle even next to a power");
        }
    }

    private static void playHint(int[][] board, BoardRules.Move move) {
        check(move != null, "missing move");
        int x = move.from().x(), y = move.from().y(), target = move.to().x();
        check(x != target && ClassicRules.canLift(board, x, y)
                && move.to().y() == ClassicRules.landing(board, target), "legal lift and landing");
        board[target][move.to().y()] = board[x][y];
        for (int i = y; i > 0; i--) board[x][i] = board[x][i - 1];
        board[x][0] = BoardRules.EMPTY;
    }

    private static void classicRescue() {
        check(2 * ClassicRules.hintDelay(3) < ClassicRules.RESCUE_SECONDS,
                "time for both hint steps before timeout");
        int trimmed = 0, critical = 0;
        for (int seed = 0; seed < 500; seed++) {
            Random rng = new Random(seed);
            int[][] board = BoardRules.read(7, 9, (x, y) -> (x + 2 * y) % 8);
            int[] preview = new int[7];
            int empty = 6 + seed % 7;
            for (int i = 0; i < empty; i++) {
                int x = rng.nextInt(7);
                while (ClassicRules.landing(board, x) == 8) x = (x + 1) % 7;
                board[x][ClassicRules.landing(board, x) + 1] = BoardRules.EMPTY;
            }
            for (int x = 0; x < 7; x++) preview[x] = rng.nextInt(8);
            int[][] before = BoardRules.read(7, 9, (x, y) -> board[x][y]);
            int mask = ClassicRules.previewMask(board, preview, empty);
            check(java.util.Arrays.deepEquals(before, board), "preview probe restores every column");
            int available = 0;
            for (int x = 0; x < 7; x++) {
                int y = ClassicRules.landing(board, x);
                if (y >= 0) available++;
                if ((mask & (1 << x)) == 0) continue;
                check(y >= 0, "preview skips full columns");
                board[x][y] = preview[x];
            }
            int free = empty - Integer.bitCount(mask);
            check(free >= 3, "preview preserves maneuvering room");
            if (Integer.bitCount(mask) < Math.min(available, empty - 3)) trimmed++;
            if (!ClassicRules.critical(free)) continue;
            critical++;
            check(ClassicRules.hasMatch(board) || ClassicRules.hint(board, true) != null,
                    "rescue starts with an automatic clear or a two-throw escape");
        }
        check(trimmed > 0 && critical > 0, "exercise both trimmed and critical drops");
    }

    private static void classicSave() {
        int[][] board = ClassicRules.opening(new Random(14), false);
        board[3][7] = BoardRules.Power.tileFor(7, 7);
        ClassicSave save = new ClassicSave(board, new int[]{1, 2, 3, 4, 5, 2, 3},
                3, 19, 14700, 78, 5, 3, 123.25, 1.4f, 2, 0, 1, 0, true, 0, 0, java.util.List.of(new ClassicSave.Throw(1, 6, 3)), 0x12345678abcdef12L, true);
        String data = save.encode();
        ClassicSave restored = ClassicSave.decode(data);
        check(restored != null && restored.encode().equals(data)
                && java.util.Arrays.deepEquals(restored.board(), board), "save retains powers, queue and timers");
        byte[] bytes = java.util.Base64.getDecoder().decode(data);
        byte[] v2 = new byte[bytes.length - 1];
        int countOffset = bytes.length - Long.BYTES - 1 - 3 - 1;
        System.arraycopy(bytes, 0, v2, 0, countOffset);
        System.arraycopy(bytes, countOffset + 1, v2, countOffset, v2.length - countOffset);
        v2[0] = 2;
        ClassicSave v2Save = ClassicSave.decode(java.util.Base64.getEncoder().encodeToString(v2));
        check(v2Save.progress() == 44 && v2Save.score() == save.score()
                && v2Save.throwsInFlight().equals(save.throwsInFlight()), "v2 preserves progress fraction");
        byte[] v3 = bytes.clone();
        v3[0] = 3;
        var migrated = ClassicSave.decode(java.util.Base64.getEncoder().encodeToString(v3));
        check(migrated.encode().equals(v2Save.encode())
                && ClassicSave.decode(migrated.encode()).progress() == 44, "migrate group progress once");
        byte[] legacy = java.util.Arrays.copyOf(v2, v2.length - Long.BYTES - 1);
        legacy[0] = 1;
        ClassicSave old = ClassicSave.decode(java.util.Base64.getEncoder().encodeToString(legacy));
        check(old != null && old.playedClear() && old.score() == save.score()
                && java.util.Arrays.deepEquals(old.board(), board), "v1 saves still resume");
        bytes[0] = 5;
        check(ClassicSave.decode(java.util.Base64.getEncoder().encodeToString(bytes)) == null,
                "unknown save layout is rejected");
        check(ClassicSave.decode(null) == null && ClassicSave.decode("!") == null
                && ClassicSave.decode(data.substring(0, 80)) == null, "reject corrupt saves");
    }

    private static void deadlockScheduling() {
        var full = new DeadlockRecovery();
        for (int i = 0; i < 5; i++) {
            full.schedule(false);
            check(!full.due(0.09f), "each hint pass keeps the original repair deadline");
        }
        full.schedule(false);
        check(full.due(0.09f) && full.choose(false, false) == DeadlockRecovery.Action.SHUFFLE,
                "filled board shuffles after one delay");
        var sparse = new DeadlockRecovery();
        for (int i = 0; i < 2; i++) {
            sparse.schedule(false);
            check(sparse.due(0.5f) && sparse.choose(false, true) == DeadlockRecovery.Action.RISE,
                    "sparse deadlock first attempts a safe row");
        }
        sparse.schedule(false);
        check(sparse.due(0.5f) && sparse.choose(false, true) == DeadlockRecovery.Action.SHUFFLE,
                "third attempt shuffles");
        sparse.shuffled(false);
        sparse.schedule(false);
        check(sparse.waitingForRise() && !sparse.pending(), "empty board waits for a real rise");
    }

    private static void freeMoves() {
        int[][] tiles = new int[7][3];
        for (int[] column : tiles) java.util.Arrays.fill(column, BoardRules.EMPTY);
        tiles[3][0] = 0;
        tiles[5][0] = 0;
        tiles[0][2] = 0;
        var from = new BoardRules.Cell(0, 2);
        check(BoardRules.moveMakesMatch(tiles, from, new BoardRules.Cell(4, 0)),
                "far move can fill a gap and complete a line");
        check(!BoardRules.moveMakesMatch(tiles, from, new BoardRules.Cell(6, 2)),
                "far move without a match is rejected");
        tiles[2][1] = BoardRules.LETTER;
        check(!BoardRules.moveMakesMatch(tiles, new BoardRules.Cell(2, 1), new BoardRules.Cell(4, 2)),
                "mystery boxes stay put");
    }

    private static void openingsAndHints() {
        for (GameMode mode : GameMode.values()) {
            if (mode == GameMode.CLASSIC) continue;
            for (int seed = 0; seed < 100; seed++) {
                int letter = mode == GameMode.PANDORA ? BoardRules.LETTER + seed % 6 : BoardRules.EMPTY;
                int columns = BoardRules.COLUMNS;
                int[][] tiles = BoardRules.opening(columns, mode.rows, letter, new Random(seed));
                check(BoardRules.matches(tiles).isEmpty(), "opening has an existing match");
                var hint = BoardRules.findMove(tiles);
                check(hint != null && BoardRules.moveMakesMatch(tiles, hint.from(), hint.to()),
                        "opening has a legal move");
                if (mode == GameMode.PANDORA) {
                    int letters = 0;
                    for (int[] column : tiles) for (int tile : column) if (tile == letter) letters++;
                    check(letters == 1, "one Pandora letter");
                }
            }
        }
        int[][] fallback = BoardRules.opening(6, BoardRules.LETTER,
                new Random() { @Override public int nextInt(int bound) { return 0; } });
        check(BoardRules.matches(fallback).isEmpty() && BoardRules.findMove(fallback) != null,
                "fallback works even when random candidates always match");
    }

    private static void swapsAndRecoloring() {
        int[][] tiles = BoardRules.read(6, (x, y) -> (x + 2 * y) % BoardRules.COLORS);
        check(BoardRules.findMove(tiles) == null, "fixture is a full deadlock");
        check(!BoardRules.canSwap(tiles, new BoardRules.Cell(0, 0), new BoardRules.Cell(1, 1)),
                "diagonal swaps rejected");
        check(!BoardRules.canSwap(tiles, new BoardRules.Cell(0, 0), new BoardRules.Cell(0, 2)),
                "remote swaps rejected");
        tiles[0][5] = BoardRules.LETTER + 2;
        check(BoardRules.recolor(tiles, new Random(19)), "full deadlock is repairable");
        check(tiles[0][5] == BoardRules.LETTER + 2 && BoardRules.matches(tiles).isEmpty()
                && BoardRules.findMove(tiles) != null, "recolor preserves the letter and verifies the board");
        int[][] group = BoardRules.read(6, (x, y) -> BoardRules.EMPTY);
        group[0][5] = group[0][4] = group[1][5] = 1;
        group[4][5] = 2;
        group[5][5] = 3;
        check(BoardRules.matches(group).size() == 1, "L shape matches");
        check(!BoardRules.swapMakesMatch(group, new BoardRules.Cell(4, 5), new BoardRules.Cell(5, 5)),
                "unrelated existing match does not validate a swap");
        check(group[4][5] == 2 && group[5][5] == 3, "probing leaves tile positions intact");
    }

    private static void powerTargets() {
        int[][] tiles = BoardRules.read(6, (x, y) -> (x + y) % BoardRules.COLORS);
        int[] sizes = {9, 8, 11, 36};
        for (int i = 0; i < sizes.length; i++) {
            tiles[ORIGIN.x()][ORIGIN.y()] = BoardRules.Power.tileFor(4, 4 + i);
            check(BoardRules.canSwap(tiles, ORIGIN, new BoardRules.Cell(2, 3)), "power birds are draggable");
            boolean[][] blast = new boolean[6][6];
            BoardRules.blast(tiles, ORIGIN, blast, new ArrayDeque<>());
            int hits = 0;
            for (boolean[] column : blast) for (boolean hit : column) if (hit) hits++;
            check(blast[ORIGIN.x()][ORIGIN.y()], "power always consumes its own tile");
            check(hits == sizes[i], "distinct power footprint " + i + ": " + hits);
        }
        tiles[0][0] = BoardRules.Power.tileFor(0, 4);
        boolean[][] corner = new boolean[6][6];
        BoardRules.blast(tiles, new BoardRules.Cell(0, 0), corner, new ArrayDeque<>());
        check(corner[0][0] && corner[1][1] && !corner[2][0], "corner blast clips to board");

        int[][] powers = BoardRules.read(7, 9, (x, y) -> BoardRules.Power.tileFor((x + 2 * y) % 6, 7));
        boolean[][] marked = new boolean[7][9];
        var queue = new ArrayDeque<BoardRules.Cell>();
        for (int y = 2; y <= 4; y++) {
            powers[0][y] = BoardRules.Power.tileFor(7, 4);
            marked[0][y] = true;
            queue.add(new BoardRules.Cell(0, y));
        }
        int fired = 0;
        while (!queue.isEmpty()) {
            check(++fired <= 63, "overlapping blasts cannot retrigger");
            BoardRules.blast(powers, queue.removeFirst(), marked, queue);
        }
        check(fired == 63, "propagate every connected power once");
    }

    private static void collectionAndSettlement() {
        var collection = new CollectionProgress();
        check(collection.collect(0) && !collection.collect(0), "reject duplicate collection");
        for (int round = 0; round < 9; round++) {
            for (int slot = 0; slot < CollectionProgress.SLOTS; slot++) collection.collect(slot);
        }
        check(collection.level() == 10 && collection.collected() == 54 && collection.coins() == 99
                && !collection.has(0), "collections reset and count through level ten");
        var profile = new Profile(0, 0, true, true, true, 1, 0, Collections.emptyMap());
        var result = new RunResult(1, GameMode.PANDORA, 220, 10, 2, 54, 99, 20, 120, false);
        profile = profile.settle(result);
        check(profile.balance() == 99 && profile.settle(result) == profile, "retry never awards coins twice");
        check(profile.scores(GameMode.PANDORA).size() == 1 && profile.scores(GameMode.CLASSIC).isEmpty(),
                "rankings are per mode");
        var next = new RunResult(4, GameMode.PANDORA, 240, 1, 1, 0, 0, 20, 120, false);
        profile = profile.settle(next);
        check(profile.scores(GameMode.PANDORA).get(0) == 240 && profile.settle(result) == profile,
                "scores are ordered and an older result is ignored");
        check(profile.balance() == 99, "settlement keeps earned coins once");
        check(!profile.audio(true).music() && profile.audio(true).effects(), "independent audio settings");
    }

    private static void objectives() {
        var ice = new ModeObjective(GameMode.FROST);
        for (int wave = 1; wave <= ModeObjective.WAVES; wave++) {
            check(ice.wave() == wave && ice.iceLeft() == BoardRules.COLUMNS + wave - 1, "ice wave targets");
            for (int x = 0; x < BoardRules.COLUMNS; x++) {
                for (int y = 0; y < GameMode.FROST.rows; y++) ice.clear(x, y, 0);
            }
            ice.finishClear();
        }
        check(ice.won(), "clearing all waves wins");
        var garden = new ModeObjective(GameMode.CANOPY);
        for (int i = 0; i < 45; i++) garden.clear(0, 0, 0);
        garden.finishClear();
        check(!garden.won(), "one color cannot complete Canopy");
        for (int color = 1; color < 5; color++) garden.clear(0, 0, color);
        garden.finishClear();
        check(garden.won(), "growth and variety complete Canopy");
    }

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
