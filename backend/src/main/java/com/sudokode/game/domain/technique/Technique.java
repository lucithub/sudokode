package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Difficulty;

public enum Technique {
    NAKED_SINGLE(Difficulty.EASY),
    HIDDEN_SINGLE(Difficulty.MEDIUM),
    POINTING_PAIR(Difficulty.HARD),
    BOX_LINE_REDUCTION(Difficulty.HARD),
    NAKED_PAIR(Difficulty.HARD),
    HIDDEN_PAIR(Difficulty.HARD),
    NAKED_TRIPLE(Difficulty.EXPERT),
    HIDDEN_TRIPLE(Difficulty.EXPERT),
    X_WING(Difficulty.EXPERT);

    private final Difficulty difficulty;

    Technique(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public Difficulty difficulty() {
        return difficulty;
    }
}
