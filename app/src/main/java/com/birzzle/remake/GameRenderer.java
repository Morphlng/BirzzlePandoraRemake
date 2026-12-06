package com.birzzle.remake;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.os.SystemClock;
import android.util.Log;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameRenderer implements GLSurfaceView.Renderer {
    private final Context mContext;
    private Gfx mGfx;
    private Assets mAssets;
    private Scene mScene;
    private long mLastNs;
    private int mWidth, mHeight;
    private float mScale = 1f;
    private int mViewX, mViewY;

    public GameRenderer(Context context) {
        mContext = context;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        Audio.init(mContext);
        mGfx = new Gfx();
        mAssets = new Assets(mContext.getAssets());
        switchScene(new MenuScene());
        mLastNs = System.nanoTime();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        mWidth = width;
        mHeight = height;
        mScale = Math.min(width / Gfx.VW, height / Gfx.VH);
        int vw = Math.round(Gfx.VW * mScale);
        int vh = Math.round(Gfx.VH * mScale);
        mViewX = (width - vw) / 2;
        mViewY = (height - vh) / 2;
        GLES20.glViewport(mViewX, mViewY, vw, vh);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - mLastNs) / 1_000_000_000f);
        mLastNs = now;

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        if (mScene != null) {
            mScene.update(dt);
            mGfx.begin();
            mScene.draw(mGfx);
            mGfx.end();
        }
        // 限制 60fps，避免 GLSurfaceView 空转把 CPU 拉满
        long spent = System.nanoTime() - now;
        long frame = 16_666_667L;
        if (spent < frame) {
            SystemClock.sleep((frame - spent) / 1_000_000L);
        }
    }

    private void switchScene(Scene scene) {
        mScene = scene;
        mScene.enter(mAssets);
    }

    /** 屏幕坐标 → 虚拟 640x960 坐标 */
    private float[] toVirtual(float x, float y) {
        return new float[]{(x - mViewX) / mScale, (y - mViewY) / mScale};
    }

    public void onTouch(int action, float x, float y) {
        float[] v = toVirtual(x, y);
        if (mScene != null) {
            Scene next = mScene.onTouch(action, v[0], v[1]);
            if (next != null && next != mScene) {
                switchScene(next);
            }
        }
    }
}
