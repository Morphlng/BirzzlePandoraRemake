package com.birzzle.remake;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

final class ClassicRules {
    static final int WIDTH = 7;
    static final int HEIGHT = 9;
    static final float RESCUE_SECONDS = 4f;
    static final int SAFE_SPACES = 6;
    // Time from the previous award to the next match, excluding its own countdown.
    static final float COMBO_SECONDS = 1.7f;
    static final float MATCH_SECONDS = 0.85f;
    static final int OPENING_ROWS = 3;
    private static final int[] PALETTE = {0, 1, 2, 3, 5, 7, 4, 6};
    private static final int[] GROUP_GOALS = {14, 20, 26, 32, 38, 44, 50, 56, 62, 68, 74};
    // Ease into each new color on odd levels. Increase pressure once the palette is familiar.
    static final float FIRST_PREVIEW_HOLD = 14.8f;
    private static final float[] INTERVALS = {0, 10.2f, 11.5f, 10, 9.5f, 8, 7.5f, 6, 5.5f, 4.75f, 4.25f};

    private ClassicRules() {}

    static int colors(int level) {
        return Math.min(PALETTE.length, 4 + (level - 1) / 2);
    }

    static int nextColor(Random random, int level) {
        return PALETTE[random.nextInt(colors(level))];
    }

    static int quietColor(int first, int left, int above, int level) {
        if (first != BoardRules.colorOf(left) && first != BoardRules.colorOf(above)) return first;
        for (int i = 0; i < colors(level); i++) {
            int color = PALETTE[i];
            if (color != BoardRules.colorOf(left) && color != BoardRules.colorOf(above)) return color;
        }
        throw new IllegalStateException("Classic needs at least three colors");
    }

    static int goal(int level) {
        return switch (level) {
            case 1 -> 50;
            case 2, 3 -> 60;
            default -> groupGoal(level);
        };
    }

    // The recordings cover levels 1–3. Preserve later group-based tuning.
    static int progress(int level, int birds, int groups) {
        return level <= 3 ? birds : groups;
    }

    private static int groupGoal(int level) {
        return level > GROUP_GOALS.length ? 80 : GROUP_GOALS[level - 1];
    }

    static int migrateProgress(int level, int groups) {
        if (level > 3) return groups;
        return Math.min(goal(level), Math.round(groups * (float) goal(level) / groupGoal(level)));
    }

    static float dropInterval(int level) {
        return level > INTERVALS.length ? 4f : INTERVALS[level - 1];
    }

    static int points(int size, int chain) {
        int unit = 100 * (chain + 1);
        // The two recorded openings show 5+4+4 at link 3 and 6+7 at link 2.
        return switch (size) {
            case 3 -> unit;
            case 4 -> 2 * unit;
            case 5 -> 4 * unit;
            case 6 -> 7 * unit;
            case 7 -> 12 * unit;
            default -> legacyPoints(size, chain);
        };
    }

    static int legacyPoints(int size, int chain) {
        return 100 * (2 + (size - 3) * (size - 2) / 2) * Math.min(10, chain);
    }

    static BoardRules.Cell anchor(List<BoardRules.Cell> group) {
        BoardRules.Cell anchor = group.get(0);
        if (group.size() <= 7) {
            for (var cell : group) {
                if (cell.y() < anchor.y() || (cell.y() == anchor.y() && cell.x() > anchor.x())) {
                    anchor = cell;
                }
            }
        }
        return anchor;
    }

    static int refillBelow(int level) {
        return level <= 3 ? WIDTH * OPENING_ROWS : Math.min(30, 23 + level);
    }

    static boolean critical(int empty) { return empty < SAFE_SPACES; }
    static boolean warning(int empty) { return empty <= 10; }

    static float hintDelay(int empty) {
        if (critical(empty)) return 0.55f;
        return warning(empty) ? 1.8f : 4.5f;
    }

    // Simulate the incoming row on the compact board. If it would start the rescue
    // timer without a short escape, leave out the last bird and test again.
    static int previewMask(int[][] board, int[] preview, int empty) {
        int mask = 0;
        for (int x = 0; x < WIDTH && empty > 3; x++) {
            int y = landing(board, x);
            if (y < 0) continue;
            mask |= 1 << x;
            board[x][y] = preview[x];
            empty--;
        }
        while (mask != 0 && critical(empty) && !hasMatch(board) && hint(board, true) == null) {
            int x = Integer.SIZE - 1 - Integer.numberOfLeadingZeros(mask);
            board[x][landing(board, x) + 1] = BoardRules.EMPTY;
            mask &= ~(1 << x);
            empty++;
        }
        for (int x = 0; x < WIDTH; x++) {
            if ((mask & (1 << x)) != 0) board[x][landing(board, x) + 1] = BoardRules.EMPTY;
        }
        return mask;
    }

