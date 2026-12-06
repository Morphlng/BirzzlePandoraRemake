package com.birzzle.remake;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLUtils;

import java.io.IOException;
import java.io.InputStream;

/** 独立纹理（非图集）加载。 */
public class Textures {
    /** 1x1 白色纹理：用于绘制纯色矩形（冒号、遮罩等）。 */
    public static Region whitePixel() {
        Bitmap bmp = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        bmp.setPixel(0, 0, 0xFFFFFFFF);
        int[] ids = new int[1];
        GLES20.glGenTextures(1, ids, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0);
        bmp.recycle();
        Region r = new Region();
        r.name = "white";
        r.texture = ids[0];
        r.u0 = 0f;
        r.v0 = 0f;
        r.u1 = 1f;
        r.v1 = 1f;
        r.w = 1;
        r.h = 1;
        r.ow = 1;
        r.oh = 1;
        return r;
    }

    public static Region load(AssetManager am, String path) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap bmp;
        try (InputStream is = am.open(path)) {
            bmp = BitmapFactory.decodeStream(is, null, o);
        }
        if (bmp == null) throw new IOException("decode failed: " + path);
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] ids = new int[1];
        GLES20.glGenTextures(1, ids, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0);
        bmp.recycle();
        Region r = new Region();
        r.name = path;
        r.texture = ids[0];
        r.u0 = 0f;
        r.v0 = 0f;
        r.u1 = 1f;
        r.v1 = 1f;
        r.w = w;
        r.h = h;
        r.ow = w;
        r.oh = h;
        return r;
    }
}
