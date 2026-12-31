package com.birzzle.remake;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

public class Gfx {
    public static final float VW = 640f;
    public static final float VH = 960f;

    private final int mProgram;
    private final int mAPos;
    private final int mAUv;
    private final int mUMvp;
    private final int mUTex;
    private final int mAColor;
    private static final int CAPACITY = 512;
    private static final int STRIDE = 8 * Float.BYTES;
    private final ShortBuffer indices;
    private boolean additive;
    private int sprites;
    private final FloatBuffer mBuf;
    private final float[] vertices = new float[CAPACITY * 4 * STRIDE / Float.BYTES];
    private int cursor;
    private float offsetY;

    void setOffsetY(float y) { offsetY = y; }
    private final float[] mMvp = new float[16];
    private int mTex = -1;

    private static final String VS =
            "uniform mat4 uMVP;\n" +
            "attribute vec2 aPos;\n" +
            "attribute vec2 aUv;\n" +
            "attribute vec4 aColor;\n" +
            "varying lowp vec4 vColor;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "  vUv = aUv;\n" +
            "  vColor = aColor;\n" +
            "  gl_Position = uMVP * vec4(aPos, 0.0, 1.0);\n" +
            "}";

    private static final String FS =
            "precision mediump float;\n" +
            "uniform sampler2D uTex;\n" +
            "varying lowp vec4 vColor;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "  gl_FragColor = texture2D(uTex, vUv) * vColor;\n" +
            "}";

    public Gfx() {
        mProgram = link(VS, FS);
        mAPos = GLES20.glGetAttribLocation(mProgram, "aPos");
        mAUv = GLES20.glGetAttribLocation(mProgram, "aUv");
        mUMvp = GLES20.glGetUniformLocation(mProgram, "uMVP");
        mUTex = GLES20.glGetUniformLocation(mProgram, "uTex");
        mAColor = GLES20.glGetAttribLocation(mProgram, "aColor");
        mBuf = ByteBuffer.allocateDirect(CAPACITY * 4 * STRIDE)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        indices = ByteBuffer.allocateDirect(CAPACITY * 6 * Short.BYTES)
                .order(ByteOrder.nativeOrder()).asShortBuffer();
        for (int i = 0; i < CAPACITY * 4; i += 4) {
            indices.put((short) i).put((short) (i + 1)).put((short) (i + 2));
            indices.put((short) (i + 2)).put((short) (i + 1)).put((short) (i + 3));
        }
        indices.flip();
        ortho(mMvp, 0, VW, VH, 0);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    public void begin() {
        GLES20.glUseProgram(mProgram);
        GLES20.glUniformMatrix4fv(mUMvp, 1, false, mMvp, 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glUniform1i(mUTex, 0);
        GLES20.glEnableVertexAttribArray(mAPos);
        GLES20.glEnableVertexAttribArray(mAUv);
        GLES20.glEnableVertexAttribArray(mAColor);
        mTex = -1;
    }

    public void end() {
        flush();
        setAdditive(false);
    }

    // Only consecutive sprites share a draw, preserving painter order.
    private void flush() {
        if (sprites == 0) return;
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTex);
        mBuf.put(vertices, 0, cursor);
        cursor = 0;
        mBuf.position(0);
        GLES20.glVertexAttribPointer(mAPos, 2, GLES20.GL_FLOAT, false, STRIDE, mBuf);
        mBuf.position(2);
        GLES20.glVertexAttribPointer(mAUv, 2, GLES20.GL_FLOAT, false, STRIDE, mBuf);
        mBuf.position(4);
        GLES20.glVertexAttribPointer(mAColor, 4, GLES20.GL_FLOAT, false, STRIDE, mBuf);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, sprites * 6, GLES20.GL_UNSIGNED_SHORT, indices);
        sprites = 0;
        mBuf.clear();
    }

