package com.birzzle.remake;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.opengl.GLES20;

import java.nio.ByteBuffer;

final class Ui {
    record Box(float x, float y, float w, float h) {
        boolean hits(float px, float py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
    }

    static final Box LEFT = new Box(84, 731, 220, 62);
    static final Box RIGHT = new Box(336, 731, 220, 62);
    static final int INK = 0x101d2b;
    static final int PAPER = 0xf1f5eb;
    static final int MUTED = 0xaab9c5;
    private static final int GLYPH_WIDTH = 24, GLYPH_HEIGHT = 40;
    private static final int MASK_CORNER = 16;
    private final Region white;
    private final Region[] glyphs = new Region[95];
    private final Region[] caps = new Region['Z' - ' ' + 1];
    private final float[] advances = new float[caps.length];
    private final Region[] corners = new Region[4];
    private final Region[] displayDigits = new Region[10];
    private final Region levelWord, startWord, birdsWord;
    final Region feather;

    Ui(Region white) {
        this.white = white;
        int cols = 16, width = cols * GLYPH_WIDTH, glyphHeight = 6 * GLYPH_HEIGHT;
        int height = 576 + 5 * 36;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(Color.WHITE);
        paint.setTextSize(30);
        int[] texture = new int[1];
        GLES20.glGenTextures(1, texture, 0);
        for (int i = 0; i < glyphs.length; i++) {
            int x = i % cols * GLYPH_WIDTH, y = i / cols * GLYPH_HEIGHT;
            canvas.drawText(Character.toString((char) (32 + i)), x + GLYPH_WIDTH / 2f, y + 30, paint);
            glyphs[i] = atlasRegion(texture[0], x, y, GLYPH_WIDTH, GLYPH_HEIGHT, width, height);
        }
        int maskWidth = 2 * MASK_CORNER;
        canvas.drawRoundRect(new RectF(0, glyphHeight, maskWidth, glyphHeight + maskWidth), MASK_CORNER, MASK_CORNER, paint);
        for (int i = 0; i < corners.length; i++) {
            corners[i] = atlasRegion(texture[0], i % 2 * MASK_CORNER, glyphHeight + i / 2 * MASK_CORNER,
                    MASK_CORNER, MASK_CORNER, width, height);
        }
        // The large type and feather share the UI atlas. No text bitmaps during play.
        paint.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        paint.setTextSize(28);
        for (int i = 0; i < caps.length; i++) {
            int x = i % 12 * 32, y = 576 + i / 12 * 36;
            String letter = Character.toString((char) (' ' + i));
            advances[i] = paint.measureText(letter) + 0.6f;
            canvas.drawText(letter, x + 16, y + 28, paint);
            caps[i] = atlasRegion(texture[0], x, y, 32, 36, width, height);
        }
        paint.setTextSize(65);
        for (int i = 0; i < displayDigits.length; i++) {
            int x = (i % 5) * 54, y = 274 + i / 5 * 78;
            canvas.drawText(Integer.toString(i), x + 27, y + 62, paint);
            displayDigits[i] = atlasRegion(texture[0], x, y, 54, 78, width, height);
        }
        paint.setTextSize(54);
        canvas.drawText("LEVEL", 96, 488, paint);
        canvas.drawText("START!", 120, 558, paint);
        levelWord = atlasRegion(texture[0], 0, 432, 192, 70, width, height);
        startWord = atlasRegion(texture[0], 0, 502, 240, 70, width, height);
        paint.setTextSkewX(-0.16f);
        paint.setTextSize(46);
        canvas.drawText("BIRDS!", 284, 481, paint);
        birdsWord = atlasRegion(texture[0], 196, 430, 186, 68, width, height);
        Path plume = new Path();
        plume.moveTo(288, 365);
        plume.cubicTo(308, 350, 292, 314, 352, 291);
        plume.quadTo(351, 325, 321, 335);
        plume.lineTo(336, 334);
        plume.quadTo(319, 353, 303, 352);
        plume.close();
        canvas.drawPath(plume, paint);
        feather = atlasRegion(texture[0], 284, 286, 74, 84, width, height);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        bitmap.recycle();
        ByteBuffer mask = ByteBuffer.allocateDirect(pixels.length * 4);
        for (int pixel : pixels) {
            mask.put((byte) 255).put((byte) 255).put((byte) 255).put((byte) (pixel >>> 24));
        }
        mask.flip();
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, width, height, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, mask);
    }

    private static Region atlasRegion(int texture, int x, int y, int w, int h, int width, int height) {
        Region region = new Region();
        region.texture = texture;
        region.ow = region.w = w;
        region.oh = region.h = h;
        region.u0 = (x + 0.5f) / width;
        region.v0 = (y + 0.5f) / height;
        region.u1 = (x + w - 0.5f) / width;
        region.v1 = (y + h - 0.5f) / height;
        return region;
    }

