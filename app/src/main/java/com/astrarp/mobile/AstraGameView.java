package com.astrarp.mobile;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

public class AstraGameView extends GLSurfaceView {
    private final AstraRenderer renderer;
    private int joystickPointer = -1;
    private float joyX, joyY;
    private float cameraX, cameraY;

    public AstraGameView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        renderer = new AstraRenderer(context);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        int pointer = event.getPointerId(index);
        float x = event.getX(index), y = event.getY(index);
        float w = getWidth(), h = getHeight();

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (x < w * 0.48f && joystickPointer == -1) {
                joystickPointer = pointer;
                updateJoystick(x, y, w, h);
            } else {
                cameraX = x;
                cameraY = y;
            }
            return true;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < event.getPointerCount(); i++) {
                int id = event.getPointerId(i);
                float px = event.getX(i), py = event.getY(i);
                if (id == joystickPointer) updateJoystick(px, py, w, h);
                else {
                    renderer.dragCamera(px - cameraX, py - cameraY);
                    cameraX = px;
                    cameraY = py;
                }
            }
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
                || action == MotionEvent.ACTION_CANCEL) {
            if (pointer == joystickPointer) {
                joystickPointer = -1;
                joyX = 0f;
                joyY = 0f;
                renderer.setDriveInput(0f, 0f);
            }
            return true;
        }
        return true;
    }

    private void updateJoystick(float x, float y, float w, float h) {
        float centerX = w * 0.18f;
        float centerY = h * 0.78f;
        float radius = Math.min(w, h) * 0.14f;
        float dx = x - centerX, dy = y - centerY;
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        if (length > radius) { dx *= radius / length; dy *= radius / length; }
        joyX = dx / radius;
        joyY = -dy / radius;
        renderer.setDriveInput(joyX, joyY);
    }
}
