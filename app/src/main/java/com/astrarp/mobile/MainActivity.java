package com.astrarp.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private AstraGameView gameView;
    private HudView hud;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        hideSystemUi();

        FrameLayout root = new FrameLayout(this);
        gameView = new AstraGameView(this);
        hud = new HudView();
        root.addView(gameView, new FrameLayout.LayoutParams(-1, -1));
        root.addView(hud, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private class HudView extends View {
        private final Paint p = new Paint(3);
        private int steerPointer=-1, gasPointer=-1, brakePointer=-1;
        private float steer=0f, gas=0f, brake=0f;
        HudView() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w=getWidth(), h=getHeight(), unit=Math.min(w,h);
            drawButton(c,w*0.10f,h*0.82f,unit*0.075f,"◀", steer<0);
            drawButton(c,w*0.25f,h*0.82f,unit*0.075f,"▶", steer>0);
            drawButton(c,w*0.84f,h*0.82f,unit*0.082f,"ГАЗ", gas>0);
            drawButton(c,w*0.94f,h*0.82f,unit*0.082f,"ТОРМОЗ", brake>0);

            // Compact digital speedometer.
            float boxW=unit*0.30f, boxH=unit*0.105f, left=w-boxW-unit*0.035f, top=unit*0.035f;
            p.setColor(Color.argb(185,8,13,18)); c.drawRoundRect(left,top,left+boxW,top+boxH,18,18,p);
            p.setColor(Color.WHITE); p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
            p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(unit*0.060f);
            c.drawText(String.valueOf(Math.round(gameView.getSpeed()))+"",left+boxW*0.72f,top+boxH*0.70f,p);
            p.setTextAlign(Paint.Align.LEFT); p.setTextSize(unit*0.022f);
            c.drawText("KM/H",left+boxW*0.76f,top+boxH*0.68f,p);
            p.setColor(Color.argb(220,255,255,255)); p.setTextSize(unit*0.020f);
            c.drawText("ASTRA RP  •  BRABUS",left+unit*0.018f,top+boxH*0.34f,p);
        }

        private void drawButton(Canvas c,float x,float y,float r,String label,boolean active) {
            p.setColor(active?Color.argb(190,35,135,210):Color.argb(125,10,17,25));
            c.drawCircle(x,y,r,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3);
            p.setColor(Color.argb(210,235,245,250)); c.drawCircle(x,y,r,p); p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE); p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(label.length()>4?r*0.30f:r*0.70f);
            c.drawText(label,x,y+r*0.12f,p);
        }

        private int controlAt(float x,float y) {
            float w=getWidth(),h=getHeight(),r=Math.min(w,h)*0.10f;
            if(y<h*0.67f) return 0;
            if(Math.hypot(x-w*0.10f,y-h*0.82f)<r) return 1;
            if(Math.hypot(x-w*0.25f,y-h*0.82f)<r) return 2;
            if(Math.hypot(x-w*0.84f,y-h*0.82f)<r) return 3;
            if(Math.hypot(x-w*0.94f,y-h*0.82f)<r) return 4;
            return 0;
        }
        private void apply() {
            gameView.setDriveControls(steer,gas,brake);
            invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int a=e.getActionMasked(), idx=e.getActionIndex(), id=e.getPointerId(idx);
            if(a==MotionEvent.ACTION_DOWN || a==MotionEvent.ACTION_POINTER_DOWN) {
                int control=controlAt(e.getX(idx),e.getY(idx));
                if(control==0) return false;
                if(control==1||control==2) steerPointer=id;
                if(control==3) gasPointer=id;
                if(control==4) brakePointer=id;
                updatePointers(e); apply(); return true;
            }
            if(a==MotionEvent.ACTION_MOVE) { updatePointers(e); apply(); return true; }
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP||a==MotionEvent.ACTION_CANCEL) {
                if(id==steerPointer) steerPointer=-1;
                if(id==gasPointer) gasPointer=-1;
                if(id==brakePointer) brakePointer=-1;
                updatePointers(e); apply(); return true;
            }
            return true;
        }
        private void updatePointers(MotionEvent e) {
            steer=gas=brake=0f;
            for(int i=0;i<e.getPointerCount();i++) {
                int id=e.getPointerId(i);
                if(id==steerPointer) steer=e.getX(i)<getWidth()*0.175f?-1f:1f;
                if(id==gasPointer) gas=1f;
                if(id==brakePointer) brake=1f;
            }
        }
    }

    @Override protected void onPause(){super.onPause();if(gameView!=null)gameView.onPause();}
    @Override protected void onResume(){super.onResume();if(gameView!=null)gameView.onResume();hideSystemUi();}
}
