package com.astrarp.mobile;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private AstraGameView gameView;
    private HudView hud;
    private ToneGenerator uiTone;
    private int lastSoundMission=1;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        hideSystemUi();
        WindowManager.LayoutParams displayParams=getWindow().getAttributes();
        displayParams.preferredRefreshRate=120f;
        getWindow().setAttributes(displayParams);
        uiTone = new ToneGenerator(AudioManager.STREAM_MUSIC, 45);

        FrameLayout root = new FrameLayout(this);
        gameView = new AstraGameView(this);
        hud = new HudView();
        root.addView(gameView, new FrameLayout.LayoutParams(-1, -1));
        root.addView(hud, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private void setRefreshRate(float rate){WindowManager.LayoutParams lp=getWindow().getAttributes();lp.preferredRefreshRate=rate;getWindow().setAttributes(lp);}

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private class HudView extends View {
        private final Paint p = new Paint(3);
        private int steerPointer=-1, gasPointer=-1, brakePointer=-1, reversePointer=-1, nitroPointer=-1;
        private boolean settingsOpen=false, highGraphics=true, fps120=true;
        private float steer=0f, gas=0f, brake=0f, reverse=0f, nitro=0f, steerDirection=0f;
        HudView() { super(MainActivity.this); }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            postInvalidateDelayed(16);
            int currentMission=gameView.getMissionNumber();
            if(currentMission>lastSoundMission && uiTone!=null){uiTone.startTone(ToneGenerator.TONE_PROP_ACK,180);lastSoundMission=currentMission;}
            float w=getWidth(), h=getHeight(), unit=Math.min(w,h);
            drawButton(c,w*0.10f,h*0.82f,unit*0.075f,"◀", steer<0);
            drawButton(c,w*0.25f,h*0.82f,unit*0.075f,"▶", steer>0);
            drawButton(c,w*0.94f,h*0.82f,unit*0.065f,"N₂O", nitro>0);
            drawButton(c,w*0.82f,h*0.82f,unit*0.070f,"R", reverse>0);
            drawButton(c,w*0.82f,h*0.65f,unit*0.075f,"ГАЗ", gas>0);
            drawButton(c,w*0.94f,h*0.65f,unit*0.075f,"ТОРМ", brake>0);

            drawMiniMap(c,w-unit*0.17f,unit*0.155f,unit*0.125f,unit);

            // Compact digital speedometer.
            float boxW=unit*0.30f, boxH=unit*0.105f, left=w-boxW-unit*0.035f, top=unit*0.315f;
            p.setColor(Color.argb(185,8,13,18)); c.drawRoundRect(left,top,left+boxW,top+boxH,18,18,p);
            p.setColor(Color.WHITE); p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
            p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(unit*0.060f);
            c.drawText(String.valueOf(Math.round(Math.abs(gameView.getSpeed())))+"",left+boxW*0.72f,top+boxH*0.70f,p);
            p.setTextAlign(Paint.Align.LEFT); p.setTextSize(unit*0.022f);
            c.drawText("KM/H  "+(gameView.getSpeed() < -0.5f ? "R" : (gameView.getSpeed() > 0.5f ? "D" : "N")),left+boxW*0.76f,top+boxH*0.68f,p);
            p.setColor(Color.argb(220,255,255,255)); p.setTextSize(unit*0.020f);
            c.drawText("ASTRA RP  •  BRABUS",left+unit*0.018f,top+boxH*0.34f,p);

            p.setTextAlign(Paint.Align.LEFT); p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            p.setColor(Color.argb(178,5,11,17)); c.drawRoundRect(unit*0.018f,unit*0.035f,unit*0.64f,unit*0.255f,unit*0.018f,unit*0.018f,p);
            p.setTextSize(unit*0.034f); p.setColor(Color.WHITE);
            c.drawText("₽ "+gameView.getMoney(),unit*0.035f,unit*0.075f,p);
            p.setTextSize(unit*0.023f); p.setColor(Color.argb(235,245,248,250));
            c.drawText("ЗАДАНИЕ "+gameView.getMissionNumber()+": ДОЕЗЖАЙ ДО МЕТКИ",unit*0.035f,unit*0.112f,p);
            c.drawText("До точки: "+gameView.getMissionDistance()+" м",unit*0.035f,unit*0.145f,p);
            c.drawText("БЕНЗИН "+Math.round(gameView.getFuel())+"%   СОСТОЯНИЕ "+Math.round(gameView.getCondition())+"%",unit*0.035f,unit*0.177f,p);
            c.drawText(gameView.getDistrict()+"  •  "+gameView.getEnvironment(),unit*0.035f,unit*0.207f,p);
            c.drawText("РОЗЫСК: "+gameView.getWantedStars()+"   РАБОТА: "+gameView.getJobName(),unit*0.035f,unit*0.237f,p);
            // Pause control sits above the lower driving controls, away from mission text.
            drawButton(c,w*0.39f,h*0.72f,unit*0.048f,"Ⅱ",false);

            if(gameView.isPaused()) {
                p.setColor(Color.argb(185,4,8,14)); c.drawRect(0,0,w,h,p);
                p.setColor(Color.WHITE); p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
                p.setTextAlign(Paint.Align.CENTER); p.setTextSize(unit*0.085f);
                c.drawText("ПАУЗА",w*0.5f,h*0.39f,p);
                p.setTextSize(unit*0.030f); p.setColor(Color.argb(245,225,235,245));
                c.drawRoundRect(w*0.22f,h*0.43f,w*0.78f,h*0.50f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("ПРОДОЛЖИТЬ",w*0.5f,h*0.485f,p);
                p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.22f,h*0.50f,w*0.78f,h*0.57f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("ГАРАЖ: "+gameView.getCarName()+"  ◀ ▶",w*0.5f,h*0.555f,p);
                p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.22f,h*0.57f,w*0.78f,h*0.64f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("РАБОТА: "+gameView.getJobName()+" (СМЕНИТЬ)",w*0.5f,h*0.625f,p);
                p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.22f,h*0.64f,w*0.78f,h*0.71f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("НЕДВИЖИМОСТЬ: "+(gameView.hasProperty()?"КУПЛЕНА":"КУПИТЬ 2500₽"),w*0.5f,h*0.695f,p);
                p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.22f,h*0.71f,w*0.78f,h*0.78f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("ЗАПРАВКА И РЕМОНТ — 100₽",w*0.5f,h*0.765f,p);
                p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.22f,h*0.78f,w*0.78f,h*0.85f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("УЛУЧШИТЬ ДВИГАТЕЛЬ — 500₽",w*0.5f,h*0.835f,p);
                p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.22f,h*0.86f,w*0.78f,h*0.93f,16,16,p);
                p.setColor(Color.rgb(15,35,50)); c.drawText("НАСТРОЙКИ",w*0.5f,h*0.905f,p);
                if(settingsOpen){
                    p.setColor(Color.argb(225,4,8,14)); c.drawRect(0,0,w,h,p);
                    p.setTextAlign(Paint.Align.CENTER); p.setColor(Color.WHITE); p.setTextSize(unit*0.065f); c.drawText("НАСТРОЙКИ",w*0.5f,h*0.34f,p);
                    p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.16f,h*0.43f,w*0.84f,h*0.54f,16,16,p);
                    p.setColor(Color.rgb(15,35,50)); p.setTextSize(unit*0.027f); c.drawText("ГРАФИКА: "+(highGraphics?"УЛУЧШЕННАЯ":"ЭКОНОМИЯ"),w*0.5f,h*0.49f,p);
                    p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.16f,h*0.56f,w*0.84f,h*0.67f,16,16,p);
                    p.setColor(Color.rgb(15,35,50)); c.drawText("ЧАСТОТА: "+(fps120?"120":"60")+" FPS",w*0.5f,h*0.63f,p);
                    p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.16f,h*0.70f,w*0.84f,h*0.79f,16,16,p);
                    p.setColor(Color.rgb(15,35,50)); c.drawText("КУПИТЬ BMW — 100 000 000 ₽",w*0.5f,h*0.76f,p);
                    p.setColor(Color.argb(245,225,235,245)); c.drawRoundRect(w*0.16f,h*0.82f,w*0.84f,h*0.90f,16,16,p);
                    p.setColor(Color.rgb(15,35,50)); c.drawText("НАЗАД",w*0.5f,h*0.875f,p);
                }
            }
        }

        private void drawMiniMap(Canvas c,float cx,float cy,float radius,float unit) {
            p.setStyle(Paint.Style.FILL); p.setColor(Color.argb(225,7,13,18));
            c.drawCircle(cx,cy,radius+unit*0.009f,p);
            c.save(); Path clip=new Path(); clip.addCircle(cx,cy,radius,Path.Direction.CW); c.clipPath(clip);
            p.setColor(Color.rgb(48,66,61)); c.drawRect(cx-radius,cy-radius,cx+radius,cy+radius,p);
            p.setColor(Color.rgb(83,91,83));
            for(int i=-2;i<=2;i++){float bx=cx+i*radius*0.62f; c.drawRect(bx-radius*0.16f,cy-radius,bx+radius*0.16f,cy+radius,p);}
            p.setColor(Color.rgb(49,54,59)); c.drawRect(cx-radius*0.22f,cy-radius,cx+radius*0.22f,cy+radius,p);
            p.setColor(Color.rgb(205,190,135)); p.setStrokeWidth(unit*0.004f); p.setStyle(Paint.Style.STROKE);
            c.drawLine(cx,cy-radius,cx,cy+radius,p); p.setStyle(Paint.Style.FILL);
            float phase=(gameView.getMapZ()%180f)/180f; float roadY=cy+(phase-0.5f)*radius*1.35f;
            p.setColor(Color.rgb(56,62,66)); c.drawRect(cx-radius,roadY-radius*0.10f,cx+radius,roadY+radius*0.10f,p);
            p.setColor(Color.rgb(225,215,175)); c.drawRect(cx-radius,roadY-unit*0.006f,cx+radius,roadY+unit*0.006f,p);
            float markerY=cy-Math.min(radius*0.78f,gameView.getMissionDistance()*radius/150f);
            p.setColor(Color.rgb(45,220,180)); c.drawCircle(cx,markerY,unit*0.010f,p);
            p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD)); p.setTextSize(unit*0.020f); c.drawText("ЦЕЛЬ",cx,Math.max(cy-radius+unit*0.025f,markerY-unit*0.018f),p);
            c.restore();
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(unit*0.004f); p.setColor(Color.argb(235,220,235,240)); c.drawCircle(cx,cy,radius,p); p.setStyle(Paint.Style.FILL);
            float a=(float)Math.toRadians(gameView.getCarYaw()-90f);
            Path arrow=new Path(); arrow.moveTo(cx+(float)Math.cos(a)*radius*0.27f,cy+(float)Math.sin(a)*radius*0.27f);
            arrow.lineTo(cx+(float)Math.cos(a+2.55f)*radius*0.22f,cy+(float)Math.sin(a+2.55f)*radius*0.22f);
            arrow.lineTo(cx+(float)Math.cos(a-2.55f)*radius*0.22f,cy+(float)Math.sin(a-2.55f)*radius*0.22f); arrow.close();
            p.setColor(Color.rgb(255,255,255)); c.drawPath(arrow,p);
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
            if(y<h*0.58f) return 0;
            if(Math.hypot(x-w*0.10f,y-h*0.82f)<r) return 1;
            if(Math.hypot(x-w*0.25f,y-h*0.82f)<r) return 2;
            if(Math.hypot(x-w*0.94f,y-h*0.82f)<r) return 6;
            if(Math.hypot(x-w*0.82f,y-h*0.82f)<r) return 5;
            if(Math.hypot(x-w*0.82f,y-h*0.65f)<r) return 3;
            if(Math.hypot(x-w*0.94f,y-h*0.65f)<r) return 4;
            return 0;
        }
        private void apply() {
            gameView.setDriveControls(steer,gas,brake,reverse,nitro);
            invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int a=e.getActionMasked(), idx=e.getActionIndex(), id=e.getPointerId(idx);
            if(a==MotionEvent.ACTION_DOWN || a==MotionEvent.ACTION_POINTER_DOWN) {
                float tx=e.getX(idx), ty=e.getY(idx), w=getWidth(), h=getHeight();
                if(gameView.isPaused()) {
                    if(settingsOpen){
                        if(ty>h*0.43f && ty<h*0.54f){highGraphics=!highGraphics;gameView.setGraphicsQuality(highGraphics);}
                        else if(ty>h*0.56f && ty<h*0.67f){fps120=!fps120;setRefreshRate(fps120?120f:60f);}
                        else if(ty>h*0.70f && ty<h*0.79f){gameView.buyBMW();settingsOpen=false;}
                        else if(ty>h*0.82f && ty<h*0.90f)settingsOpen=false;
                    } else if(ty>h*0.43f && ty<h*0.50f && Math.abs(tx-w*0.5f)<w*0.30f) gameView.setPaused(false);
                    else if(ty>h*0.50f && ty<h*0.57f && Math.abs(tx-w*0.5f)<w*0.30f) gameView.cycleCar(tx<w*0.5f?-1:1);
                    else if(ty>h*0.57f && ty<h*0.64f && Math.abs(tx-w*0.5f)<w*0.30f) gameView.cycleJob();
                    else if(ty>h*0.64f && ty<h*0.71f && Math.abs(tx-w*0.5f)<w*0.30f) gameView.buyProperty();
                    else if(ty>h*0.71f && ty<h*0.78f && Math.abs(tx-w*0.5f)<w*0.30f) gameView.refuelAndService();
                    else if(ty>h*0.78f && ty<h*0.85f && Math.abs(tx-w*0.5f)<w*0.30f) gameView.upgradeAndRepair();
                    else if(ty>h*0.86f && ty<h*0.93f && Math.abs(tx-w*0.5f)<w*0.30f) settingsOpen=true;
                    invalidate(); return true;
                }
                float unit=Math.min(w,h);
                if(Math.abs(tx-w*0.39f)<unit*0.075f && Math.abs(ty-h*0.72f)<unit*0.075f) { gameView.setPaused(true); invalidate(); return true; }
                int control=controlAt(e.getX(idx),e.getY(idx));
                if(control==0) return false;
                if(control==1||control==2) { steerPointer=id; steerDirection=(control==1?-1f:1f); }
                if(control==3) gasPointer=id;
                if(control==4) brakePointer=id;
                if(control==5) reversePointer=id;
                if(control==6) nitroPointer=id;
                updatePointers(e,-1); apply(); return true;
            }
            if(a==MotionEvent.ACTION_MOVE) { updatePointers(e,-1); apply(); return true; }
            if(a==MotionEvent.ACTION_CANCEL) { steerPointer=gasPointer=brakePointer=reversePointer=nitroPointer=-1; updatePointers(e,-1); apply(); return true; }
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP) {
                if(id==steerPointer) steerPointer=-1;
                if(id==gasPointer) gasPointer=-1;
                if(id==brakePointer) brakePointer=-1;
                if(id==reversePointer) reversePointer=-1;
                if(id==nitroPointer) nitroPointer=-1;
                updatePointers(e,a==MotionEvent.ACTION_POINTER_UP?idx:-1); apply(); return true;
            }
            return true;
        }
        private void updatePointers(MotionEvent e,int skipIndex) {
            steer=gas=brake=reverse=nitro=0f;
            for(int i=0;i<e.getPointerCount();i++) {
                if(i==skipIndex) continue;
                int id=e.getPointerId(i);
                if(id==steerPointer) steer=steerDirection;
                if(id==gasPointer) gas=1f;
                if(id==brakePointer) brake=1f;
                if(id==reversePointer) reverse=1f;
                if(id==nitroPointer) nitro=1f;
            }
        }
    }

    @Override protected void onPause(){super.onPause();if(gameView!=null){gameView.saveGame();gameView.onPause();}}
    @Override protected void onDestroy(){if(uiTone!=null){uiTone.release();uiTone=null;}super.onDestroy();}
    @Override protected void onResume(){super.onResume();if(gameView!=null)gameView.onResume();hideSystemUi();}
}


