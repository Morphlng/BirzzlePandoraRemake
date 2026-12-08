package com.birzzle.remake;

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
            for (int seed = 0; seed < 100; seed++) {
                int letter = mode == GameMode.PANDORA ? BoardRules.LETTER + seed % 6 : BoardRules.EMPTY;
                int columns = mode == GameMode.CLASSIC ? 7 : BoardRules.COLUMNS;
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
            boolean[][] blast = BoardRules.blast(tiles, ORIGIN);
            int hits = 0;
            for (boolean[] column : blast) for (boolean hit : column) if (hit) hits++;
            check(blast[ORIGIN.x()][ORIGIN.y()], "power always consumes its own tile");
            check(hits == sizes[i], "distinct power footprint " + i + ": " + hits);
        }
        tiles[0][0] = BoardRules.Power.tileFor(0, 4);
        boolean[][] corner = BoardRules.blast(tiles, new BoardRules.Cell(0, 0));
        check(corner[0][0] && corner[1][1] && !corner[2][0], "corner blast clips to board");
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
