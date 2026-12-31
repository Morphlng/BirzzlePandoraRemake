package com.birzzle.remake;

import android.view.MotionEvent;

public abstract class Scene {
    protected Assets assets;
    protected GameStore store;
    private Ui.Box pressed;
    private boolean inside;

    void enter(Assets assets, GameStore store) {
        this.store = store;
        bindAssets(assets);
    }

    void bindAssets(Assets assets) {
        this.assets = assets;
    }

    public void update(float dt, double activeSeconds) {
    }

    public abstract void draw(Gfx g);

    public Scene onTouch(int action, float x, float y) {
        return null;
    }

    void suspend() {}

    boolean samplesDrag() { return false; }

    boolean needsFrames() { return true; }

    final boolean pressed(Ui.Box box) {
        return inside && box.equals(pressed);
    }

    Scene onBack() {
        return null;
    }

    final int tap(int action, float x, float y, Ui.Box... buttons) {
        if (action == MotionEvent.ACTION_CANCEL) pressed = null;
        if (action == MotionEvent.ACTION_MOVE && pressed != null) inside = pressed.hits(x, y);
        if (action == MotionEvent.ACTION_DOWN) {
            pressed = null;
            inside = true;
            for (Ui.Box button : buttons) {
                if (!button.hits(x, y)) continue;
                pressed = button;
                break;
            }
        } else if (action == MotionEvent.ACTION_UP) {
            Ui.Box start = pressed;
            pressed = null;
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i].equals(start) && buttons[i].hits(x, y)) return i;
            }
        }
        return -1;
    }
}
