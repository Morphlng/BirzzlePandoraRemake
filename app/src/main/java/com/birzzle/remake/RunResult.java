package com.birzzle.remake;

record RunResult(long id, GameMode mode, int score, int level, int maxCombo, int collected,
                 int coins, int removed, int seconds, boolean won) {}
