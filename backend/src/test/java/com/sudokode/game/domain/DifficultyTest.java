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

    @Test
    void preservesCalibrationBaselinesLabelsAndRankPoints() {
        assertThat(Difficulty.EASY.parTimeSeconds()).isEqualTo(180);
        assertThat(Difficulty.EASY.baseRankPoints()).isEqualTo(15);
        assertThat(Difficulty.EASY.maxTechniqueLabel()).isEqualTo("Naked Singles");

        assertThat(Difficulty.MEDIUM.parTimeSeconds()).isEqualTo(360);
        assertThat(Difficulty.MEDIUM.baseRankPoints()).isEqualTo(25);
        assertThat(Difficulty.MEDIUM.maxTechniqueLabel()).isEqualTo("Hidden Singles");

        assertThat(Difficulty.HARD.parTimeSeconds()).isEqualTo(600);
        assertThat(Difficulty.HARD.baseRankPoints()).isEqualTo(40);
        assertThat(Difficulty.HARD.maxTechniqueLabel()).isEqualTo("Pairs & Box-Line");

        assertThat(Difficulty.EXPERT.parTimeSeconds()).isEqualTo(900);
        assertThat(Difficulty.EXPERT.baseRankPoints()).isEqualTo(60);
        assertThat(Difficulty.EXPERT.maxTechniqueLabel()).isEqualTo("Triples & X-Wing");
    }
}
