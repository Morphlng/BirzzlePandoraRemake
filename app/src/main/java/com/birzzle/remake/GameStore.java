package com.birzzle.remake;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;

final class GameStore {
    private static GameStore instance;
    private final SharedPreferences preferences;
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final AtomicLong runIds;
    private volatile Profile profile;

    static synchronized GameStore open(Context context) {
        if (instance == null) instance = new GameStore(context.getApplicationContext());
        return instance;
    }

    private GameStore(Context context) {
        preferences = context.getSharedPreferences("birzzle_profile", Context.MODE_PRIVATE);
        var rankings = new EnumMap<GameMode, List<Integer>>(GameMode.class);
        for (GameMode mode : GameMode.values()) {
            var scores = new ArrayList<Integer>();
            for (String number : preferences.getString("scores_" + mode.name(), "").split(",")) {
                if (!number.isEmpty()) scores.add(Integer.parseInt(number));
            }
            rankings.put(mode, Collections.unmodifiableList(scores));
        }
        long settled = preferences.getLong("settled_run", 0);
        profile = new Profile(settled, preferences.getLong("coins", 0), preferences.getBoolean("music", true),
                preferences.getBoolean("effects", true), preferences.getBoolean("vibration", true),
                preferences.getInt("themes", 1), preferences.getInt("theme", 0),
                Collections.unmodifiableMap(rankings));
        runIds = new AtomicLong(settled);
    }

    long nextRun() { return runIds.incrementAndGet(); }
    Profile current() { return profile; }

    CompletableFuture<Boolean> settle(RunResult result) { return submit(old -> old.settle(result)); }
    CompletableFuture<Boolean> toggleSound() { return submit(old -> old.sound(!old.sound())); }
    CompletableFuture<Boolean> toggleVibration() { return submit(old -> old.vibration(!old.vibration())); }

    private CompletableFuture<Boolean> submit(UnaryOperator<Profile> update) {
        return CompletableFuture.supplyAsync(() -> {
            Profile before = profile;
            Profile after = update.apply(before);
            if (before == after) return true;
            var edit = preferences.edit().putInt("version", 1)
                    .putLong("settled_run", after.settledId()).putLong("coins", after.balance())
                    .putBoolean("music", after.music()).putBoolean("effects", after.effects())
                    .putBoolean("vibration", after.vibration())
                    .putInt("themes", after.ownedThemes()).putInt("theme", after.theme());
            for (GameMode mode : GameMode.values()) {
                var scores = new StringBuilder();
                for (int score : after.scores(mode)) {
                    if (scores.length() > 0) scores.append(',');
                    scores.append(score);
                }
                edit.putString("scores_" + mode.name(), scores.toString());
            }
            if (!edit.commit()) return false;
            profile = after;
            return true;
        }, writer).exceptionally(error -> false);
    }
}
