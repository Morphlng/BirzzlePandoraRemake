package com.birzzle.remake;

/** 场景基类。 */
public abstract class Scene {
    protected Assets assets;

    public abstract void enter(Assets assets);

    public void update(float dt) {
    }

    public abstract void draw(Gfx g);

    /** 返回非 null 表示请求切换场景。 */
    public Scene onTouch(int action, float x, float y) {
        return null;
    }
}
