package com.sudokode.game.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DifficultyTest {

    @Test
    void difficultiesEscalateStrictlyInParTimeAndBaseRankPoints() {
        assertThat(Difficulty.EASY.parTimeSeconds()).isLessThan(Difficulty.MEDIUM.parTimeSeconds());
        assertThat(Difficulty.MEDIUM.parTimeSeconds()).isLessThan(Difficulty.HARD.parTimeSeconds());
        assertThat(Difficulty.HARD.parTimeSeconds()).isLessThan(Difficulty.EXPERT.parTimeSeconds());

        assertThat(Difficulty.EASY.baseRankPoints()).isLessThan(Difficulty.MEDIUM.baseRankPoints());
        assertThat(Difficulty.MEDIUM.baseRankPoints()).isLessThan(Difficulty.HARD.baseRankPoints());
        assertThat(Difficulty.HARD.baseRankPoints()).isLessThan(Difficulty.EXPERT.baseRankPoints());
    }

    @Test
    void everyDifficultyDeclaresLogicalTechniqueLabel() {
        for (Difficulty difficulty : Difficulty.values()) {
            assertThat(difficulty.maxTechniqueLabel()).isNotBlank();
        }
    }
}
