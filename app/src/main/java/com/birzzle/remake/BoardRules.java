package com.birzzle.remake;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.function.IntBinaryOperator;

final class BoardRules {
    static final int COLUMNS = 6;
    static final int COLORS = 8;
    static final int EMPTY = -1;
    static final int BRAMBLE = 50;
    static final int LETTER = 100;
    static final int POWER = 200;

    record Cell(int x, int y) {}
    record Move(Cell from, Cell to) {}

    enum Power {
        EMBER, SWEEP, PRISM, VORTEX;

        private static final Power[] KINDS = values();

        static int tileFor(int color, int groupSize) {
            return POWER + COLORS * Math.min(groupSize - 4, KINDS.length - 1) + color;
        }

        static Power of(int tile) {
            return KINDS[(tile - POWER) / COLORS];
        }
    }

    private BoardRules() {}

    static int[][] read(int rows, IntBinaryOperator tileAt) {
        return read(COLUMNS, rows, tileAt);
    }

    static int[][] read(int columns, int rows, IntBinaryOperator tileAt) {
        int[][] tiles = new int[columns][rows];
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) tiles[x][y] = tileAt.applyAsInt(x, y);
        }
        return tiles;
    }

    static boolean inside(int[][] tiles, int x, int y) {
        return x >= 0 && x < tiles.length && y >= 0 && y < tiles[0].length;
    }

    static boolean canSwap(int[][] tiles, Cell a, Cell b) {
        return inside(tiles, a.x, a.y) && inside(tiles, b.x, b.y)
                && canSwap(a, tiles[a.x][a.y], b, tiles[b.x][b.y]);
    }

    static boolean canSwap(Cell a, int first, Cell b, int second) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y) == 1 && movable(first) && movable(second);
    }

    static int colorOf(int tile) {
        if (tile >= POWER) return (tile - POWER) % COLORS;
        if (tile >= 0 && tile < COLORS) return tile;
        return -1;
    }

    private static boolean movable(int tile) {
        return colorOf(tile) >= 0;
    }

    /**
     * Stacking rule: a bird can be lifted when at least one of its four neighbours inside the board
     * is empty. The frame, the floor and the open sky above row 0 are walls, not gaps — otherwise
     * every bird on the bottom row or in an edge column would be liftable even when boxed in.
     */
    static boolean canPick(int[][] tiles, int x, int y) {
        if (!inside(tiles, x, y) || tiles[x][y] == EMPTY) return false;
        return x > 0 && tiles[x - 1][y] == EMPTY
                || x < tiles.length - 1 && tiles[x + 1][y] == EMPTY
                || y > 0 && tiles[x][y - 1] == EMPTY
                || y < tiles[0].length - 1 && tiles[x][y + 1] == EMPTY;
    }

    static boolean swapMakesMatch(int[][] tiles, Cell a, Cell b) {
        if (!canSwap(tiles, a, b)) return false;
        int first = tiles[a.x][a.y], second = tiles[b.x][b.y];
        if (first == second) return false;
        tiles[a.x][a.y] = second;
        tiles[b.x][b.y] = first;
        boolean match = groupAt(tiles, a) || groupAt(tiles, b);
        tiles[a.x][a.y] = first;
        tiles[b.x][b.y] = second;
        return match;
    }

    static boolean moveMakesMatch(int[][] tiles, Cell from, Cell to) {
        if (!inside(tiles, from.x, from.y) || !inside(tiles, to.x, to.y)) return false;
        if (from.x == to.x && from.y == to.y) return false;
        int moving = tiles[from.x][from.y];
        if (!normal(moving)) return false;
        int target = tiles[to.x][to.y];
        if (target != EMPTY && !normal(target)) return false;
        if (target == moving) return false;
        tiles[from.x][from.y] = target;
        tiles[to.x][to.y] = moving;
        boolean match = groupAt(tiles, to) || (target != EMPTY && groupAt(tiles, from));
        tiles[from.x][from.y] = moving;
        tiles[to.x][to.y] = target;
        return match;
    }

    static Move findMove(int[][] tiles) {
        for (int x = 0; x < tiles.length; x++) {
            for (int y = 0; y < tiles[0].length; y++) {
                if (tiles[x][y] >= POWER) {
                    Cell origin = new Cell(x, y);
                    return new Move(origin, origin);
                }
            }
        }
        for (int x = 0; x < tiles.length; x++) {
            for (int y = 0; y < tiles[0].length; y++) {
                if (!movable(tiles[x][y])) continue;
                Cell origin = new Cell(x, y), right = new Cell(x + 1, y), down = new Cell(x, y + 1);
                if (swapMakesMatch(tiles, origin, right)) return new Move(origin, right);
                if (swapMakesMatch(tiles, origin, down)) return new Move(origin, down);
            }
        }
        for (int fx = 0; fx < tiles.length; fx++) {
            for (int fy = 0; fy < tiles[0].length; fy++) {
                if (!movable(tiles[fx][fy])) continue;
                Cell origin = new Cell(fx, fy);
                for (int tx = 0; tx < tiles.length; tx++) {
                    for (int ty = 0; ty < tiles[0].length; ty++) {
                        Cell target = new Cell(tx, ty);
                        if (moveMakesMatch(tiles, origin, target)) return new Move(origin, target);
                    }
                }
            }
        }
        return null;
    }

    static List<List<Cell>> matches(int[][] tiles) {
        int rows = tiles[0].length;
        boolean[] seen = new boolean[tiles.length * rows];
        int[] positions = new int[seen.length];
        List<List<Cell>> matches = new ArrayList<>();
        for (int x = 0; x < tiles.length; x++) {
            for (int y = 0; y < rows; y++) {
                int color = colorOf(tiles[x][y]);
                if (seen[x * rows + y] || color < 0) continue;
                int count = collect(tiles, x, y, color, seen, positions, 0);
                if (count < 3) continue;
                // Materialize only scoring groups, preserving visit order for power placement.
                List<Cell> group = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    group.add(new Cell(positions[i] / rows, positions[i] % rows));
                }
                matches.add(group);
            }
        }
        return matches;
    }

    private static boolean groupAt(int[][] tiles, Cell cell) {
        int color = colorOf(tiles[cell.x][cell.y]);
        if (color < 0) return false;
        boolean[] seen = new boolean[tiles.length * tiles[0].length];
        return collect(tiles, cell.x, cell.y, color, seen, null, 0) >= 3;
    }

    private static int collect(int[][] tiles, int x, int y, int color, boolean[] seen,
                               int[] positions, int count) {
        if (positions == null && count >= 3) return count;
        if (!inside(tiles, x, y)) return count;
        int index = x * tiles[0].length + y;
        if (seen[index] || colorOf(tiles[x][y]) != color) return count;
        seen[index] = true;
        if (positions != null) positions[count] = index;
        count = collect(tiles, x + 1, y, color, seen, positions, count + 1);
        count = collect(tiles, x - 1, y, color, seen, positions, count);
        count = collect(tiles, x, y + 1, color, seen, positions, count);
        return collect(tiles, x, y - 1, color, seen, positions, count);
    }

    static int[][] opening(int rows, int letter, Random random) {
        return opening(COLUMNS, rows, letter, random);
    }

    static int[][] opening(int columns, int rows, int letter, Random random) {
        int[][] tiles = new int[columns][rows];
        for (int[] column : tiles) {
            Arrays.fill(column, EMPTY);
            Arrays.fill(column, rows - 4, rows, 0);
        }
        if (letter >= LETTER) tiles[random.nextInt(columns)][rows - 1] = letter;
        if (!recolor(tiles, random)) throw new IllegalStateException("Opening template has no legal move");
        return tiles;
    }

    static boolean recolor(int[][] tiles, Random random) {
        for (int attempt = 0; attempt < 24; attempt++) {
            for (int x = 0; x < tiles.length; x++) {
                for (int y = 0; y < tiles[0].length; y++) {
                    if (normal(tiles[x][y])) tiles[x][y] = random.nextInt(COLORS);
                }
            }
            if (matches(tiles).isEmpty() && findMove(tiles) != null) return true;
        }
        for (int x = 1; x < tiles.length - 1; x++) {
            for (int y = 0; y < tiles[0].length; y++) {
                if (!normal(tiles[x - 1][y]) || !normal(tiles[x][y]) || !normal(tiles[x + 1][y])) continue;
                for (int offset : new int[]{-1, 1}) {
                    int donor = y + offset;
                    if (!inside(tiles, x, donor) || !normal(tiles[x][donor])) continue;
                    fillPattern(tiles);
                    tiles[x - 1][y] = tiles[x + 1][y] = tiles[x][donor] = 0;
                    return true;
                }
            }
        }
        fillPattern(tiles);
        return false;
    }

    private static void fillPattern(int[][] tiles) {
        for (int x = 0; x < tiles.length; x++) {
            for (int y = 0; y < tiles[0].length; y++) {
                if (normal(tiles[x][y])) tiles[x][y] = 1 + (x + 2 * y) % (COLORS - 1);
            }
        }
    }

    private static boolean normal(int tile) {
        return tile >= 0 && tile < COLORS;
    }

    // A marked power is already queued or fired. Overlapping blasts need only one mark.
    static Power blast(int[][] tiles, Cell origin, boolean[][] clear, Queue<Cell> trigger) {
        Power power = Power.of(tiles[origin.x][origin.y]);
        clear[origin.x][origin.y] = true;
        for (int x = 0; x < tiles.length; x++) {
            for (int y = 0; y < tiles[0].length; y++) {
                if (clear[x][y] || tiles[x][y] == EMPTY) continue;
                int dx = Math.abs(x - origin.x), dy = Math.abs(y - origin.y);
                boolean hit = switch (power) {
                    case EMBER -> dx <= 1 && dy <= 1;
                    case SWEEP -> x == origin.x && y >= origin.y
                            || dx <= 1 && y >= tiles[0].length - 2;
                    case PRISM -> x == origin.x || y == origin.y;
                    case VORTEX -> dx + dy <= 6;
                };
                if (!hit) continue;
                clear[x][y] = true;
                if (tiles[x][y] >= POWER) trigger.add(new Cell(x, y));
            }
        }
        return power;
    }
}
