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

class LogicalSolverTest {

    private static final String EASY_PUZZLE =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
    private static final String EASY_SOLUTION =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
    private static final String GUESS_ONLY_PUZZLE =
            "800000000003600000070090200050007000000045700000100030001000068008500010090000400";

    @Test
    void solvesLogicallySolvableBoardCompletelyWithOrderedSteps() {
        Board puzzle = new Board(EASY_PUZZLE);

        LogicalSolveResult result = LogicalSolver.solve(puzzle);

        assertThat(result.solved()).isTrue();
        assertThat(result.finalBoard().cells()).isEqualTo(EASY_SOLUTION);
        assertThat(result.steps()).hasSize(81 - puzzle.clueCount());
        for (SolveStep step : result.steps()) {
            assertThat(step.technique()).isEqualTo(Technique.NAKED_SINGLE);
        }
    }

    @Test
    void appliesEliminationStepsAndRestartsFromEasiestDetectorAfterHigherTierStep() {
        Board xWingBoard = Board.empty()
                .withDigit(Units.cellOf(0, 1), 1)
                .withDigit(Units.cellOf(0, 2), 2)
                .withDigit(Units.cellOf(0, 4), 3)
                .withDigit(Units.cellOf(0, 5), 4)
                .withDigit(Units.cellOf(0, 6), 6)
                .withDigit(Units.cellOf(0, 7), 7)
                .withDigit(Units.cellOf(3, 1), 2)
                .withDigit(Units.cellOf(3, 2), 1)
                .withDigit(Units.cellOf(3, 4), 4)
                .withDigit(Units.cellOf(3, 5), 3)
                .withDigit(Units.cellOf(3, 6), 7)
                .withDigit(Units.cellOf(3, 7), 6)
                .withDigit(Units.cellOf(1, 8), 5);
        LogicalSolveResult elimResult = LogicalSolver.solve(xWingBoard);
        assertThat(elimResult.solved()).isFalse();
        assertThat(elimResult.steps()).isNotEmpty();
        assertThat(elimResult.steps().get(0).technique()).isEqualTo(Technique.NAKED_PAIR);
        assertThat(elimResult.steps().get(0).eliminations()).isNotEmpty();

        Board mediumPuzzle = digTierPuzzle(new Board(EASY_SOLUTION), Difficulty.MEDIUM, 7L);
        LogicalSolveResult cappedAtEasy = LogicalSolver.solve(mediumPuzzle, Difficulty.EASY);
        assertThat(cappedAtEasy.solved()).isFalse();

        LogicalSolveResult uncapped = LogicalSolver.solve(mediumPuzzle);
        assertThat(uncapped.solved()).isTrue();
        assertThat(uncapped.finalBoard().cells()).isEqualTo(EASY_SOLUTION);
        int hiddenIdx = -1;
        for (int i = 0; i < uncapped.steps().size(); i++) {
            if (uncapped.steps().get(i).technique() == Technique.HIDDEN_SINGLE) {
                hiddenIdx = i;
                break;
            }
        }
        assertThat(hiddenIdx).isGreaterThanOrEqualTo(0);
        boolean nakedFollowsHidden = false;
        for (int i = hiddenIdx + 1; i < uncapped.steps().size(); i++) {
            if (uncapped.steps().get(i).technique() == Technique.NAKED_SINGLE) {
                nakedFollowsHidden = true;
                break;
            }
        }
        assertThat(nakedFollowsHidden).isTrue();
    }

    @Test
    void returnsSolvedWithZeroStepsForAlreadyCompleteBoard() {
        Board complete = new Board(EASY_SOLUTION);

        LogicalSolveResult result = LogicalSolver.solve(complete);

        assertThat(result.solved()).isTrue();
        assertThat(result.finalBoard()).isEqualTo(complete);
        assertThat(result.steps()).isEmpty();
    }

    @Test
    void haltsUnsolvedWithoutGuessingOnContradictionOrGuessOnlyBoard() {
        Board immediateDeadEnd =
                new Board(EASY_PUZZLE).withDigit(29, 2).withDigit(56, 1).withDigit(74, 4);
        LogicalSolveResult contradictionResult = LogicalSolver.solve(immediateDeadEnd);
        assertThat(contradictionResult.solved()).isFalse();
        assertThat(contradictionResult.finalBoard()).isEqualTo(immediateDeadEnd);
        assertThat(contradictionResult.steps()).isEmpty();

        Board guessOnly = new Board(GUESS_ONLY_PUZZLE);
        assertThat(BacktrackingSolver.analyze(guessOnly).status()).isEqualTo(SolutionStatus.UNIQUE);
        LogicalSolveResult stalledResult = LogicalSolver.solve(guessOnly);
        assertThat(stalledResult.solved()).isFalse();
        assertThat(stalledResult.finalBoard().isSolved()).isFalse();
    }

    @Test
    void respectsOptionalDifficultyCapAndHaltsWhenHigherTierIsRequired() {
        // Complete board passes any cap
        LogicalSolveResult cappedComplete = LogicalSolver.solve(new Board(EASY_SOLUTION), Difficulty.EASY);
        assertThat(cappedComplete.solved()).isTrue();

        // Empty board requires guessing beyond EXPERT and stalls cleanly under cap
        LogicalSolveResult cappedEmpty = LogicalSolver.solve(Board.empty(), Difficulty.MEDIUM);
        assertThat(cappedEmpty.solved()).isFalse();
        assertThat(cappedEmpty.steps()).isEmpty();
    }

    @Test
    void rejectsNullBoard() {
        assertThatThrownBy(() -> LogicalSolver.solve(null)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> LogicalSolver.solve(null, Difficulty.HARD)).isInstanceOf(InvalidBoardException.class);
    }

    private static Board digTierPuzzle(Board solved, Difficulty target, long seed) {
        Random rng = new Random(seed);
        for (int attempt = 0; attempt < 40; attempt++) {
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
