package com.birzzle.remake;

import java.util.Arrays;

final class ModeObjective {
    static final int WAVES = 3;
    static final int CANOPY_TARGET = 45;
    static final int COLOR_TARGET = 5;

    private final GameMode mode;
    private final boolean[][] ice;
    private int wave = 1;
    private int iceLeft;
    private int cleared;
    private int colors;
    private boolean won;

    ModeObjective(GameMode mode) {
        this.mode = mode;
        ice = new boolean[BoardRules.COLUMNS][mode.rows];
        if (mode == GameMode.FROST) freezeWave();
    }

    private void freezeWave() {
        for (boolean[] column : ice) Arrays.fill(column, false);
        iceLeft = 0;
        for (int x = 0; x < ice.length; x++) {
            ice[x][mode.rows - 1 - (x + wave) % 3] = true;
            iceLeft++;
            if (x < wave - 1) {
                ice[x][mode.rows - 4] = true;
                iceLeft++;
            }
        }
    }

    boolean frozen(int x, int y) { return ice[x][y]; }
    int wave() { return wave; }
    int iceLeft() { return iceLeft; }
    int cleared() { return cleared; }
    int colorCount() { return Integer.bitCount(colors); }
    boolean won() { return won; }

    void clear(int x, int y, int value) {
        if (mode == GameMode.FROST && ice[x][y]) {
            ice[x][y] = false;
            iceLeft--;
        } else if (mode == GameMode.CANOPY && value >= 0 && value < BoardRules.COLORS) {
            cleared++;
            colors |= 1 << value;
        }
    }

    void finishClear() {
        if (mode == GameMode.FROST && iceLeft == 0) {
            if (wave == WAVES) won = true;
            else {
                wave++;
                freezeWave();
            }
        } else if (mode == GameMode.CANOPY) {
            won = cleared >= CANOPY_TARGET && colorCount() >= COLOR_TARGET;
        }
    }
}
