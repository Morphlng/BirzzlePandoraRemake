package com.birzzle.remake;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** 极简 GLES2 精灵批渲染器：单纹理批量绘制。 */
public class Gfx {
    public static final float VW = 640f;
    public static final float VH = 960f;

    private final int mProgram;
    private final int mAPos;
    private final int mAUv;
    private final int mUMvp;
    private final int mUTex;
    private final int mUColor;
    private final FloatBuffer mBuf;
    private final float[] mMvp = new float[16];
    private int mTex = -1;

    private static final String VS =
            "uniform mat4 uMVP;\n" +
            "attribute vec2 aPos;\n" +
            "attribute vec2 aUv;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "  vUv = aUv;\n" +
            "  gl_Position = uMVP * vec4(aPos, 0.0, 1.0);\n" +
            "}";

    private static final String FS =
            "precision mediump float;\n" +
            "uniform sampler2D uTex;\n" +
            "uniform vec4 uColor;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "  gl_FragColor = texture2D(uTex, vUv) * uColor;\n" +
            "}";

    public Gfx() {
        mProgram = link(VS, FS);
        mAPos = GLES20.glGetAttribLocation(mProgram, "aPos");
        mAUv = GLES20.glGetAttribLocation(mProgram, "aUv");
        mUMvp = GLES20.glGetUniformLocation(mProgram, "uMVP");
        mUTex = GLES20.glGetUniformLocation(mProgram, "uTex");
        mUColor = GLES20.glGetUniformLocation(mProgram, "uColor");
        mBuf = ByteBuffer.allocateDirect(16 * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        ortho(mMvp, 0, VW, VH, 0);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    public void begin() {
        GLES20.glUseProgram(mProgram);
        GLES20.glUniformMatrix4fv(mUMvp, 1, false, mMvp, 0);
        mTex = -1;
    }

    public void end() {
    }

    /** 切换加法混合：白色云雾/星光叠加时会明显提亮，用来做闪光、火鸟、爆炸。 */
    public void setAdditive(boolean on) {
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,
                on ? GLES20.GL_ONE : GLES20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** 绘制图集区域（虚拟坐标，y 向下）。 */
    public void draw(Region r, float x, float y, float w, float h, float alpha) {
        draw(r, x, y, w, h, alpha, false, false);
    }

    /** 支持水平/垂直翻转的绘制。 */
    public void draw(Region r, float x, float y, float w, float h, float alpha,
                     boolean flipX, boolean flipY) {
        drawColor(r, x, y, w, h, 1f, 1f, 1f, alpha, flipX, flipY);
    }

    /** 带颜色乘算的绘制（用于把白色字染成深色）。 */
    public void drawTint(Region r, float x, float y, float w, float h, float alpha,
                         float cr, float cg, float cb) {
        drawColor(r, x, y, w, h, cr, cg, cb, alpha, false, false);
    }

    private void drawColor(Region r, float x, float y, float w, float h,
                           float cr, float cg, float cb, float alpha,
                           boolean flipX, boolean flipY) {
        if (r == null) return;
        if (mTex != r.texture) {
            mTex = r.texture;
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTex);
            GLES20.glUniform1i(mUTex, 0);
        }
        float u0 = flipX ? r.u1 : r.u0;
        float u1 = flipX ? r.u0 : r.u1;
        float v0 = flipY ? r.v1 : r.v0;
        float v1 = flipY ? r.v0 : r.v1;
        mBuf.clear();
        // tri strip: (x,y) (x+w,y) (x,y+h) (x+w,y+h)
        put(x, y, u0, v0);
        put(x + w, y, u1, v0);
        put(x, y + h, u0, v1);
        put(x + w, y + h, u1, v1);
        mBuf.position(0);

        GLES20.glEnableVertexAttribArray(mAPos);
        GLES20.glEnableVertexAttribArray(mAUv);
        GLES20.glVertexAttribPointer(mAPos, 2, GLES20.GL_FLOAT, false, 16, mBuf);
        mBuf.position(2);
        GLES20.glVertexAttribPointer(mAUv, 2, GLES20.GL_FLOAT, false, 16, mBuf);
        GLES20.glUniform4f(mUColor, cr, cg, cb, alpha);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    /** 居中绘制，宽高按 originalWidth/Height。 */
    public void drawCentered(Region r, float cx, float cy, float scale, float alpha) {
        if (r == null) return;
        float w = r.ow * scale;
        float h = r.oh * scale;
        draw(r, cx - w / 2f, cy - h / 2f, w, h, alpha);
    }

    /** 居中绘制，X/Y 独立缩放（下落拉伸、消除压扁用）。 */
    public void drawCentered2(Region r, float cx, float cy, float sx, float sy, float alpha) {
        if (r == null) return;
        float w = r.ow * sx;
        float h = r.oh * sy;
        draw(r, cx - w / 2f, cy - h / 2f, w, h, alpha);
    }

    private void put(float x, float y, float u, float v) {
        mBuf.put(x).put(y).put(u).put(v);
    }

    private static void ortho(float[] m, float l, float r, float b, float t) {
        // 注意：这里传入上边界为 0、下边界为 VH（y 向下）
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
