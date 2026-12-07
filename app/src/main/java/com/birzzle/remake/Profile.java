package com.birzzle.remake;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

record Profile(long settledId, long balance, boolean music, boolean effects, boolean vibration,
               int ownedThemes, int theme, Map<GameMode, List<Integer>> rankings) {
    static final int THEME_COUNT = 3;
    static final int RANK_LIMIT = 10;

    List<Integer> scores(GameMode mode) {
        return rankings.getOrDefault(mode, Collections.emptyList());
    }

    Profile settle(RunResult result) {
        if (result.id() <= settledId) return this;
        var updated = new EnumMap<GameMode, List<Integer>>(GameMode.class);
        updated.putAll(rankings);
        var scores = new ArrayList<>(scores(result.mode()));
        scores.add(result.score());
        scores.sort(Comparator.reverseOrder());
        updated.put(result.mode(), Collections.unmodifiableList(
                new ArrayList<>(scores.subList(0, Math.min(RANK_LIMIT, scores.size())))));
        return new Profile(result.id(), balance + result.coins(), music, effects, vibration, ownedThemes,
                theme, Collections.unmodifiableMap(updated));
    }

    Profile audio(boolean toggleMusic) {
        return new Profile(settledId, balance, toggleMusic ? !music : music,
                toggleMusic ? effects : !effects, vibration, ownedThemes, theme, rankings);
    }

    Profile sound(boolean on) {
        return new Profile(settledId, balance, on, on, vibration, ownedThemes, theme, rankings);
    }

    Profile vibration(boolean on) {
        return new Profile(settledId, balance, music, effects, on, ownedThemes, theme, rankings);
    }

    boolean sound() {
        return music && effects;
    }

}