class AstraGameView extends GLSurfaceView {
    private final AstraRenderer renderer;
    private float cameraX,cameraY;
    private int cameraPointer=-1;
    public AstraGameView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        setEGLConfigChooser(8, 8, 8, 0, 16, 0);
        setPreserveEGLContextOnPause(true);
        renderer=new AstraRenderer(context);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }
    public void setDriveControls(float steering,float gas,float brake,float reverse,float nitro) { renderer.setDriveControls(steering,gas,brake,reverse,nitro); }
    public void setGraphicsQuality(boolean high){renderer.setGraphicsQuality(high);}
    public float getFuel(){return renderer.getFuel();}
    public float getCondition(){return renderer.getCondition();}
    public String getDistrict(){return renderer.getDistrict();}
    public String getEnvironment(){return renderer.getEnvironment();}
    public void upgradeAndRepair(){renderer.upgradeAndRepair();}
    public int getWantedStars(){return renderer.getWantedStars();}
    public String getJobName(){return renderer.getJobName();}
    public void cycleJob(){renderer.cycleJob();}
    public boolean hasProperty(){return renderer.hasProperty();}
    public void buyProperty(){renderer.buyProperty();}
    public void refuelAndService(){renderer.refuelAndService();}
    public float getSpeed() { return renderer.getSpeed(); }
    public float getMapZ(){return renderer.getMapZ();}
    public float getCarYaw(){return renderer.getCarYaw();}
    public int getMoney() { return renderer.getMoney(); }
    public int getMissionNumber() { return renderer.getMissionNumber(); }
    public int getMissionDistance() { return renderer.getMissionDistance(); }
    public String getCarName() { return renderer.getCarName(); }
    public void cycleCar(int direction) { renderer.cycleCar(direction); }
    public void buyBMW(){renderer.buyBMW();}
    public boolean isPaused() { return renderer.isPaused(); }
    public void setPaused(boolean value) { renderer.setPaused(value); }
    public void resetRoute() { renderer.resetRoute(); }
    public void saveGame() { renderer.saveGame(); }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int action=e.getActionMasked(), index=e.getActionIndex();
        if(action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN) {
            float x=e.getX(index), y=e.getY(index);
            if(y>getHeight()*0.72f || x<getWidth()*0.28f || x>getWidth()*0.90f) return false;
            cameraPointer=e.getPointerId(index);
            cameraX=x; cameraY=y;
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE && cameraPointer!=-1) {
            int p=e.findPointerIndex(cameraPointer);
            if(p>=0) {
                float x=e.getX(p), y=e.getY(p);
                renderer.dragCamera(x-cameraX,y-cameraY);
                cameraX=x; cameraY=y;
            }
            return true;
        }
        if(action==MotionEvent.ACTION_POINTER_UP || action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) {
            if(e.getPointerId(index)==cameraPointer || action==MotionEvent.ACTION_CANCEL) cameraPointer=-1;
            return true;
        }
        return true;
    }
}


