package com.birzzle.remake;

/** One gesture. The UI thread publishes positions, the GL thread consumes the newest pair. */
final class DragSample {
    private float nextX, nextY;
    private boolean dirty;
    float x, y;

    synchronized void offer(float x, float y) {
        nextX = x;
        nextY = y;
        dirty = true;
    }

    synchronized boolean poll() {
        if (!dirty) return false;
        dirty = false;
        x = nextX;
        y = nextY;
        return true;
    }
}
