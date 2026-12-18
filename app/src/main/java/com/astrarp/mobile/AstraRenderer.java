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

/** Low-poly open-world renderer for ASTRA RP. */
public class AstraRenderer implements GLSurfaceView.Renderer {
    private static final String VERTEX="attribute vec4 aPosition; uniform mat4 uMVP; varying float vFog; void main(){ gl_Position=uMVP*aPosition; vFog=clamp((gl_Position.z/gl_Position.w-0.18)*0.42,0.0,0.78); }";
    private static final String FRAGMENT="precision mediump float; uniform vec4 uColor; varying float vFog; void main(){ vec3 sky=vec3(0.57,0.75,0.89); gl_FragColor=vec4(mix(uColor.rgb,sky,vFog),uColor.a); }";
    private final float[] projection=new float[16],view=new float[16],model=new float[16],temp=new float[16],mvp=new float[16];
    private FloatBuffer cubeBuffer;
    private int program,posHandle,mvpHandle,colorHandle;
    private volatile float cameraYaw=18f,cameraPitch=-12f,steering=0f,throttle=0f,brake=0f,speed=0f,carYaw=0f;
    private float carX=0f,carZ=0f;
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
    public void dragCamera(float dx,float dy){cameraYaw+=dx*0.32f;cameraPitch=Math.max(-28f,Math.min(14f,cameraPitch+dy*0.22f));}
    public void setDriveInput(float x,float y){setDriveControls(x,Math.max(0,y),Math.max(0,-y));}
    public void setDriveControls(float steer,float gas,float brakeInput){steering=steer;throttle=gas;brake=brakeInput;}
    public float getSpeed(){return speed;}

