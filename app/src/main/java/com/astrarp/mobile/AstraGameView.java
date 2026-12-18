package com.astrarp.mobile;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

public class AstraGameView extends GLSurfaceView {
    private final AstraRenderer renderer;
    private float cameraX,cameraY;
    public AstraGameView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        setEGLConfigChooser(5, 6, 5, 0, 16, 0);
        setPreserveEGLContextOnPause(true);
        renderer=new AstraRenderer(context);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }
    public void setDriveControls(float steering,float gas,float brake) { renderer.setDriveControls(steering,gas,brake); }
    public float getSpeed() { return renderer.getSpeed(); }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int action=e.getActionMasked(), index=e.getActionIndex();
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN) {
            cameraX=e.getX(index); cameraY=e.getY(index); return true;
        }
        if(action==MotionEvent.ACTION_MOVE) {
            for(int i=0;i<e.getPointerCount();i++) {
                float x=e.getX(i),y=e.getY(i);
                if(y<getHeight()*0.66f && x>getWidth()*0.30f && x<getWidth()*0.78f) {
                    renderer.dragCamera(x-cameraX,y-cameraY);
                    cameraX=x; cameraY=y;
                }
            }
            return true;
        }
        return true;
    }
}
