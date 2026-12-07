package com.birzzle.remake;

enum GameMode {
    CLASSIC("Classic", 9, 0),
    PANDORA("Pandora", 6, 120),
    FROST("Frost Waves", 6, 90),
    CANOPY("Canopy", 6, 90);

    final String title;
    final int rows;
    final int seconds;

    GameMode(String title, int rows, int seconds) {
        this.title = title;
        this.rows = rows;
        this.seconds = seconds;
    }
}
