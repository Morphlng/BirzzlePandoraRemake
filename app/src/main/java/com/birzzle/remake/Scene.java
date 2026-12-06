package com.birzzle.remake;

public abstract class Scene {
    protected Assets assets;

    public abstract void enter(Assets assets);

    public void update(float dt) {
    }

    public abstract void draw(Gfx g);

    public Scene onTouch(int action, float x, float y) {
        return null;
    }
}
