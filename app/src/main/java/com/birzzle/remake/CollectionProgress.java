package com.birzzle.remake;

import java.util.Random;

final class CollectionProgress {
    static final int SLOTS = 6;
    private int slots;
    private int collected;
    private int completed;

    boolean has(int slot) { return (slots & (1 << slot)) != 0; }
    int collected() { return collected; }
    int level() { return completed + 1; }
    int coins() { return collected + 5 * completed; }

    int nextMissing(Random random) {
        int start = random.nextInt(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            int slot = (start + i) % SLOTS;
            if (!has(slot)) return slot;
        }
        throw new IllegalStateException("Completed collections must start a new round");
    }

    boolean collect(int slot) {
        if (slot < 0 || slot >= SLOTS || has(slot)) return false;
        slots |= 1 << slot;
        collected++;
        if (slots == (1 << SLOTS) - 1) {
            slots = 0;
            completed++;
        }
        return true;
    }
}
