package com.birzzle.remake;

import java.util.List;

/** Visual timelines only. Scores, level changes and board occupancy belong to the scene. */
final class ClassicMotion {
    static final float EXIT_SECONDS = 0.82f;
    static final float ENTRY_SECONDS = 1.32f;
    private static final float TITLE_DURATION = 3.45f;
    private static final float COUNT_DURATION = 0.75f;
    private static final int MAX_LABELS = 3;
    private final int[] counts = new int[MAX_LABELS];
    private final float[] centers = new float[MAX_LABELS];
    private final float[] tops = new float[MAX_LABELS];
    private int labels;
    private final float[] ages = new float[MAX_LABELS];
    private float titleAge = TITLE_DURATION;
    private String level;
    private float fill;
    private float previousFill;
    private float fillTime;
    private float targetFill;

    private final Region[] levelDigits = new Region[10];
    private final Region[] countDigits = new Region[10];
    private Region banner, levelWord, startWord, birdsWord;
    private int scoreFrom, scoreTo;
    private float scoreTime, scoreDuration;

    void bind(Assets assets, String stage, String numbers) {
        banner = assets.get(stage, "stage_level_bg@2x.png");
        levelWord = assets.get(stage, "stage_level_level@2x.png");
        startWord = assets.get(stage, "stage_level_start@2x.png");
        birdsWord = assets.get(stage, "stage_birds_birds@2x.png");
        for (int digit = 0; digit < 10; digit++) {
            levelDigits[digit] = assets.get(numbers, "stage_level_" + digit + "@2x.png");
            countDigits[digit] = assets.get(numbers, "stage_birds_" + digit + "@2x.png");
        }
    }

    void reset(float value, int score) {
        scoreFrom = scoreTo = score;
        scoreDuration = scoreTime = 0;
        fill = previousFill = targetFill = value;
        titleAge = TITLE_DURATION;
        labels = 0;
    }

    // The panel leaves first. The score and pause button stay fixed over the meadow.
    static float boardOffset(float exiting, float entering) {
        if (exiting > 0) return 960 * Math.min(1, exiting / EXIT_SECONDS);
        return 900 * Math.min(1, entering / 0.84f);
    }

    void level(String number) {
        level = number;
        titleAge = 0;
    }

    float progress() { return fill; }

    void update(float dt, float progress) {
        titleAge = Math.min(TITLE_DURATION, titleAge + dt);
        scoreTime += dt;
        for (int i = 0; i < labels; i++) ages[i] += dt;
        if (labels > 0 && ages[labels - 1] >= COUNT_DURATION) labels = 0;
        if (progress != targetFill) {
            previousFill = progress < targetFill ? 0 : fill;
            targetFill = progress;
            fillTime = 0;
        }
        fillTime = Math.min(1, fillTime + dt / 0.18f);
        float ease = 1 - (1 - fillTime) * (1 - fillTime);
        fill = previousFill + (targetFill - previousFill) * ease;
    }

    void rollScore(int score) {
        scoreFrom = displayedScore();
        scoreTo = score;
        scoreTime = 0;
        scoreDuration = Math.min(1.3f, 0.15f + (score - scoreFrom) / 1500f);
    }

    int displayedScore() {
        if (scoreTime >= scoreDuration) return scoreTo;
        return scoreFrom + Math.round((scoreTo - scoreFrom) * (scoreTime / scoreDuration));
    }

    void resumeCount(float remaining) {
        for (int i = 0; i < labels; i++) ages[i] = ClassicRules.MATCH_SECONDS - remaining;
    }

    void cancelCounts() { labels = 0; }

    void count(List<List<BoardRules.Cell>> groups, float left, float bottom, float cell) {
        labels = 0;
        for (var group : groups) addCount(group, left, bottom, cell);
    }

    void addCount(List<BoardRules.Cell> group, float left, float bottom, float cell) {
        if (group.size() < 4 || labels >= MAX_LABELS) return;
        float x = 0;
        int row = ClassicRules.HEIGHT;
        for (BoardRules.Cell pos : group) {
            x += pos.x() + 0.5f;
            row = Math.min(row, pos.y());
        }
        float margin = group.size() < 10 ? 156 : 184;
        float center = Math.max(margin, Math.min(640 - margin, left + cell * x / group.size()));
        float top = Math.max(300, bottom - cell * (ClassicRules.HEIGHT - row) - 28);
        counts[labels] = group.size();
        centers[labels] = center;
        tops[labels] = placeCount(center, top, margin);
        ages[labels++] = 0;
    }

    private float placeCount(float center, float top, float margin) {
        float step = top < 500 ? 100 : -100;
        for (int pass = 0; pass < labels; pass++) {
            float previous = top;
            for (int j = 0; j < labels; j++) {
                if (Math.abs(center - centers[j]) < margin + (counts[j] < 10 ? 156 : 184)
                        && Math.abs(top - tops[j]) < 96) {
                    float direction = top > tops[j] && tops[j] < 755 ? 100 : step;
                    top = tops[j] + direction;
                }
            }
            if (top == previous) break;
        }
        return top;
    }

    void draw(Gfx g, boolean dragging) {
        if (titleAge < TITLE_DURATION) {
            float enter = Math.min(1, titleAge / 0.48f);
            float exit = Math.max(0, (titleAge - 3.05f) / 0.40f);
            float u = enter - 1;
            float y = 480 + 550 * (2.6f * u * u * u + 1.6f * u * u) - 550 * exit * exit;
            float flip = Math.min(1, Math.abs(titleAge - 2.55f) / 0.11f);
            g.drawCentered(banner, 320, y, 1, 1);
            if (titleAge < 2.55f) {
                float scale = Math.min(0.9f, 330f / (197 + level.length() * 42));
                float x = 320 - (197 + level.length() * 42) * scale / 2;
                g.drawCentered2(levelWord, x + 98 * scale, y, scale, scale * flip, 1);
                for (int i = 0; i < level.length(); i++) {
                    g.drawCentered2(levelDigits[level.charAt(i) - '0'], x + (218 + i * 42) * scale,
                            y, scale, scale * flip, 1);
                }
            } else {
                g.drawCentered2(startWord, 320, y, 0.9f, 0.9f * flip, 1);
            }
        }
        if (labels == 0) return;
        for (int i = 0; i < labels; i++) {
            float countAge = ages[i];
            float in = Math.min(1, countAge / 0.14f);
            float out = Math.max(0, (countAge - 0.59f) / (COUNT_DURATION - 0.59f));
            float alpha = in * (1 - out) * (dragging ? 0.55f : 1);
            float scale = (0.68f + 0.32f * in + 0.08f * (float) Math.sin(in * Math.PI))
                    * (labels > 1 ? 0.86f : 1f);
            int n = counts[i];
            float x = centers[i] - (n < 10 ? 104 : 68) * scale;
            float y = tops[i] - 30 * countAge;
            if (n >= 10) g.drawCentered(countDigits[n / 10], x - 72 * scale, y, scale, alpha);
            g.drawCentered(countDigits[n % 10], x, y, scale, alpha);
            g.drawCentered2(birdsWord, x + 142 * scale, y + 22 * scale, scale, 0.7f * scale, alpha);
        }
    }
}
