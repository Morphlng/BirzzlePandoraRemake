package com.birzzle.remake;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameRenderer implements GLSurfaceView.Renderer {
    private final Context mContext;
    private final GameStore mStore;
    private Gfx mGfx;
    private Assets mAssets;
    private Scene mScene;
    private volatile boolean samplesDrag;
    private DragSample drag;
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
            deliverMove();
            mScene.update(dt, active);
            mGfx.begin();
            mScene.draw(mGfx);
            mGfx.end();
        }
    }

    private void switchScene(Scene scene) {
        drag = null;
        mScene = scene;
        mScene.enter(mAssets, mStore);
        samplesDrag = scene.samplesDrag();
        mLastNs = 0;
    }

    void suspendInput() {
        drag = null;
        if (mScene != null) {
            mScene.onTouch(MotionEvent.ACTION_CANCEL, 0, 0);
            mScene.suspend();
        }
        mLastNs = 0;
    }

    void resetClock() {
        mLastNs = 0;
    }

    boolean onBack() {
        drag = null;
        if (mScene == null) return false;
        mScene.onTouch(MotionEvent.ACTION_CANCEL, 0, 0);
        Scene next = mScene.onBack();
        if (next != null && next != mScene) switchScene(next);
        return next != null;
    }

    boolean samplesDrag() { return samplesDrag; }

    void startDrag(DragSample gesture, float x, float y) {
        drag = gesture;
        onTouch(MotionEvent.ACTION_DOWN, x, y);
    }

    private void deliverMove() {
        if (drag != null && drag.poll()) onTouch(MotionEvent.ACTION_MOVE, drag.x, drag.y);
    }

    public void onTouch(int action, float x, float y) {
        if (action == MotionEvent.ACTION_UP) deliverMove();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) drag = null;
        if (mScene != null && mScale > 0) {
            Scene next = mScene.onTouch(action, (x - mViewX) / mScale, (y - mViewY) / mScale);
            if (next != null && next != mScene) {
                switchScene(next);
            }
        }
    }
}
