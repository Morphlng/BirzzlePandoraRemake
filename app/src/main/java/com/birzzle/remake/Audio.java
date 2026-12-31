package com.birzzle.remake;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

final class Audio {
    private static final String TAG = "BirzzleRemake";
    private static volatile Audio instance;

    private final Context context;
    private final GameStore store;
    private final Handler owner = new Handler(Looper.getMainLooper());
    private final SoundPool pool;
    private final Map<String, Integer> samples = new HashMap<>();
    private final Set<Integer> readySamples = new HashSet<>();
    private MediaPlayer player;
    private String track;
    private boolean prepared;
    private boolean foreground;
    private boolean paused;

    private Audio(Context context, GameStore store) {
        this.context = context.getApplicationContext();
        this.store = store;
        pool = new SoundPool.Builder().setMaxStreams(10)
                .setAudioAttributes(attributes(AudioAttributes.CONTENT_TYPE_SONIFICATION)).build();
        pool.setOnLoadCompleteListener((ignored, id, status) -> {
            if (status == 0) readySamples.add(id);
        });
        for (String name : new String[]{"buttonclick.ogg", "pausebuttonclick.ogg", "Bird_remove.ogg",
                "Bird_add.ogg", "Bird_bounce.ogg", "pandora_box_remove.ogg", "pandora_up.ogg",
                "pandora_alert.ogg", "Bird_vibration.ogg", "item_lighting.ogg", "item_firebomb.ogg",
                "event_alert.ogg", "event_rouletteChange.ogg"}) {
            loadSample(name);
        }
    }

    static void init(Context context, GameStore store) {
        if (instance == null) instance = new Audio(context, store);
    }

    static void shutdown() {
        Audio audio = instance;
        instance = null;
        if (audio == null) return;
        audio.releasePlayer();
        audio.pool.release();
    }

    static void sfx(String name) {
        playEffect(name, 0.75f, 1f);
    }

    static void clearSound(int chain) {
        // Reuse the existing chirp, with one small pitch step per chain.
        playEffect("Bird_remove.ogg", 0.74f, 1f + Math.min(5, Math.max(0, chain - 1)) * 0.045f);
    }

    private static void playEffect(String name, float volume, float rate) {
        dispatch(audio -> {
            Integer sample = audio.samples.get(name);
            if (audio.foreground && audio.store.current().effects() && audio.readySamples.contains(sample)) {
                audio.pool.play(sample, volume, volume, 1, 0, rate);
            }
        });
    }

    static void bgm(String path) {
        dispatch(audio -> audio.selectTrack(path));
    }

    static void setForeground(boolean foreground) {
        dispatch(audio -> {
            audio.foreground = foreground;
            if (foreground) audio.pool.autoResume();
            else audio.pool.autoPause();
            audio.syncPlayback();
        });
    }

    static void setPaused(boolean paused) {
        dispatch(audio -> {
            audio.paused = paused;
            audio.syncPlayback();
        });
    }

    static void settingsChanged() {
        dispatch(Audio::syncPlayback);
    }

    static void haptic(int milliseconds) {
        dispatch(audio -> {
            if (!audio.foreground || !audio.store.current().vibration()) return;
            Vibrator vibrator = (Vibrator) audio.context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) vibrator.vibrate(milliseconds);
        });
    }

    private static void dispatch(Consumer<Audio> action) {
        Audio audio = instance;
        if (audio == null) return;
        if (Looper.myLooper() == audio.owner.getLooper()) {
            action.accept(audio);
        } else {
            audio.owner.post(() -> {
                if (instance == audio) action.accept(audio);
            });
        }
    }

    private static AudioAttributes attributes(int content) {
        return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(content).build();
    }

    private void selectTrack(String path) {
        if (path.equals(track) && player != null) {
            syncPlayback();
            return;
        }
        releasePlayer();
        track = path;
        MediaPlayer candidate = new MediaPlayer();
        player = candidate;
        try {
            candidate.setAudioAttributes(attributes(AudioAttributes.CONTENT_TYPE_MUSIC));
            try (AssetFileDescriptor fd = context.getAssets().openFd(path)) {
                candidate.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            } catch (IOException compressed) {
                candidate.setDataSource(copyToCache(path).getAbsolutePath());
            }
            candidate.setLooping(true);
            candidate.setVolume(0.55f, 0.55f);
            candidate.setOnPreparedListener(ready -> {
                if (player != ready) return;
                prepared = true;
                syncPlayback();
            });
            candidate.setOnErrorListener((failed, what, extra) -> {
                if (player == failed) releasePlayer();
                Log.w(TAG, "BGM playback failed for " + path + " (" + what + ", " + extra + ")");
                return true;
            });
            candidate.prepareAsync();
        } catch (IOException | RuntimeException error) {
            releasePlayer();
            Log.w(TAG, "BGM load failed for " + path, error);
        }
    }

    private void syncPlayback() {
        if (!prepared || player == null) return;
        try {
            boolean shouldPlay = foreground && !paused && store.current().music();
            if (shouldPlay && !player.isPlaying()) player.start();
            if (!shouldPlay && player.isPlaying()) player.pause();
        } catch (IllegalStateException error) {
            releasePlayer();
            Log.w(TAG, "BGM state changed during playback", error);
        }
    }

    private void releasePlayer() {
        if (player != null) player.release();
        player = null;
        prepared = false;
    }

    private void loadSample(String name) {
        String path = "Sounds/SFX/" + name;
        try (AssetFileDescriptor fd = context.getAssets().openFd(path)) {
            samples.put(name, pool.load(fd, 1));
        } catch (IOException compressed) {
            try {
                samples.put(name, pool.load(copyToCache(path).getAbsolutePath(), 1));
            } catch (IOException error) {
                Log.w(TAG, "SFX load failed for " + path, error);
            }
        }
    }

    private File copyToCache(String path) throws IOException {
        File output = new File(context.getCacheDir(), "audio_" + path.replace('/', '_'));
        if (output.isFile() && output.length() > 0) return output;
        File staging = File.createTempFile("audio_", ".tmp", context.getCacheDir());
        try {
            try (InputStream in = context.getAssets().open(path); FileOutputStream out = new FileOutputStream(staging)) {
                byte[] buffer = new byte[8192];
                for (int bytes; (bytes = in.read(buffer)) != -1; ) out.write(buffer, 0, bytes);
            }
            if (!staging.renameTo(output)) throw new IOException("Cannot cache " + path);
            return output;
        } finally {
            staging.delete();
        }
    }
}