    public void setAdditive(boolean on) {
        if (additive == on) return;
        flush();
        additive = on;
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,
                on ? GLES20.GL_ONE : GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    public void draw(Region r, float x, float y, float w, float h, float alpha) {
        draw(r, x, y, w, h, alpha, false, false);
    }

    public void draw(Region r, float x, float y, float w, float h, float alpha,
                     boolean flipX, boolean flipY) {
        drawColor(r, x, y, w, h, 1f, 1f, 1f, alpha, flipX, flipY);
    }

    public void drawTint(Region r, float x, float y, float w, float h, float alpha,
                         float cr, float cg, float cb) {
        drawColor(r, x, y, w, h, cr, cg, cb, alpha, false, false);
    }

    private void drawColor(Region r, float x, float y, float w, float h,
                           float cr, float cg, float cb, float alpha,
                           boolean flipX, boolean flipY) {
        if (r == null || alpha <= 0f) return;
        if (mTex != r.texture || sprites == CAPACITY) flush();
        mTex = r.texture;
        float u0 = flipX ? r.u1 : r.u0;
        float u1 = flipX ? r.u0 : r.u1;
        float v0 = flipY ? r.v1 : r.v0;
        float v1 = flipY ? r.v0 : r.v1;
        put(x, y, u0, v0, cr, cg, cb, alpha);
        put(x + w, y, u1, v0, cr, cg, cb, alpha);
        put(x, y + h, u0, v1, cr, cg, cb, alpha);
        put(x + w, y + h, u1, v1, cr, cg, cb, alpha);
        sprites++;
    }

    public void drawCentered(Region r, float cx, float cy, float scale, float alpha) {
        if (r == null) return;
        float w = r.ow * scale;
        float h = r.oh * scale;
        draw(r, cx - w / 2f, cy - h / 2f, w, h, alpha);
    }

    public void drawCentered2(Region r, float cx, float cy, float sx, float sy, float alpha) {
        if (r == null) return;
        float w = r.ow * sx;
        float h = r.oh * sy;
        draw(r, cx - w / 2f, cy - h / 2f, w, h, alpha);
    }

    void rotated(Region r, float cx, float cy, float w, float h, float angle,
                 float alpha, float red, float green, float blue) {
        if (r == null || alpha <= 0f) return;
        if (mTex != r.texture || sprites == CAPACITY) flush();
        mTex = r.texture;
        float c = (float) Math.cos(angle) * 0.5f, s = (float) Math.sin(angle) * 0.5f;
        float ax = w * c, ay = w * s, bx = -h * s, by = h * c;
        put(cx - ax - bx, cy - ay - by, r.u0, r.v0, red, green, blue, alpha);
        put(cx + ax - bx, cy + ay - by, r.u1, r.v0, red, green, blue, alpha);
        put(cx - ax + bx, cy - ay + by, r.u0, r.v1, red, green, blue, alpha);
        put(cx + ax + bx, cy + ay + by, r.u1, r.v1, red, green, blue, alpha);
        sprites++;
    }

    private void put(float x, float y, float u, float v, float r, float g, float b, float a) {
        int i = cursor;
        vertices[i] = x;
        vertices[i + 1] = y + offsetY;
        vertices[i + 2] = u;
        vertices[i + 3] = v;
        vertices[i + 4] = r;
        vertices[i + 5] = g;
        vertices[i + 6] = b;
        vertices[i + 7] = a;
        cursor = i + 8;
    }

    private static void ortho(float[] m, float l, float r, float b, float t) {
        for (int i = 0; i < 16; i++) m[i] = 0f;
        m[0] = 2f / (r - l);
        m[5] = 2f / (t - b);
        m[10] = -1f;
        m[12] = -(r + l) / (r - l);
        m[13] = -(t + b) / (t - b);
        m[15] = 1f;
    }

    private static int link(String vs, String fs) {
        int v = compile(GLES20.GL_VERTEX_SHADER, vs);
        int f = compile(GLES20.GL_FRAGMENT_SHADER, fs);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, v);
        GLES20.glAttachShader(p, f);
        GLES20.glLinkProgram(p);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) {
            throw new RuntimeException("link: " + GLES20.glGetProgramInfoLog(p));
        }
        GLES20.glDeleteShader(v);
        GLES20.glDeleteShader(f);
        return p;
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            throw new RuntimeException("compile: " + GLES20.glGetShaderInfoLog(s));
        }
        return s;
    }
}