    void title(Gfx g, String level, float y, float flip) {
        if (flip < 0.01f) return;
        float start = 320 - (level == null ? 0 : Math.min(4, level.length()) * 20);
        for (int pass = 0; pass < 2; pass++) {
            float cy = y + (pass == 0 ? 3 : 0);
            int color = pass == 0 ? 0x052724 : level == null ? 0xffffff : 0xffdd70;
            if (level == null) {
                tint(g, startWord, 200, cy - 35 * flip, 240, 70 * flip, color, 1);
            } else {
                tint(g, levelWord, start - 96, cy - 35 * flip, 192, 70 * flip, color, 1);
                float step = Math.min(40f, 160f / level.length());
                for (int i = 0; i < level.length(); i++) {
                    tint(g, displayDigits[level.charAt(i) - '0'], start + 88 + i * step,
                            cy - 35 * flip, step * 1.2f, 70 * flip, color, 1);
                }
            }
        }
    }

    void birdCount(Gfx g, int count, float x, float y, float size, float alpha) {
        float start = x - (count < 10 ? 108 : 128) * size;
        for (int pass = 0; pass < 6; pass++) {
            float dx = (pass == 1 ? -3 : pass == 2 ? 3 : 0) * size;
            float dy = (pass == 0 ? 6 : pass == 3 ? -3 : pass == 4 ? 3 : 0) * size;
            int color = pass == 0 ? 0x39192c : pass == 5 ? 0x1267bd : 0xffef88;
            float left = start + dx;
            if (count >= 10) {
                tint(g, displayDigits[count / 10], left, y + dy - 47 * size,
                        58 * size, 84 * size, color, alpha);
                left += 41 * size;
            }
            tint(g, displayDigits[count % 10], left, y + dy - 47 * size,
                    58 * size, 84 * size, color, alpha);
            tint(g, birdsWord, left + 46 * size, y + dy - 27 * size,
                    174 * size, 64 * size, color, alpha);
        }
    }

    void block(Gfx g, float x, float y, float w, float h, int color, float alpha) {
        tint(g, white, x, y, w, h, color, alpha);
    }

    void rounded(Gfx g, float x, float y, float w, float h, float radius, int color) {
        block(g, x + radius, y, w - 2 * radius, h, color, 1);
        if (h > 2 * radius) {
            block(g, x, y + radius, radius, h - 2 * radius, color, 1);
            block(g, x + w - radius, y + radius, radius, h - 2 * radius, color, 1);
        }
        for (int i = 0; i < corners.length; i++) {
            tint(g, corners[i], x + (i % 2 == 0 ? 0 : w - radius),
                    y + (i < 2 ? 0 : h - radius), radius, radius, color, 1);
        }
    }

    void label(Gfx g, String text, float x, float y, float height, int color) {
        float advance = height * 0.6f;
        for (int i = 0; i < text.length(); i++) {
            char glyph = text.charAt(i);
            if (glyph != ' ') tint(g, glyphs[glyph >= 32 && glyph <= 126 ? glyph - 32 : '?' - 32],
                    x + i * advance, y, advance, height, color, 1);
        }
    }

    void centered(Gfx g, String text, float x, float y, float height, int color) {
        label(g, text, x - text.length() * height * 0.3f, y, height, color);
    }

    // Proportional menu type, laid out in the same batch as the other UI masks.
    void caption(Gfx g, String text, float center, float y, float size, int color) {
        float scale = size / 28, width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += advances[capIndex(text.charAt(i))];
        }
        float x = center - width * scale / 2;
        for (int i = 0; i < text.length(); i++) {
            int index = capIndex(text.charAt(i));
            float step = advances[index] * scale;
            if (index != 0) tint(g, caps[index], x + step / 2 - 16 * scale, y,
                    32 * scale, 36 * scale, color, 1);
            x += step;
        }
    }

    private static int capIndex(char c) {
        c = Character.toUpperCase(c);
        return (c >= ' ' && c <= 'Z' ? c : '?') - ' ';
    }

    void button(Gfx g, Box box, String text, int accent, boolean enabled) {
        block(g, box.x, box.y, box.w, box.h, enabled ? accent : 0x354451, 1);
        centered(g, text, box.x + box.w / 2, box.y + (box.h - 25) / 2, 25, enabled ? INK : MUTED);
    }

    void panel(Gfx g, int accent) {
        block(g, 0, 0, 640, 960, INK, 0.85f);
        block(g, 60, 142, 520, 674, 0x1a2b3b, 1);
        block(g, 60, 142, 520, 5, accent, 1);
    }

    static int accent(int theme) {
        return switch (theme) {
            case 1 -> 0xe9b7fa;
            case 2 -> 0xf6bd75;
            default -> 0x97dfbc;
        };
    }

    private void tint(Gfx g, Region region, float x, float y, float w, float h, int color, float alpha) {
        g.drawTint(region, x, y, w, h, alpha, (color >> 16 & 255) / 255f,
                (color >> 8 & 255) / 255f, (color & 255) / 255f);
    }
}