/** Low-poly open-world renderer for ASTRA RP. */
class AstraRenderer implements GLSurfaceView.Renderer {
    private static final String VERTEX="attribute vec4 aPosition; attribute vec3 aNormal; uniform mat4 uMVP; uniform mat3 uNormal; uniform float uAmbient; varying float vFog; varying float vLight; varying vec3 vNormal; void main(){ gl_Position=uMVP*aPosition; vec3 n=normalize(uNormal*aNormal); vNormal=n; vec3 lightDir=normalize(vec3(-0.35,0.82,0.44)); float diffuse=max(dot(n,lightDir),0.0); vLight=uAmbient*(0.42+0.58*diffuse); vFog=clamp((gl_Position.z/gl_Position.w-0.12)*0.36,0.0,0.72); }";
    private static final String FRAGMENT="precision mediump float; uniform vec4 uColor; varying float vFog; varying float vLight; varying vec3 vNormal; void main(){ vec3 sky=vec3(0.52,0.72,0.88); vec3 lit=uColor.rgb*vLight; float edge=pow(1.0-max(dot(normalize(vNormal),vec3(0.0,0.0,1.0)),0.0),2.0); lit+=uColor.rgb*edge*0.035; lit=pow(max(lit,vec3(0.0)),vec3(0.92)); lit=mix(lit,lit*vec3(1.06,1.03,0.99),0.25); gl_FragColor=vec4(mix(lit,sky,vFog),uColor.a); }";
    private final float[] projection=new float[16],view=new float[16],model=new float[16],temp=new float[16],mvp=new float[16];
    private FloatBuffer cubeBuffer,normalBuffer;
    private final float[] normalMatrix=new float[9];
    private int program,posHandle,normalHandle,mvpHandle,colorHandle,normalMatrixHandle,ambientHandle;
    private volatile float cameraYaw=18f,cameraPitch=-12f,steering=0f,throttle=0f,brake=0f,reverse=0f,nitro=0f,speed=0f,carYaw=0f;
    private volatile float fuel=100f,condition=100f;
    private volatile int tuneLevel=0;
    private float worldClock=0f;
    private float steeringApplied=0f;
    private volatile int selectedCar=0;
    private volatile int jobType=0,wantedStars=0;
    private volatile boolean propertyOwned=false,bmwOwned=false;
    private float wantedTimer=0f;
    private volatile boolean paused=false;
    private volatile boolean highGraphics=true;
    public void setGraphicsQuality(boolean high){highGraphics=high;}
    private volatile int money=0,completedMissions=0;
    private volatile float checkpointZ=75f;
    private float carX=0f,carZ=0f;
    private long lastFrame,lastSave;
    private float wheelAngle=0f,frontWheelAngle=0f;
    private final SharedPreferences save;
    private final float[] cube={
      -1,-1,1, 1,-1,1, 1,1,1, -1,-1,1, 1,1,1, -1,1,1,
      -1,-1,-1, -1,1,-1, 1,1,-1, -1,-1,-1, 1,1,-1, 1,-1,-1,
      -1,1,-1, -1,1,1, 1,1,1, -1,1,-1, 1,1,1, 1,1,-1,
      -1,-1,-1, 1,-1,-1, 1,-1,1, -1,-1,-1, 1,-1,1, -1,-1,1,
      1,-1,-1, 1,1,-1, 1,1,1, 1,-1,-1, 1,1,1, 1,-1,1,
      -1,-1,-1, -1,-1,1, -1,1,1, -1,-1,-1, -1,1,1, -1,1,-1
    };
    public AstraRenderer(Context context) {
        save=context.getSharedPreferences("astra_progress",Context.MODE_PRIVATE);
        money=save.getInt("money",0); completedMissions=save.getInt("missions",0);
        fuel=save.getFloat("fuel",100f); condition=save.getFloat("condition",100f); tuneLevel=save.getInt("tuneLevel",0);
        carX=save.getFloat("carX",0f); carZ=save.getFloat("carZ",0f); carYaw=save.getFloat("carYaw",0f);
        checkpointZ=save.getFloat("checkpointZ",carZ+75f);
        selectedCar=save.getInt("selectedCar",0);
        jobType=save.getInt("jobType",0); wantedStars=save.getInt("wantedStars",0);
        propertyOwned=save.getBoolean("propertyOwned",false); bmwOwned=save.getBoolean("bmwOwned",false);
    }
    public int getMoney(){return money;}
    public float getFuel(){return fuel;}
    public float getCondition(){return condition;}
    public String getDistrict(){int d=Math.floorMod((int)Math.floor(carZ/360f),4);return new String[]{"ЦЕНТР","ПРИГОРОД","ПРОМЗОНА","НАБЕРЕЖНАЯ"}[d];}
    public String getEnvironment(){int phase=((int)(worldClock/75f))%4;return new String[]{"ДЕНЬ • ЯСНО","ВЕЧЕР • ОБЛАЧНО","НОЧЬ • ЯСНО","УТРО • ДОЖДЬ"}[phase];}
    public void upgradeAndRepair(){if(!paused || tuneLevel>=3 || money<500)return;money-=500;tuneLevel++;saveGame();}
    public int getWantedStars(){return wantedStars;}
    public String getJobName(){return new String[]{"СВОБОДЕН","ТАКСИСТ","ДАЛЬНОБОЙЩИК"}[jobType%3];}
    public void cycleJob(){if(!paused)return;jobType=(jobType+1)%3;save.edit().putInt("jobType",jobType).apply();}
    public boolean hasProperty(){return propertyOwned;}
    public void buyProperty(){if(paused && !propertyOwned && money>=2500){money-=2500;propertyOwned=true;saveGame();save.edit().putBoolean("propertyOwned",true).apply();}}
    public void refuelAndService(){if(!paused || money<100)return;money-=100;fuel=100f;condition=100f;saveGame();}
    public int getMissionNumber(){return completedMissions+1;}
    public int getMissionDistance(){return Math.max(0,Math.round(checkpointZ-carZ));}
    public String getCarName(){return new String[]{"ASTRA SUV","ASTRA SPORT","ASTRA CITY","ASTRA OFFROAD","ASTRA POLICE","ASTRA GT","BMW M5 EXTREME"}[Math.floorMod(selectedCar,7)];}
    public void buyBMW(){if(!paused || bmwOwned || money<100000000)return;money-=100000000;bmwOwned=true;selectedCar=6;saveGame();}
    public void cycleCar(int direction){if(!paused)return;int count=bmwOwned?7:6;selectedCar=(selectedCar+direction+count)%count;save.edit().putInt("selectedCar",selectedCar).apply();}
    public boolean isPaused(){return paused;}
    public void setPaused(boolean value){paused=value; if(value){steering=throttle=brake=reverse=0f;steeringApplied=0f;saveGame();}}
    public void resetRoute(){carX=0f;carZ=0f;carYaw=0f;speed=0f;wheelAngle=0f;frontWheelAngle=0f;checkpointZ=75f;steering=throttle=brake=reverse=0f;steeringApplied=0f;saveGame();}
    public void saveGame(){save.edit().putFloat("fuel",fuel).putFloat("condition",condition).putInt("tuneLevel",tuneLevel).putInt("money",money).putInt("missions",completedMissions).putFloat("carX",carX).putFloat("carZ",carZ).putFloat("carYaw",carYaw).putFloat("checkpointZ",checkpointZ).putInt("selectedCar",selectedCar).putInt("jobType",jobType).putInt("wantedStars",wantedStars).putBoolean("propertyOwned",propertyOwned).putBoolean("bmwOwned",bmwOwned).apply();}
    public void dragCamera(float dx,float dy){cameraYaw-=dx*0.32f;cameraPitch=Math.max(-28f,Math.min(14f,cameraPitch-dy*0.22f));}
    public void setDriveInput(float x,float y){setDriveControls(x,Math.max(0,y),Math.max(0,-y),0f,0f);}
    public void setDriveControls(float steer,float gas,float brakeInput,float reverseInput,float nitroInput){steering=steer;throttle=gas;brake=brakeInput;reverse=reverseInput;nitro=nitroInput;}
    public float getSpeed(){return speed;}
    public float getMapZ(){return carZ;}
    public float getCarYaw(){return carYaw;}

