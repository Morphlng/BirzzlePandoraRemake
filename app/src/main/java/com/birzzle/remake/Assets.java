package com.birzzle.remake;

import android.content.res.AssetManager;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Assets {
    private final AssetManager mAm;
    private final Map<String, PlistAtlas> mAtlases = new HashMap<>();

    public Assets(AssetManager am) {
        mAm = am;
    }

    public PlistAtlas atlas(String plistPath) {
        PlistAtlas a = mAtlases.get(plistPath);
        if (a == null) {
            try {
                a = new PlistAtlas(mAm, plistPath);
            } catch (IOException e) {
                throw new RuntimeException("load atlas failed: " + plistPath, e);
            }
            mAtlases.put(plistPath, a);
        }
        return a;
    }

    public Region get(String plistPath, String frame) {
        return atlas(plistPath).get(frame);
    }

    private Region mWhite;
    private Ui ui;

    public Region white() {
        if (mWhite == null) mWhite = Textures.whitePixel();
        return mWhite;
    }

    Ui ui() {
        if (ui == null) ui = new Ui(white());
        return ui;
    }

    private final Map<String, Region> mTextures = new HashMap<>();

    public Region texture(String path) {
        Region r = mTextures.get(path);
        if (r == null) {
            try {
                r = Textures.load(mAm, path);
            } catch (IOException e) {
                throw new RuntimeException("load texture failed: " + path, e);
            }
            mTextures.put(path, r);
        }
        return r;
    }
}
