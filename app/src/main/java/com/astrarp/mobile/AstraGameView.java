package com.astrarp.mobile;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

public class AstraGameView extends GLSurfaceView {
    private final AstraRenderer renderer;
    private float lastX, lastY;

    public AstraGameView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        renderer = new AstraRenderer(context);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        if (event.getAction() == MotionEvent.ACTION_MOVE) {
            renderer.drag(x - lastX, y - lastY);
        }
        lastX = x;
        lastY = y;
        return true;
    }
}
