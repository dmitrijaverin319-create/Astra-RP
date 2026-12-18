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
    private static final String VERTEX =
            "attribute vec4 aPosition; uniform mat4 uMVP; void main(){ gl_Position=uMVP*aPosition; }";
    private static final String FRAGMENT =
            "precision mediump float; uniform vec4 uColor; void main(){ gl_FragColor=uColor; }";

    private final Context context;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] model = new float[16];
    private final float[] temp = new float[16];
    private final float[] mvp = new float[16];
    private FloatBuffer vertices;
    private int program, positionHandle, mvpHandle, colorHandle;
    private volatile float angle = 20f, tilt = -18f;
    private long startTime;

    private final float[] cube = {
        -1,-1, 1,  1,-1, 1,  1, 1, 1,  -1,-1, 1,  1, 1, 1,  -1,1,1,
        -1,-1,-1, -1,1,-1, 1,1,-1,  -1,-1,-1, 1,1,-1, 1,-1,-1,
        -1,1,-1, -1,1,1, 1,1,1,  -1,1,-1, 1,1,1, 1,1,-1,
        -1,-1,-1, 1,-1,-1, 1,-1,1,  -1,-1,-1, 1,-1,1, -1,-1,1,
        1,-1,-1, 1,1,-1, 1,1,1,  1,-1,-1, 1,1,1, 1,-1,1,
        -1,-1,-1, -1,-1,1, -1,1,1,  -1,-1,-1, -1,1,1, -1,1,-1
    };

    public AstraRenderer(Context context) { this.context = context; }

    public void drag(float dx, float dy) {
        angle += dx * 0.45f;
        tilt = Math.max(-65f, Math.min(65f, tilt + dy * 0.35f));
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.025f, 0.045f, 0.09f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        ByteBuffer bb = ByteBuffer.allocateDirect(cube.length * 4).order(ByteOrder.nativeOrder());
        vertices = bb.asFloatBuffer();
        vertices.put(cube).position(0);
        int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vs);
        GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        mvpHandle = GLES20.glGetUniformLocation(program, "uMVP");
        colorHandle = GLES20.glGetUniformLocation(program, "uColor");
        startTime = System.currentTimeMillis();
    }

    private int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        return shader;
    }

    @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float ratio = (float) width / Math.max(1, height);
        Matrix.frustumM(projection, 0, -ratio, ratio, -1, 1, 2, 20);
    }

    @Override public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        Matrix.setLookAtM(view, 0, 0, 0, 7.5f, 0, 0, 0, 0, 1, 0);
        Matrix.setIdentityM(model, 0);
        float elapsed = (System.currentTimeMillis() - startTime) / 1000f;
        Matrix.rotateM(model, 0, angle + elapsed * 8f, 0, 1, 0);
        Matrix.rotateM(model, 0, tilt, 1, 0, 0);
        Matrix.multiplyMM(temp, 0, view, 0, model, 0);
        Matrix.multiplyMM(mvp, 0, projection, 0, temp, 0);
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvp, 0);
        GLES20.glUniform4f(colorHandle, 0.18f, 0.72f, 1f, 1f);
        GLES20.glEnableVertexAttribArray(positionHandle);
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertices);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36);
        GLES20.glDisableVertexAttribArray(positionHandle);
    }
}
