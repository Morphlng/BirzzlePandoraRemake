package com.birzzle.remake;

import java.util.List;

/** Visual timelines only. Scores, level changes and board occupancy belong to the scene. */
final class ClassicMotion {
    private static final float TITLE_DURATION = 2.55f;
    private static final float COUNT_DURATION = 0.83f;
    private static final int MAX_LABELS = 3;
    private final int[] counts = new int[MAX_LABELS];
    private final float[] centers = new float[MAX_LABELS];
    private final float[] tops = new float[MAX_LABELS];
    private int labels;
    private float countAge;
    private float titleAge = TITLE_DURATION;
    private String level;
    private float fill;
    private float previousFill;
    private float fillTime;
    private float targetFill;

    void reset(float value) {
        fill = previousFill = targetFill = value;
        titleAge = TITLE_DURATION;
        labels = 0;
    }

    void level(String number) {
        level = number;
        titleAge = 0;
    }

    float progress() { return fill; }

    void update(float dt, float progress) {
        titleAge = Math.min(TITLE_DURATION, titleAge + dt);
        countAge += dt;
        if (countAge >= COUNT_DURATION) labels = 0;
        if (progress != targetFill) {
            previousFill = progress < targetFill ? 0 : fill;
            targetFill = progress;
            fillTime = 0;
        }
        fillTime = Math.min(1, fillTime + dt / 0.18f);
        float ease = 1 - (1 - fillTime) * (1 - fillTime);
        fill = previousFill + (targetFill - previousFill) * ease;
    }

    void cancelCounts() { labels = 0; }

    void count(List<List<BoardRules.Cell>> groups, float left, float bottom, float cell) {
        labels = 0;
        countAge = 0;
        for (List<BoardRules.Cell> group : groups) {
            if (group.size() < 4) continue;
            float x = 0;
            int row = ClassicRules.HEIGHT;
            for (BoardRules.Cell pos : group) {
                x += pos.x() + 0.5f;
                row = Math.min(row, pos.y());
            }
            float margin = group.size() < 10 ? 156 : 184;
            float center = Math.max(margin, Math.min(640 - margin, left + cell * x / group.size()));
            float top = Math.max(300, bottom - cell * (ClassicRules.HEIGHT - row) - 28);
            // Stack nearby counts once, leaving room for the largest frame of the pop.
            counts[labels] = group.size();
            centers[labels] = center;
            tops[labels] = placeCount(center, top, margin);
            if (++labels == MAX_LABELS) break;
        }
    }

    private float placeCount(float center, float top, float margin) {
        float step = top < 500 ? 100 : -100;
        for (int pass = 0; pass < labels; pass++) {
            float previous = top;
            for (int j = 0; j < labels; j++) {
                if (Math.abs(center - centers[j]) < margin + (counts[j] < 10 ? 156 : 184)
                        && Math.abs(top - tops[j]) < 96) top = tops[j] + step;
            }
            if (top == previous) break;
        }
        return top;
    }

    void draw(Gfx g, Ui ui, boolean dragging) {
        if (titleAge < TITLE_DURATION && !dragging) {
            float enter = Math.min(1f, titleAge / 0.42f);
            float exit = Math.max(0f, (titleAge - 2.25f) / 0.30f);
            float u = enter - 1;
            float y = 376 + 430 * (2.6f * u * u * u + 1.6f * u * u) - 455 * exit * exit;
            // The two faces turn over at the same center.
            float flip = Math.min(1, Math.abs(titleAge - 1.75f) / 0.13f);
            ui.rounded(g, 124, y - 41, 392, 93, 34, 0x672e17);
            ui.rounded(g, 124, y - 46, 392, 91, 34, 0xffcd55);
            ui.rounded(g, 132, y - 38, 376, 75, 27, 0x154644);
            if (titleAge < 1.75f) ui.title(g, level, y, flip);
            else ui.title(g, null, y, flip);
        }
        if (labels == 0) return;
        float in = Math.min(1, countAge / 0.14f);
        float out = Math.max(0, (countAge - 0.59f) / (COUNT_DURATION - 0.59f));
        float alpha = in * (1 - out) * (dragging ? 0.55f : 1);
        float scale = (0.68f + 0.32f * in + 0.08f * (float) Math.sin(in * Math.PI))
                * (labels > 1 ? 1.30f : 1.40f);
        for (int i = 0; i < labels; i++) {
            ui.birdCount(g, counts[i], centers[i], tops[i] - 30 * countAge, scale, alpha);
        }
    }
}
