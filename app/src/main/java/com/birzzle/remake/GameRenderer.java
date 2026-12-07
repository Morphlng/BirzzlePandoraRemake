package com.birzzle.remake;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.os.SystemClock;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameRenderer implements GLSurfaceView.Renderer {
    private final Context mContext;
    private final GameStore mStore;
    private Gfx mGfx;
    private Assets mAssets;
    private Scene mScene;
    private long mLastNs;
    private float mScale;
    private int mViewX, mViewY;

    public GameRenderer(Context context, GameStore store) {
        mContext = context;
        mStore = store;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        mGfx = new Gfx();
        mAssets = new Assets(mContext.getAssets());
        if (mScene == null) switchScene(new MenuScene());
        else mScene.bindAssets(mAssets);
        mLastNs = 0;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        mScale = Math.min(width / Gfx.VW, height / Gfx.VH);
        int vw = Math.round(Gfx.VW * mScale);
        int vh = Math.round(Gfx.VH * mScale);
        mViewX = (width - vw) / 2;
        mViewY = (height - vh) / 2;
        GLES20.glViewport(mViewX, height - mViewY - vh, vw, vh);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        double active = mLastNs == 0 ? 0 : (now - mLastNs) / 1_000_000_000.0;
        float dt = (float) Math.min(0.05, active);
        mLastNs = now;

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        if (mScene != null) {
            mScene.update(dt, active);
            mGfx.begin();
            mScene.draw(mGfx);
            mGfx.end();
        }
        long spent = System.nanoTime() - now;
        long frame = 16_666_667L;
        if (spent < frame) {
            SystemClock.sleep((frame - spent) / 1_000_000L);
        }
    }

    private void switchScene(Scene scene) {
        mScene = scene;
        mScene.enter(mAssets, mStore);
        mLastNs = 0;
    }

    void suspendInput() {
        if (mScene != null) mScene.onTouch(android.view.MotionEvent.ACTION_CANCEL, 0, 0);
        mLastNs = 0;
    }

    void resetClock() {
        mLastNs = 0;
    }

    boolean onBack() {
        if (mScene == null) return false;
        mScene.onTouch(android.view.MotionEvent.ACTION_CANCEL, 0, 0);
        Scene next = mScene.onBack();
        if (next != null && next != mScene) switchScene(next);
        return next != null;
    }

    public void onTouch(int action, float x, float y) {
        if (mScene != null && mScale > 0) {
            Scene next = mScene.onTouch(action, (x - mViewX) / mScale, (y - mViewY) / mScale);
            if (next != null && next != mScene) {
                switchScene(next);
            }
        }
    }
}
