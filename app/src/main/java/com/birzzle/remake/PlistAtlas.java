package com.birzzle.remake;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * cocos2d 风格 plist 图集解析 + 纹理加载。
 * 帧数据：x/y/width/height/originalWidth/originalHeight/offsetX/offsetY。
 */
public class PlistAtlas {
    private static final Pattern FRAME = Pattern.compile(
            "<key>([^<]+\\.png)</key>\\s*<dict>(.*?)</dict>", Pattern.DOTALL);
    private static final Pattern FIELD = Pattern.compile(
            "<key>(\\w+)</key>\\s*<(?:integer|real)>([^<]+)</(?:integer|real)>");

    public final Map<String, Region> regions = new HashMap<>();
    public final int texture;
    public final int width;
    public final int height;

    public PlistAtlas(AssetManager am, String plistPath) throws IOException {
        String xml = readText(am, plistPath);
        String pngPath = plistPath.replace(".plist", ".png");
        Bitmap bmp = decode(am, pngPath);
        width = bmp.getWidth();
        height = bmp.getHeight();
        texture = createTexture(bmp);
        bmp.recycle();

        Matcher fm = FRAME.matcher(xml);
        while (fm.find()) {
            String name = fm.group(1);
            Map<String, Float> f = new HashMap<>();
            Matcher ff = FIELD.matcher(fm.group(2));
            while (ff.find()) {
                try {
                    f.put(ff.group(1), Float.parseFloat(ff.group(2).trim()));
                } catch (NumberFormatException ignored) {
                }
            }
            if (!f.containsKey("x") || !f.containsKey("y") || !f.containsKey("width") || !f.containsKey("height")) {
                continue;
            }
            Region r = new Region();
            r.name = name;
            r.texture = texture;
            float x = f.get("x"), y = f.get("y"), w = f.get("width"), h = f.get("height");
            r.w = (int) w;
            r.h = (int) h;
            r.u0 = x / width;
            r.v0 = y / height;
            r.u1 = (x + w) / width;
            r.v1 = (y + h) / height;
            r.ow = f.containsKey("originalWidth") ? f.get("originalWidth").intValue() : r.w;
            r.oh = f.containsKey("originalHeight") ? f.get("originalHeight").intValue() : r.h;
            r.offsetX = f.containsKey("offsetX") ? f.get("offsetX") : 0;
            r.offsetY = f.containsKey("offsetY") ? f.get("offsetY") : 0;
            regions.put(name, r);
        }
    }

    public Region get(String frame) {
        return regions.get(frame);
    }

    private static String readText(AssetManager am, String path) throws IOException {
        try (InputStream is = am.open(path)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return bos.toString("UTF-8");
        }
    }

    private static Bitmap decode(AssetManager am, String path) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        try (InputStream is = am.open(path)) {
            Bitmap b = BitmapFactory.decodeStream(is, null, o);
            if (b == null) {
                throw new IOException("decode failed: " + path);
            }
            return b;
        }
    }

    private static int createTexture(Bitmap bmp) {
        int[] ids = new int[1];
        GLES20.glGenTextures(1, ids, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0);
        return ids[0];
    }
}
