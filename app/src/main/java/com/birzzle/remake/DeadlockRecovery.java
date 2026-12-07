package com.birzzle.remake;

final class DeadlockRecovery {
    enum Action { NONE, RISE, SHUFFLE }

    private float remaining;
    private int forcedRows;
    private boolean waitingForRise;

    void schedule(boolean playable) {
        if (playable) {
            remaining = 0;
            forcedRows = 0;
        } else if (remaining == 0 && !waitingForRise) {
            remaining = 0.5f;
        }
    }

    boolean due(float seconds) {
        if (!pending()) return false;
        remaining = Math.max(0, remaining - seconds);
        return remaining == 0;
    }

    Action choose(boolean playable, boolean room) {
        if (playable) {
            schedule(true);
            return Action.NONE;
        }
        if (room && forcedRows < 2) {
            forcedRows++;
            return Action.RISE;
        }
        return Action.SHUFFLE;
    }

    void shuffled(boolean playable) {
        waitingForRise = !playable;
        forcedRows = 0;
    }

    void rowAdded() { waitingForRise = false; }
    boolean pending() { return remaining > 0; }
    boolean waitingForRise() { return waitingForRise; }
}
