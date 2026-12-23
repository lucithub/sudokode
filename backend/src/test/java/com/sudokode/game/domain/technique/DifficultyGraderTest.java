package com.sudokode.game.domain.technique;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.InvalidBoardException;
import com.sudokode.game.domain.Units;
import com.sudokode.game.domain.solver.BacktrackingSolver;
import com.sudokode.game.domain.solver.SolutionStatus;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DifficultyGraderTest {

    private static final String EASY_PUZZLE =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
    private static final String EASY_SOLUTION =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
    private static final String GUESS_ONLY_PUZZLE =
            "800000000003600000070090200050007000000045700000100030001000068008500010090000400";

    @Test
    void gradesCompleteBoardWithZeroStepsAsEasy() {
        GradeResult result = DifficultyGrader.grade(new Board(EASY_SOLUTION));

        assertThat(result.solved()).isTrue();
        assertThat(result.difficulty()).contains(Difficulty.EASY);
        assertThat(result.maxTechnique()).isEmpty();
        assertThat(result.stepCounts()).isEmpty();
        assertThat(result.steps()).isEmpty();
    }

    @Test
    void gradesSolvedPuzzleByPeakTechniqueAndCountsSteps() {
        GradeResult result = DifficultyGrader.grade(new Board(EASY_PUZZLE));

        assertThat(result.solved()).isTrue();
        assertThat(result.difficulty()).contains(Difficulty.EASY);
        assertThat(result.maxTechnique()).contains(Technique.NAKED_SINGLE);
        assertThat(result.stepCounts()).containsEntry(Technique.NAKED_SINGLE, 51);
        assertThat(result.steps()).hasSize(51);

        Board hardPuzzle = digTierPuzzle(new Board(EASY_SOLUTION), Difficulty.HARD, 11L);
        GradeResult hardResult = DifficultyGrader.grade(hardPuzzle);
        assertThat(hardResult.solved()).isTrue();
        assertThat(hardResult.difficulty()).contains(Difficulty.HARD);
        assertThat(hardResult.maxTechnique()).isPresent();
        assertThat(hardResult.maxTechnique().get().difficulty()).isEqualTo(Difficulty.HARD);
        int totalCounted = 0;
        for (int count : hardResult.stepCounts().values()) {
            totalCounted += count;
        }
        assertThat(totalCounted).isEqualTo(hardResult.steps().size());
    }

    @Test
    void marksUniqueStalledBoardAsUngraded() {
        Board guessOnly = new Board(GUESS_ONLY_PUZZLE);
        assertThat(BacktrackingSolver.analyze(guessOnly).status()).isEqualTo(SolutionStatus.UNIQUE);

        GradeResult result = DifficultyGrader.grade(guessOnly);

        assertThat(result.solved()).isFalse();
        assertThat(result.difficulty()).isEmpty();
        assertThat(result.maxTechnique()).isEmpty();
    }

    @Test
    void rejectsNullBoard() {
        assertThatThrownBy(() -> DifficultyGrader.grade(null)).isInstanceOf(InvalidBoardException.class);
    }

    private static Board digTierPuzzle(Board solved, Difficulty target, long seed) {
        Random rng = new Random(seed);
        for (int attempt = 0; attempt < 60; attempt++) {
            int[] order = new int[Units.CELL_COUNT];
            for (int i = 0; i < Units.CELL_COUNT; i++) {
                order[i] = i;
            }
            for (int i = order.length - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                int tmp = order[i];
                order[i] = order[j];
                order[j] = tmp;
            }
            Board current = solved;
            for (int cell : order) {
                Board candidate = current.withDigit(cell, 0);
                if (BacktrackingSolver.analyze(candidate).status() == SolutionStatus.UNIQUE
                        && LogicalSolver.solve(candidate, target).solved()) {
                    current = candidate;
                }
            }
            if (DifficultyGrader.grade(current).difficulty().equals(java.util.Optional.of(target))) {
                return current;
            }
        }
        throw new AssertionError("No puzzle found for target " + target);
    }
}
