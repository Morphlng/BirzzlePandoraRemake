package com.birzzle.remake;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

public class GameView extends GLSurfaceView {
    private final GameRenderer mRenderer;
    private int pointer = -1;
    private DragSample drag;

    public GameView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        GameStore store = GameStore.open(context);
        Audio.init(context, store);
        mRenderer = new GameRenderer(context, store, this);
        setRenderer(mRenderer);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
        setKeepScreenOn(true);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        final int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            pointer = -1;
            drag = null;
            queueEvent(() -> mRenderer.onTouch(MotionEvent.ACTION_CANCEL, 0, 0));
            return true;
        }
        if (action == MotionEvent.ACTION_DOWN) pointer = event.getPointerId(0);
        if (pointer == -1) return true;
        int index = event.findPointerIndex(pointer);
        if (index < 0) return true;
        float x = event.getX(index), y = event.getY(index);
        if (action == MotionEvent.ACTION_DOWN && mRenderer.samplesDrag()) {
            requestUnbufferedDispatch(event);
            DragSample gesture = new DragSample();
            drag = gesture;
            queueEvent(() -> mRenderer.startDrag(gesture, x, y));
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE && drag != null) {
            drag.offer(x, y);
            return true;
        }
        queueEvent(() -> mRenderer.onTouch(action, x, y));
        if (action == MotionEvent.ACTION_UP) {
            pointer = -1;
            drag = null;
        }
        return true;
    }

    @Override
    public void onPause() {
        pointer = -1;
        drag = null;
        queueEvent(mRenderer::suspendInput);
        super.onPause();
    }

    @Override
    public void onResume() {
        queueEvent(mRenderer::resetClock);
        super.onResume();
    }

    void navigateBack(Runnable onMenuBack) {
        pointer = -1;
        drag = null;
        queueEvent(() -> {
            if (!mRenderer.onBack()) post(onMenuBack);
        });
    }
}
