package com.birzzle.remake;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** 原版音频：MediaPlayer 播 BGM，SoundPool 播音效。 */
public class Audio {
    private static Audio sInstance;

    private final AssetManager mAm;
    private final File mCacheDir;
    private final SoundPool mPool;
    private final Map<String, Integer> mIds = new HashMap<>();
    private MediaPlayer mBgm;
    private String mBgmPath;
    private boolean mBgmPaused;

    private Audio(Context ctx) {
        mAm = ctx.getAssets();
        mCacheDir = ctx.getCacheDir();
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        mPool = new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build();
        preload("buttonclick.ogg");
        preload("pausebuttonclick.ogg");
        preload("Bird_remove.ogg");
        preload("Bird_add.ogg");
        preload("Bird_bounce.ogg");
        preload("Bird_droped.ogg");
        preload("pandora_box_remove.ogg");
        preload("pandora_up.ogg");
        preload("pandora_alert.ogg");
        preload("Bird_vibration.ogg");
        preload("item_lighting.ogg");
        preload("item_firebomb.ogg");
        preload("event_alert.ogg");
    }

    public static void init(Context ctx) {
        if (sInstance == null) sInstance = new Audio(ctx.getApplicationContext());
    }

    private void preload(String name) {
        try {
            AssetFileDescriptor afd = mAm.openFd("Sounds/SFX/" + name);
            int id = mPool.load(afd, 1);
            afd.close();
            mIds.put(name, id);
        } catch (Exception e) {
            try {
                File out = new File(mCacheDir, "sfx_" + name);
                if (!out.exists() || out.length() == 0) {
                    try (InputStream is = mAm.open("Sounds/SFX/" + name);
                         FileOutputStream os = new FileOutputStream(out)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
                    }
                }
                mIds.put(name, mPool.load(out.getAbsolutePath(), 1));
            } catch (Exception e2) {
                Log.w("BirzzleRemake", "sfx load failed: " + name, e2);
            }
        }
    }

    public static void sfx(String name) {
        if (sInstance != null) sInstance.playSfx(name);
    }

    private void playSfx(String name) {
        Integer id = mIds.get(name);
        if (id == null) {
            preload(name);
            id = mIds.get(name);
        }
        if (id != null) mPool.play(id, 0.75f, 0.75f, 1, 0, 1f);
    }

    public static void bgm(String path) {
        if (sInstance != null) sInstance.playBgm(path);
    }

    private void playBgm(String path) {
        if (path == null || path.equals(mBgmPath)) {
            if (mBgmPaused && mBgm != null) {
                mBgm.start();
                mBgmPaused = false;
            }
            return;
        }
        stopBgm();
        mBgmPath = path;
        try {
            AssetFileDescriptor afd = mAm.openFd(path);
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            mp.setLooping(true);
            mp.setVolume(0.55f, 0.55f);
            mp.setOnPreparedListener(p -> {
                if (!mBgmPaused && mBgm == p) p.start();
            });
            mp.prepareAsync();
            mBgm = mp;
            mBgmPaused = false;
        } catch (Exception e) {
            Log.w("BirzzleRemake", "bgm open fd failed, copy to cache: " + path, e);
            playBgmFromCache(path);
        }
    }

    private void playBgmFromCache(String path) {
        try {
            File out = new File(mCacheDir, path.replace('/', '_'));
            if (!out.exists() || out.length() == 0) {
                try (InputStream is = mAm.open(path); FileOutputStream os = new FileOutputStream(out)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
                }
            }
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            mp.setDataSource(out.getAbsolutePath());
            mp.setLooping(true);
            mp.setVolume(0.55f, 0.55f);
            mp.prepare();
            mp.start();
            mBgm = mp;
            mBgmPaused = false;
        } catch (Exception e) {
            Log.w("BirzzleRemake", "bgm cache fallback failed", e);
        }
    }

    private void stopBgm() {
        if (mBgm != null) {
            try {
                mBgm.stop();
            } catch (Exception ignored) {
            }
            mBgm.release();
            mBgm = null;
        }
        mBgmPath = null;
        mBgmPaused = false;
    }

    public static void pauseBgm() {
        if (sInstance != null && sInstance.mBgm != null && sInstance.mBgm.isPlaying()) {
            sInstance.mBgm.pause();
            sInstance.mBgmPaused = true;
        }
    }

    public static void resumeBgm() {
        if (sInstance != null && sInstance.mBgm != null && sInstance.mBgmPaused) {
            sInstance.mBgm.start();
            sInstance.mBgmPaused = false;
        }
    }
}