    static int[][] opening(Random random, boolean guided) {
        int[][] board = new int[WIDTH][HEIGHT];
        int[][] settled = new int[WIDTH][HEIGHT];
        for (int attempt = 0; attempt < 12; attempt++) {
            for (int[] column : board) {
                Arrays.fill(column, BoardRules.EMPTY);
                for (int y = HEIGHT - OPENING_ROWS; y < HEIGHT; y++) column[y] = nextColor(random, 1);
            }
            var groups = BoardRules.matches(board);
            // Let the player cause the first pop. With even rows, a scoring
            // throw must make its match where the bird lands.
            // Accept a naturally rolled big opener once. Later rolls still favor a quick start.
            if (!guided && !groups.isEmpty() && groups.size() <= (attempt == 0 ? 2 : 1)
                    && playableAfterClear(board, groups, settled, attempt == 0 ? 7 : 5)) return board;
            if (groups.isEmpty() && hint(board, false) != null) return board;
        }
        // Reserve a pair and a separated donor. Fill around them without creating triples.
        for (int[] column : board) Arrays.fill(column, BoardRules.EMPTY);
        int top = HEIGHT - OPENING_ROWS;
        int pair = random.nextInt(WIDTH - 1);
        int donor = (pair + 3 + random.nextInt(WIDTH - 4)) % WIDTH;
        board[pair][top] = board[pair + 1][top] = board[donor][top] = nextColor(random, 1);
        for (int y = top; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (board[x][y] != BoardRules.EMPTY) continue;
                int first = random.nextInt(colors(1));
                // At most three neighbours are occupied at this point.
                for (int offset = 0; offset < colors(1); offset++) {
                    board[x][y] = PALETTE[(first + offset) % colors(1)];
                    if (!hasMatch(board)) break;
                }
            }
        }
        return board;
    }

    private static boolean playableAfterClear(int[][] board, List<List<BoardRules.Cell>> groups,
                                              int[][] settled, int maxGroup) {
        for (int x = 0; x < WIDTH; x++) System.arraycopy(board[x], 0, settled[x], 0, HEIGHT);
        // Preserve the same anchor and color as the live merge.
        for (List<BoardRules.Cell> group : groups) {
            if (group.size() > maxGroup) return false;
            var survivor = group.size() >= 4 ? anchor(group) : null;
            for (var cell : group) {
                if (!cell.equals(survivor)) settled[cell.x()][cell.y()] = BoardRules.EMPTY;
            }
        }
        for (int[] column : settled) {
            int write = HEIGHT;
            for (int y = HEIGHT - 1; y >= 0; y--) {
                if (column[y] != BoardRules.EMPTY) column[--write] = column[y];
            }
            Arrays.fill(column, 0, write, BoardRules.EMPTY);
        }
        return !hasMatch(settled) && hint(settled, true) != null;
    }

    // Every connected set of at least three contains a cell with two same-colour neighbours.
    static boolean hasMatch(int[][] board) {
        for (int x = 0; x < board.length; x++) {
            for (int y = board[x].length - 1; y >= 0; y--) {
                int c = BoardRules.colorOf(board[x][y]);
                if (c < 0) continue;
                int count = 0;
                if (x > 0 && BoardRules.colorOf(board[x - 1][y]) == c) count++;
                if (x + 1 < board.length && BoardRules.colorOf(board[x + 1][y]) == c) count++;
                if (y > 0 && BoardRules.colorOf(board[x][y - 1]) == c) count++;
                if (y + 1 < board[x].length && BoardRules.colorOf(board[x][y + 1]) == c) count++;
                if (count >= 2) return true;
            }
        }
        return false;
    }

    static int landing(int[][] board, int target) {
        int row = board[target].length - 1;
        while (row >= 0 && board[target][row] != BoardRules.EMPTY) row--;
        return row;
    }

    static boolean canLift(int[][] board, int x, int y) {
        return BoardRules.canPick(board, x, y) && BoardRules.colorOf(board[x][y]) >= 0;
    }

    // Search at most two throws. Restore each column before returning, even on a successful probe.
    static BoardRules.Move hint(int[][] board, boolean allowSetup) {
        BoardRules.Move move = search(board, false);
        return move == null && allowSetup ? search(board, true) : move;
    }

    private static BoardRules.Move search(int[][] board, boolean setup) {
        for (int source = 0; source < WIDTH; source++) {
            int[] column = board[source];
            for (int row = 0; row < HEIGHT; row++) {
                if (!canLift(board, source, row)) continue;
                int tile = column[row];
                System.arraycopy(column, 0, column, 1, row);
                column[0] = BoardRules.EMPTY;
                BoardRules.Move move = null;
                for (int target = 0; target < WIDTH; target++) {
                    if (source == target) continue;
                    int y = landing(board, target);
                    if (y < 0) continue;
                    board[target][y] = tile;
                    boolean works = setup ? search(board, false) != null : hasMatch(board);
                    board[target][y] = BoardRules.EMPTY;
                    if (works) {
                        move = new BoardRules.Move(new BoardRules.Cell(source, row), new BoardRules.Cell(target, y));
                        break;
                    }
                }
                System.arraycopy(column, 1, column, 0, row);
                column[row] = tile;
                if (move != null) return move;
            }
        }
        return null;
    }
}
