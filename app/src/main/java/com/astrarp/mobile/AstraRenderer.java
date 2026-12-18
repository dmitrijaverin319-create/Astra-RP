package com.astrarp.mobile;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class AstraRenderer implements GLSurfaceView.Renderer {
    private static final String VERTEX = "attribute vec4 aPosition; uniform mat4 uMVP; void main(){ gl_Position=uMVP*aPosition; }";
    private static final String FRAGMENT = "precision mediump float; uniform vec4 uColor; void main(){ gl_FragColor=uColor; }";
    private final float[] projection=new float[16], view=new float[16], model=new float[16], temp=new float[16], mvp=new float[16];
    private FloatBuffer cubeBuffer;
    private int program, posHandle, mvpHandle, colorHandle;
    private volatile float cameraYaw=18f, cameraPitch=-12f, steering=0f, throttle=0f, speed=0f, carYaw=0f;
    private long lastFrame;

    private final float[] cube={
      -1,-1,1, 1,-1,1, 1,1,1, -1,-1,1, 1,1,1, -1,1,1,
      -1,-1,-1, -1,1,-1, 1,1,-1, -1,-1,-1, 1,1,-1, 1,-1,-1,
      -1,1,-1, -1,1,1, 1,1,1, -1,1,-1, 1,1,1, 1,1,-1,
      -1,-1,-1, 1,-1,-1, 1,-1,1, -1,-1,-1, 1,-1,1, -1,-1,1,
      1,-1,-1, 1,1,-1, 1,1,1, 1,-1,-1, 1,1,1, 1,-1,1,
      -1,-1,-1, -1,-1,1, -1,1,1, -1,-1,-1, -1,1,1, -1,1,-1
    };

    public AstraRenderer(Context context) {}
    public void dragCamera(float dx,float dy) {
        cameraYaw += dx*0.35f;
        cameraPitch = Math.max(-35f,Math.min(20f,cameraPitch+dy*0.25f));
    }
    public void setDriveInput(float x,float y) { steering=x; throttle=y; }

    @Override public void onSurfaceCreated(GL10 gl,EGLConfig config) {
        GLES20.glClearColor(0.035f,0.055f,0.085f,1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        ByteBuffer b=ByteBuffer.allocateDirect(cube.length*4).order(ByteOrder.nativeOrder());
        cubeBuffer=b.asFloatBuffer(); cubeBuffer.put(cube).position(0);
        int vs=compile(GLES20.GL_VERTEX_SHADER,VERTEX), fs=compile(GLES20.GL_FRAGMENT_SHADER,FRAGMENT);
        program=GLES20.glCreateProgram(); GLES20.glAttachShader(program,vs); GLES20.glAttachShader(program,fs); GLES20.glLinkProgram(program);
        posHandle=GLES20.glGetAttribLocation(program,"aPosition");
        mvpHandle=GLES20.glGetUniformLocation(program,"uMVP"); colorHandle=GLES20.glGetUniformLocation(program,"uColor");
        lastFrame=System.currentTimeMillis();
    }
    private int compile(int type,String src){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s;}
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){
        GLES20.glViewport(0,0,w,h); float r=(float)w/Math.max(1,h); Matrix.frustumM(projection,0,-r,r,-1,1,2,60);
    }

    @Override public void onDrawFrame(GL10 gl) {
        long now=System.currentTimeMillis(); float dt=Math.min(0.05f,(now-lastFrame)/1000f); lastFrame=now;
        // The prototype uses a conservative acceleration model; the displayed speed never exceeds 250 km/h.
        float target=throttle>0.05f ? throttle*250f : 0f;
        speed += (target-speed)*Math.min(1f,dt*(throttle>0.05f?0.55f:1.2f));
        speed=Math.max(0f,Math.min(250f,speed));
        carYaw += steering*speed*dt*0.012f;

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        float rad=(float)Math.toRadians(cameraYaw);
        float cx=(float)Math.sin(rad)*10f, cz=(float)Math.cos(rad)*10f;
        Matrix.setLookAtM(view,0,cx,4.4f,cz,0,0.2f,0,0,1,0);
        drawBox(0f,-0.35f,0f,2.0f,0.65f,3.0f,0.10f,0.12f,0.15f);
        drawBox(0f,0.62f,-0.25f,1.65f,0.85f,1.55f,0.07f,0.12f,0.17f);
        drawBox(0f,0.12f,2.96f,1.85f,0.35f,0.08f,0.75f,0.82f,0.88f);
        drawBox(0f,0.12f,-3.02f,1.85f,0.35f,0.08f,0.8f,0.08f,0.07f);
        for(int side=-1;side<=1;side+=2) for(int axle=-1;axle<=1;axle+=2)
            drawBox(side*1.95f,-0.48f,axle*1.9f,0.28f,0.65f,0.68f,0.025f,0.03f,0.035f);
        drawBox(0f,-1.08f,0f,7f,0.08f,7f,0.12f,0.15f,0.18f);
    }

    private void drawBox(float x,float y,float z,float sx,float sy,float sz,float cr,float cg,float cb){
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,x,y,z);
        Matrix.scaleM(model,0,sx,sy,sz);
        Matrix.multiplyMM(temp,0,view,0,model,0);
        Matrix.multiplyMM(mvp,0,projection,0,temp,0);
        GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0);
        GLES20.glUniform4f(colorHandle,cr,cg,cb,1f);
        GLES20.glEnableVertexAttribArray(posHandle);
        GLES20.glVertexAttribPointer(posHandle,3,GLES20.GL_FLOAT,false,0,cubeBuffer);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
        GLES20.glDisableVertexAttribArray(posHandle);
    }
}