    @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){
        GLES20.glClearColor(0.40f,0.70f,0.91f,1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        ByteBuffer b=ByteBuffer.allocateDirect(cube.length*4).order(ByteOrder.nativeOrder());
        cubeBuffer=b.asFloatBuffer();cubeBuffer.put(cube).position(0);
        int vs=compile(GLES20.GL_VERTEX_SHADER,VERTEX),fs=compile(GLES20.GL_FRAGMENT_SHADER,FRAGMENT);
        program=GLES20.glCreateProgram();GLES20.glAttachShader(program,vs);GLES20.glAttachShader(program,fs);GLES20.glLinkProgram(program);
        posHandle=GLES20.glGetAttribLocation(program,"aPosition");
        mvpHandle=GLES20.glGetUniformLocation(program,"uMVP");colorHandle=GLES20.glGetUniformLocation(program,"uColor");
        lastFrame=System.currentTimeMillis();
    }
    private int compile(int type,String src){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s;}
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){
        GLES20.glViewport(0,0,w,h);float ratio=(float)w/Math.max(1,h);Matrix.frustumM(projection,0,-ratio,ratio,-1,1,1.8f,130f);
    }

    @Override public void onDrawFrame(GL10 gl){
        long now=System.currentTimeMillis();float dt=Math.min(0.05f,(now-lastFrame)/1000f);lastFrame=now;
        if(brake>0.05f)speed=Math.max(0f,speed-190f*brake*dt);
        else if(throttle>0.05f)speed=Math.min(165f,speed+34f*throttle*dt);
        else speed=Math.max(0f,speed-12f*dt);
        carYaw+=steering*(speed/165f)*78f*dt;
        float travel=(speed/10f)*dt;
        float yawRad=(float)Math.toRadians(carYaw);
        carX+=(float)Math.sin(yawRad)*travel;
        carZ+=(float)Math.cos(yawRad)*travel;
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(posHandle);
        GLES20.glVertexAttribPointer(posHandle,3,GLES20.GL_FLOAT,false,0,cubeBuffer);
        float rad=(float)Math.toRadians(cameraYaw);
        float distance=13f;
        float cx=(float)Math.sin(rad)*distance,cz=(float)Math.cos(rad)*distance;
        float cy=4.2f-(float)Math.sin(Math.toRadians(cameraPitch))*3f;
        Matrix.setLookAtM(view,0,cx,cy,cz,0,0.15f,0,0,1,0);

        // Ground, road, pavements and lane markings.
        drawBox(0,-1.30f,carZ,55,0.12f,150,0.19f,0.43f,0.19f);
        drawBox(0,-1.14f,carZ,5.5f,0.07f,150,0.19f,0.20f,0.21f);
        drawBox(-5.95f,-1.08f,carZ,0.45f,0.10f,150,0.58f,0.55f,0.48f);
        drawBox(5.95f,-1.08f,carZ,0.45f,0.10f,150,0.58f,0.55f,0.48f);
        for(int z=-65;z<=65;z+=9)drawBox(0,-1.055f,carZ+z,0.09f,0.012f,3.0f,0.91f,0.83f,0.61f);

        // A denser low-poly neighbourhood.
        for(int i=0;i<5;i++){
            float z=carZ-30+i*10;
            city(-10.5f,z,3.2f,3.0f,4.0f+(i%3)*1.1f,0.68f-(i%2)*0.08f,0.48f,0.34f);
            city(10.5f,z+4,3.2f,3.0f,3.6f+(i%2)*1.4f,0.72f,0.61f-(i%3)*0.06f,0.43f);
        }
        // Street lamps.
        for(int z=-24;z<=48;z+=24){
            float pz=carZ+z;
            drawBox(-6.7f,0.5f,pz,0.09f,1.55f,0.09f,0.18f,0.19f,0.20f);
            drawBox(-6.35f,2.0f,pz,0.48f,0.07f,0.08f,0.18f,0.19f,0.20f);
            drawBox(-6.0f,1.88f,pz,0.22f,0.10f,0.22f,1.0f,0.83f,0.48f);
            drawBox(6.7f,0.5f,pz+5,0.09f,1.55f,0.09f,0.18f,0.19f,0.20f);
            drawBox(6.35f,2.0f,pz+5,0.48f,0.07f,0.08f,0.18f,0.19f,0.20f);
            drawBox(6.0f,1.88f,pz+5,0.22f,0.10f,0.22f,1.0f,0.83f,0.48f);
        }
        // Palm trees with several fronds.
        for(int z=-24;z<=48;z+=24){
            palm(-7.3f,carZ+z);palm(7.3f,carZ+z+6);
        }
        // Parked low-poly cars along the side streets.
        parkedCar(-8.2f,carZ-16f,0.85f,0.18f,0.20f,0.22f);

        // Player SUV: boxy G-Class silhouette with glass, grille, lamps and roof rails.
        carBox(0,-0.36f,0,2.0f,0.66f,3.0f,0.035f,0.045f,0.055f);
        carBox(0,0.58f,-0.30f,1.66f,0.82f,1.58f,0.045f,0.06f,0.075f);
        carBox(0,0.64f,1.12f,1.48f,0.52f,0.06f,0.10f,0.20f,0.25f);
        carBox(0,0.64f,-1.72f,1.48f,0.52f,0.06f,0.10f,0.20f,0.25f);
        carBox(-1.69f,0.62f,-0.30f,0.035f,0.52f,1.15f,0.10f,0.20f,0.25f);
        carBox(1.69f,0.62f,-0.30f,0.035f,0.52f,1.15f,0.10f,0.20f,0.25f);
        carBox(0,0.12f,3.02f,1.86f,0.32f,0.08f,0.13f,0.14f,0.15f);
        carBox(0,0.05f,3.12f,0.72f,0.25f,0.035f,0.72f,0.75f,0.70f);
        carBox(-1.35f,0.08f,3.10f,0.32f,0.22f,0.06f,0.98f,0.91f,0.68f);
        carBox(1.35f,0.08f,3.10f,0.32f,0.22f,0.06f,0.98f,0.91f,0.68f);
        carBox(0,-0.10f,-3.06f,1.84f,0.30f,0.09f,0.72f,0.05f,0.04f);
        carBox(0,1.43f,-0.28f,1.30f,0.08f,1.35f,0.025f,0.03f,0.035f);
        for(int side=-1;side<=1;side+=2)for(int axle=-1;axle<=1;axle+=2){
            carBox(side*1.94f,-0.52f,axle*1.88f,0.30f,0.62f,0.70f,0.018f,0.02f,0.025f);
            carBox(side*2.12f,-0.52f,axle*1.88f,0.035f,0.28f,0.32f,0.48f,0.50f,0.52f);
        }
        carBox(0,-0.72f,3.12f,1.92f,0.12f,0.16f,0.10f,0.11f,0.12f);
        GLES20.glDisableVertexAttribArray(posHandle);
    }

    private void city(float x,float z,float sx,float sz,float height,float r,float g,float b){
        drawBox(x,height,z,sx,height,sz,r,g,b);
        drawBox(x,height*2.02f,z,sx*1.04f,0.10f,sz*1.04f,r*0.78f,g*0.78f,b*0.78f);
        for(int row=0;row<2;row++)
            for(int col=-1;col<=1;col+=2)
                drawBox(x+col*sx*0.52f,0.65f+row*1.35f,z+sz+0.035f,sx*0.19f,0.28f,0.04f,0.12f,0.23f,0.29f);
        drawBox(x,0.22f,z+sz+0.04f,sx*0.28f,0.22f,0.05f,0.24f,0.16f,0.11f);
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
        Matrix.setIdentityM(model,0);Matrix.rotateM(model,0,carYaw,0,1,0);
        Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);
        drawModel();
        GLES20.glUniform4f(colorHandle,r,g,b,1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
    }
    private void drawModel(){
        Matrix.multiplyMM(temp,0,view,0,model,0);Matrix.multiplyMM(mvp,0,projection,0,temp,0);
        GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0);
    }
    private void drawBox(float x,float y,float z,float sx,float sy,float sz,float r,float g,float b){
        Matrix.setIdentityM(model,0);Matrix.rotateM(model,0,-carYaw,0,1,0);Matrix.translateM(model,0,-carX,0,-carZ);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);
        drawModel();GLES20.glUniform4f(colorHandle,r,g,b,1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);
    }
}