    @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){
        GLES20.glClearColor(0.40f,0.70f,0.91f,1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        ByteBuffer b=ByteBuffer.allocateDirect(cube.length*4).order(ByteOrder.nativeOrder());
        cubeBuffer=b.asFloatBuffer();cubeBuffer.put(cube).position(0);
        float[] normals=createCubeNormals();
        ByteBuffer nb=ByteBuffer.allocateDirect(normals.length*4).order(ByteOrder.nativeOrder());
        normalBuffer=nb.asFloatBuffer();normalBuffer.put(normals).position(0);
        int vs=compile(GLES20.GL_VERTEX_SHADER,VERTEX),fs=compile(GLES20.GL_FRAGMENT_SHADER,FRAGMENT);
        program=GLES20.glCreateProgram();GLES20.glAttachShader(program,vs);GLES20.glAttachShader(program,fs);GLES20.glLinkProgram(program);
        posHandle=GLES20.glGetAttribLocation(program,"aPosition");
        normalHandle=GLES20.glGetAttribLocation(program,"aNormal");
        mvpHandle=GLES20.glGetUniformLocation(program,"uMVP");
        normalMatrixHandle=GLES20.glGetUniformLocation(program,"uNormal");
        ambientHandle=GLES20.glGetUniformLocation(program,"uAmbient");
        colorHandle=GLES20.glGetUniformLocation(program,"uColor");
        lastFrame=System.currentTimeMillis();
    }
    private float[] createCubeNormals(){
        float[] normals=new float[cube.length];
        for(int i=0;i<cube.length;i+=9){
            float ax=cube[i+3]-cube[i], ay=cube[i+4]-cube[i+1], az=cube[i+5]-cube[i+2];
            float bx=cube[i+6]-cube[i], by=cube[i+7]-cube[i+1], bz=cube[i+8]-cube[i+2];
            float nx=ay*bz-az*by, ny=az*bx-ax*bz, nz=ax*by-ay*bx;
            float len=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
            if(len>0.0001f){nx/=len;ny/=len;nz/=len;}
            for(int v=0;v<3;v++){int q=i+v*3;normals[q]=nx;normals[q+1]=ny;normals[q+2]=nz;}
        }
        return normals;
    }
    private int compile(int type,String src){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s;}
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){
        GLES20.glViewport(0,0,w,h);float ratio=(float)w/Math.max(1,h);Matrix.frustumM(projection,0,-ratio,ratio,-1,1,1.8f,240f);
    }

    @Override public void onDrawFrame(GL10 gl){
        long now=System.currentTimeMillis();float dt=Math.min(0.05f,(now-lastFrame)/1000f);lastFrame=now;
        if(!paused) {
            worldClock+=dt;
            float oldSpeed=speed;
            float effectiveThrottle=(fuel>0.1f && condition>0.1f)?throttle:0f;
            if(nitro>0.1f && effectiveThrottle>0.1f && fuel>0.2f) fuel=Math.max(0f,fuel-2.8f*dt);
            fuel=Math.max(0f,fuel-(Math.abs(speed)/5555f)*0.035f*dt);
            float maxSpeed=selectedCar==6?5555f:5000f;
            if(condition<45f)maxSpeed*=0.72f;
            if(brake>0.05f) {
                float brakingForce=1050f*brake;
                if(speed>0f) speed=Math.max(0f,speed-brakingForce*dt);
                else speed=Math.min(0f,speed+brakingForce*dt);
            } else if(reverse>0.05f) {
                if(speed>0f) speed=Math.max(0f,speed-22f*dt);
                else speed=Math.max(-30f,speed-6.5f*reverse*dt);
            } else if(effectiveThrottle>0.05f) {
                if(speed<0f) speed=Math.min(0f,speed+20f*dt);
                else speed=Math.min(maxSpeed,speed+(420f+tuneLevel*55f+(nitro>0.1f?700f:0f))*effectiveThrottle*dt);
            } else if(speed>0f) speed=Math.max(0f,speed-2.2f*dt);
            else speed=Math.min(0f,speed+2.2f*dt);
            float speedMs=((oldSpeed+speed)*0.5f)/3.6f;
            steeringApplied+=(steering-steeringApplied)*Math.min(1f,dt*9f);
            float steerAngle=(float)Math.toRadians(25f)*steeringApplied*(1f-0.82f*Math.min(Math.abs(speed)/5555f,1f));
            // Corrected screen-to-world direction: RIGHT input must turn the SUV to screen-right.
            float yawRate=(float)(-speedMs/2.85f*Math.tan(steerAngle));
            carYaw+=(float)Math.toDegrees(yawRate*dt);
            float yawRad=(float)Math.toRadians(carYaw);
            float travel=speedMs*dt;
            carX+=(float)Math.sin(yawRad)*travel;
            carZ+=(float)Math.cos(yawRad)*travel;
            wheelAngle+=(float)Math.toDegrees(travel/0.72f);
            frontWheelAngle=-steerAngle;
            if(Math.abs(carX)>5.25f) {
                carX=Math.max(-5.25f,Math.min(5.25f,carX));
                speed*=Math.max(0f,1f-3.5f*dt);
            }
            if(wantedStars>0){wantedTimer=Math.max(0f,wantedTimer-dt);if(wantedTimer<=0f){wantedStars--;wantedTimer=18f;}}
            if(speed>0f && carZ>=checkpointZ && Math.abs(carX)<2.05f) {
                int reward=150000;
                money+=reward+(propertyOwned?50:0); fuel=Math.min(100f,fuel+18f); completedMissions++; checkpointZ+=100f; saveGame();
            }
            if(now-lastSave>5000){saveGame();lastSave=now;}
        } else { speed=0f; frontWheelAngle=0f; steering=throttle=brake=reverse=0f;steeringApplied=0f; }
        float cycle=((worldClock/75f)%4f);
        float night=(cycle>1.5f && cycle<2.8f)?0.55f:0f;
        float rain=(cycle>2.8f)?0.18f:0f;
        GLES20.glClearColor(0.40f-night*0.55f-rain*0.10f,0.70f-night*0.58f-rain*0.12f,0.91f-night*0.48f,1f);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(posHandle);
        GLES20.glVertexAttribPointer(posHandle,3,GLES20.GL_FLOAT,false,0,cubeBuffer);
        GLES20.glEnableVertexAttribArray(normalHandle);
        GLES20.glVertexAttribPointer(normalHandle,3,GLES20.GL_FLOAT,false,0,normalBuffer);
        GLES20.glUniform1f(ambientHandle,highGraphics?(night>0f?0.96f:1.28f):(night>0f?0.82f:1.08f));
        float heading=(float)Math.toRadians(carYaw);
        float orbit=(float)Math.toRadians(cameraYaw);
        float followYaw=heading+orbit;
        float distance=8.0f;
        float cx=carX-(float)Math.sin(followYaw)*distance;
        float cz=carZ-(float)Math.cos(followYaw)*distance;
        float cy=2.95f-(float)Math.sin(Math.toRadians(cameraPitch))*1.8f;
        float lookX=carX+(float)Math.sin(heading)*5.5f;
        float lookZ=carZ+(float)Math.cos(heading)*4.2f;
        Matrix.setLookAtM(view,0,cx,cy,cz,lookX,0.45f,lookZ,0,1,0);

        // Ground, road, pavements and lane markings.
        drawBox(0,-1.30f,carZ,90,0.12f,240,0.19f,0.43f,0.19f);
        drawBox(0,-1.14f,carZ,8.0f,0.07f,240,0.19f,0.20f,0.21f);
        if(highGraphics){
            drawBox(-4.05f,-1.055f,carZ,0.035f,0.012f,240,0.92f,0.78f,0.28f);
            drawBox(4.05f,-1.055f,carZ,0.035f,0.012f,240,0.92f,0.78f,0.28f);
            for(int d=-4;d<=4;d++) drawBox(d*1.65f,-1.052f,carZ+((d%2==0)?28f:-28f),0.025f,0.01f,240,0.29f,0.30f,0.31f);
        }
        drawBox(-8.55f,-1.08f,carZ,0.48f,0.10f,240,0.58f,0.55f,0.48f);
        drawBox(8.55f,-1.08f,carZ,0.48f,0.10f,240,0.58f,0.55f,0.48f);
        int firstMark=(int)Math.floor((carZ-120f)/9f);
        for(int k=firstMark;k<firstMark+28;k++) drawBox(0,-1.055f,k*9f,0.09f,0.012f,3.0f,0.91f,0.83f,0.61f);

        // A denser low-poly neighbourhood.
        int cityBlock=(int)Math.floor(carZ/18f);
        int district=Math.floorMod((int)Math.floor(carZ/360f),4);
        float districtR=district==0?0.68f:(district==1?0.48f:(district==2?0.38f:0.28f));
        float districtG=district==0?0.48f:(district==1?0.56f:(district==2?0.42f:0.48f));
        float districtB=district==0?0.34f:(district==1?0.62f:(district==2?0.48f:0.62f));
        for(int i=-7;i<=7;i++){
            float z=(cityBlock+i)*18f;
            city(-14.5f,z,4.2f,4.0f,5.0f+(Math.abs(i)%3)*1.5f,districtR-(Math.abs(i)%2)*0.08f,districtG,districtB);
            city(14.5f,z+7,4.2f,4.0f,4.5f+(Math.abs(i)%2)*1.8f,districtR+0.04f,districtG+0.10f-(Math.abs(i)%3)*0.06f,districtB+0.08f);
        }
        // Street lamps.
        int lampStart=(int)Math.floor((carZ-64f)/32f)*32;
        for(int z=lampStart;z<=carZ+96;z+=32){
            float pz=z;
            drawBox(-9.2f,0.5f,pz,0.09f,1.55f,0.09f,0.18f,0.19f,0.20f);
            drawBox(-8.85f,2.0f,pz,0.48f,0.07f,0.08f,0.18f,0.19f,0.20f);
            drawBox(-8.5f,1.88f,pz,0.22f,0.10f,0.22f,1.0f,0.83f,0.48f);
            drawBox(9.2f,0.5f,pz+5,0.09f,1.55f,0.09f,0.18f,0.19f,0.20f);
            drawBox(8.85f,2.0f,pz+5,0.48f,0.07f,0.08f,0.18f,0.19f,0.20f);
            drawBox(8.5f,1.88f,pz+5,0.22f,0.10f,0.22f,1.0f,0.83f,0.48f);
        }
        // Palm trees with several fronds.
        int palmStart=(int)Math.floor((carZ-64f)/32f)*32;
        for(int z=palmStart;z<=carZ+96;z+=32){
            palm(-10.2f,z);palm(10.2f,z+8);
        }
        // Mission checkpoint gate, always placed ahead on the road.
        drawBox(-2.35f,1.45f,checkpointZ,0.13f,1.55f,0.13f,0.08f,0.88f,0.78f);
        drawBox(2.35f,1.45f,checkpointZ,0.13f,1.55f,0.13f,0.08f,0.88f,0.78f);
        drawBox(0f,3.0f,checkpointZ,2.48f,0.13f,0.13f,0.08f,0.88f,0.78f);
        drawBox(0f,-0.98f,checkpointZ,2.35f,0.035f,0.10f,0.12f,0.95f,0.82f);

        // No moving civilian traffic; parked cars remain as static street decoration.
        // Parked vehicles and pedestrians make the streets feel inhabited.
        int parkingBlock=(int)Math.floor(carZ/60f);
        for(int i=-3;i<=3;i++) {
            float pz=(parkingBlock+i)*60f+22f;
            if(Math.abs(pz-carZ)<112f){parkedCar(-11.5f,pz,0.85f,0.18f,0.20f,0.22f);parkedCar(11.5f,pz+18f,0.85f,0.22f,0.24f,0.28f);}
        }
        int peopleBlock=(int)Math.floor(carZ/42f);
        for(int i=-4;i<=4;i++) {
            float pz=(peopleBlock+i)*42f+12f;
            if(Math.abs(pz-carZ)<92f){pedestrian(-10.6f,pz,worldClock+i*1.7f,0.82f,0.62f,0.46f);pedestrian(10.6f,pz+15f,worldClock*0.8f+i,0.32f,0.52f,0.78f);}
        }
        // Small intersections and crosswalks every few city blocks.
        int junction=(int)Math.floor(carZ/180f);
        for(int j=junction-1;j<=junction+1;j++){
            float jz=j*180f;
            drawBox(0,-1.035f,jz,8.0f,0.025f,5.5f,0.24f,0.25f,0.26f);
            for(int stripe=-5;stripe<=5;stripe++)drawBox(stripe*1.15f,-1.005f,jz+3.1f,0.38f,0.018f,1.0f,0.88f,0.88f,0.82f);
            drawBox(-7.3f,0.22f,jz+7.0f,0.20f,0.55f,0.20f,0.18f,0.20f,0.21f);
            drawBox(-7.3f,0.82f,jz+7.0f,0.18f,0.18f,0.18f,0.92f,0.16f,0.12f);
        }

        // Soft stylized contact shadow under the player's vehicle (low-cost fake shadow).
        drawBox(carX,-0.985f,carZ,2.25f,0.018f,3.55f,0.075f,0.085f,0.09f);
        // Player SUV: world-space chassis with animated steering and wheels.
        float bodyR=new float[]{0.035f,0.10f,0.48f,0.22f,0.035f,0.62f,0.72f}[selectedCar%7];
        float bodyG=new float[]{0.045f,0.12f,0.50f,0.24f,0.08f,0.18f,0.74f}[selectedCar%7];
        float bodyB=new float[]{0.055f,0.16f,0.54f,0.12f,0.72f,0.12f,0.78f}[selectedCar%7];
        float roofY=selectedCar==1?0.48f:(selectedCar==2?0.53f:0.58f);
        float roofZ=selectedCar==1?1.30f:(selectedCar==2?1.48f:(selectedCar==6?1.38f:1.58f));
        carBox(0,-0.36f,0,selectedCar==2?1.85f:2.0f,0.66f,3.0f,bodyR,bodyG,bodyB);
        carBox(0,roofY,-0.30f,selectedCar==1?1.58f:1.66f,selectedCar==1?0.62f:0.82f,roofZ,bodyR+0.025f,bodyG+0.025f,bodyB+0.025f);
        carBox(0,0.64f,1.12f,1.48f,0.52f,0.06f,0.10f,0.20f,0.25f);
        carBox(0,0.64f,-1.72f,1.48f,0.52f,0.06f,0.10f,0.20f,0.25f);
        carBox(-1.69f,0.62f,-0.30f,0.035f,0.52f,1.15f,0.10f,0.20f,0.25f);
        carBox(1.69f,0.62f,-0.30f,0.035f,0.52f,1.15f,0.10f,0.20f,0.25f);
        carBox(0,0.12f,3.02f,1.86f,0.32f,0.08f,0.13f,0.14f,0.15f);
        carBox(0,0.05f,3.12f,0.72f,0.25f,0.035f,0.72f,0.75f,0.70f);
        carBox(-1.35f,0.08f,3.10f,0.32f,0.22f,0.06f,0.98f,0.91f,0.68f);
        carBox(1.35f,0.08f,3.10f,0.32f,0.22f,0.06f,0.98f,0.91f,0.68f);
        // Front, brake and reverse lamps.
        carBox(-1.35f,0.02f,3.17f,0.30f,0.16f,0.07f,0.92f,0.94f,0.82f);
        carBox(1.35f,0.02f,3.17f,0.30f,0.16f,0.07f,0.92f,0.94f,0.82f);
        float rearLamp=brake>0.05f?1f:0.65f;
        carBox(-1.35f,0.02f,-3.17f,0.30f,0.16f,0.07f,rearLamp,0.025f,0.025f);
        carBox(1.35f,0.02f,-3.17f,0.30f,0.16f,0.07f,rearLamp,0.025f,0.025f);
        float reverseLamp=reverse>0.05f?0.95f:0.20f;
        carBox(-0.55f,-0.01f,-3.18f,0.25f,0.12f,0.06f,reverseLamp,reverseLamp,reverseLamp*0.92f);
        carBox(0.55f,-0.01f,-3.18f,0.25f,0.12f,0.06f,reverseLamp,reverseLamp,reverseLamp*0.92f);
        carBox(0,-0.10f,-3.06f,1.84f,0.30f,0.09f,0.72f,0.05f,0.04f);
        carBox(0,1.43f,-0.28f,1.30f,0.08f,1.35f,0.025f,0.03f,0.035f);
        if(highGraphics){
            carBox(0,1.48f,-0.28f,1.18f,0.025f,1.18f,0.16f,0.18f,0.20f);
            carBox(0,0.16f,0.0f,1.96f,0.035f,2.15f,0.08f,0.09f,0.10f);
            carBox(-1.72f,0.16f,-0.25f,0.035f,0.07f,1.45f,0.70f,0.72f,0.75f);
            carBox(1.72f,0.16f,-0.25f,0.035f,0.07f,1.45f,0.70f,0.72f,0.75f);
        }
        for(int side=-1;side<=1;side+=2)for(int axle=-1;axle<=1;axle+=2){
            wheel(side*1.94f,-0.52f,axle*1.88f,axle==1);
        }
        carBox(0,-0.72f,3.12f,1.92f,0.12f,0.16f,0.10f,0.11f,0.12f);
        GLES20.glDisableVertexAttribArray(normalHandle);
        GLES20.glDisableVertexAttribArray(posHandle);
    }

    private void city(float x,float z,float sx,float sz,float height,float r,float g,float b){
        drawBox(x,height,z,sx,height,sz,r,g,b);
        drawBox(x,height*2.02f,z,sx*1.04f,0.10f,sz*1.04f,r*0.78f,g*0.78f,b*0.78f);
        if(highGraphics) drawBox(x,height*2.13f,z,sx*0.96f,0.035f,sz*0.96f,Math.min(1f,r+0.12f),Math.min(1f,g+0.12f),Math.min(1f,b+0.12f));
        for(int row=0;row<2;row++)
            for(int col=-1;col<=1;col+=2)
                drawBox(x+col*sx*0.52f,0.65f+row*1.35f,z+sz+0.035f,sx*0.19f,0.28f,0.04f,0.12f,0.23f,0.29f);
        if(highGraphics){
            for(int row=0;row<3;row++) for(int col=-1;col<=1;col+=2)
                drawBox(x+col*sx*0.52f,2.9f+row*1.25f,z+sz+0.04f,sx*0.17f,0.24f,0.035f,0.20f,0.39f,0.48f);
            drawBox(x,0.06f,z+sz+0.07f,sx*0.82f,0.045f,0.06f,0.08f,0.09f,0.10f);
        }
        drawBox(x,0.22f,z+sz+0.04f,sx*0.28f,0.22f,0.05f,0.24f,0.16f,0.11f);
        // Ground-floor shopfront, awning and illuminated sign panel.
        drawBox(x,0.18f,z+sz+0.10f,sx*0.72f,0.10f,0.08f,0.10f,0.13f,0.16f);
        drawBox(x,0.92f,z+sz+0.10f,sx*0.70f,0.13f,0.08f,0.12f,0.48f,0.62f);
        drawBox(x,1.30f,z+sz+0.10f,sx*0.54f,0.12f,0.08f,0.92f,0.68f,0.22f);
        drawBox(x-sx*0.28f,0.72f,z+sz+0.13f,sx*0.18f,0.38f,0.06f,0.16f,0.27f,0.31f);
        drawBox(x+sx*0.28f,0.72f,z+sz+0.13f,sx*0.18f,0.38f,0.06f,0.16f,0.27f,0.31f);
    }
    private void pedestrian(float x,float z,float phase,float r,float g,float b){
        float step=(float)Math.sin(phase*2.1f)*0.16f;
        drawBox(x,0.05f+step,z,0.16f,0.34f,0.14f,0.10f,0.12f,0.16f);
        drawBox(x,0.67f,z,0.23f,0.31f,0.17f,r,g,b);
        drawBox(x,1.10f,z,0.18f,0.18f,0.17f,0.72f,0.54f,0.40f);
        drawBox(x-0.20f,0.63f,z,0.08f,0.28f,0.08f,r*0.85f,g*0.85f,b*0.85f);
        drawBox(x+0.20f,0.63f,z,0.08f,0.28f,0.08f,r*0.85f,g*0.85f,b*0.85f);
    }
    private void palm(float x,float z){
        drawBox(x,0.55f,z,0.16f,1.8f,0.16f,0.39f,0.25f,0.12f);
        drawBox(x,2.25f,z,1.15f,0.12f,0.22f,0.13f,0.40f,0.12f);
        drawBox(x,2.35f,z,0.22f,0.10f,1.15f,0.15f,0.46f,0.13f);
        drawBox(x-0.65f,2.15f,z-0.48f,0.72f,0.10f,0.18f,0.17f,0.48f,0.13f);
        drawBox(x+0.65f,2.15f,z+0.48f,0.72f,0.10f,0.18f,0.17f,0.48f,0.13f);
    }
    private void parkedCar(float x,float z,float sx,float r,float g,float b){
        drawBox(x,-0.48f,z,sx,0.42f,1.55f,r,g,b);
        drawBox(x,0.10f,z-0.15f,sx*0.72f,0.38f,0.78f,0.08f,0.15f,0.20f);
        for(int side=-1;side<=1;side+=2)for(int axle=-1;axle<=1;axle+=2)
            drawBox(x+side*sx*0.92f,-0.58f,z+axle,0.15f,0.28f,0.30f,0.025f,0.025f,0.03f);
    }
    private void carBox(float x,float y,float z,float sx,float sy,float sz,float r,float g,float b){
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,carX,0,carZ);
        Matrix.rotateM(model,0,carYaw,0,1,0);
        Matrix.translateM(model,0,x,y,z);
        Matrix.scaleM(model,0,sx,sy,sz);
        drawModel();
        GLES20.glUniform4f(colorHandle,r,g,b,1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
    }
    private void wheel(float x,float y,float z,boolean front){
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,carX,0,carZ);
        Matrix.rotateM(model,0,carYaw,0,1,0);
        Matrix.translateM(model,0,x,y,z);
        if(front) Matrix.rotateM(model,0,(float)Math.toDegrees(frontWheelAngle),0,1,0);
        Matrix.rotateM(model,0,wheelAngle,1,0,0);
        Matrix.scaleM(model,0,0.30f,0.62f,0.70f);
        drawModel(); GLES20.glUniform4f(colorHandle,0.018f,0.02f,0.025f,1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,carX,0,carZ);
        Matrix.rotateM(model,0,carYaw,0,1,0);
        Matrix.translateM(model,0,x*1.09f,y,z);
        if(front) Matrix.rotateM(model,0,(float)Math.toDegrees(frontWheelAngle),0,1,0);
        Matrix.rotateM(model,0,wheelAngle,1,0,0);
        Matrix.scaleM(model,0,0.035f,0.28f,0.32f);
        drawModel(); GLES20.glUniform4f(colorHandle,0.48f,0.50f,0.52f,1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
        // Five-spoke alloy rim and center cap.
        for(int i=0;i<5;i++){float a=(float)(i*Math.PI*2.0/5.0);Matrix.setIdentityM(model,0);Matrix.translateM(model,0,carX,0,carZ);Matrix.rotateM(model,0,carYaw,0,1,0);Matrix.translateM(model,0,x*1.095f,y+(float)Math.sin(a)*0.39f,z+(float)Math.cos(a)*0.39f);if(front)Matrix.rotateM(model,0,(float)Math.toDegrees(frontWheelAngle),0,1,0);Matrix.rotateM(model,0,wheelAngle,1,0,0);Matrix.rotateM(model,0,(float)Math.toDegrees(a),1,0,0);Matrix.scaleM(model,0,0.045f,0.075f,0.34f);drawModel();GLES20.glUniform4f(colorHandle,0.72f,0.75f,0.78f,1f);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);}
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,carX,0,carZ);Matrix.rotateM(model,0,carYaw,0,1,0);Matrix.translateM(model,0,x*1.10f,y,z);if(front)Matrix.rotateM(model,0,(float)Math.toDegrees(frontWheelAngle),0,1,0);Matrix.rotateM(model,0,wheelAngle,1,0,0);Matrix.scaleM(model,0,0.05f,0.13f,0.13f);drawModel();GLES20.glUniform4f(colorHandle,0.88f,0.88f,0.90f,1f);GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
    }
    private void drawModel(){
        Matrix.multiplyMM(temp,0,view,0,model,0);Matrix.multiplyMM(mvp,0,projection,0,temp,0);
        GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0);
        normalMatrix[0]=model[0];normalMatrix[1]=model[1];normalMatrix[2]=model[2];
        normalMatrix[3]=model[4];normalMatrix[4]=model[5];normalMatrix[5]=model[6];
        normalMatrix[6]=model[8];normalMatrix[7]=model[9];normalMatrix[8]=model[10];
        GLES20.glUniformMatrix3fv(normalMatrixHandle,1,false,normalMatrix,0);
    }
    private void drawBox(float x,float y,float z,float sx,float sy,float sz,float r,float g,float b){
        Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);
        drawModel();GLES20.glUniform4f(colorHandle,r,g,b,1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
    }
}
