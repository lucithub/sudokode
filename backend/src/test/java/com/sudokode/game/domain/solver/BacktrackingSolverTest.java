package com.sudokode.game.domain.solver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.InvalidBoardException;
import com.sudokode.game.domain.Units;
import org.junit.jupiter.api.Test;

class BacktrackingSolverTest {

    private static final String UNIQUE_PUZZLE =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
    private static final String UNIQUE_SOLUTION =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
    private static final String TWO_ROW_CLEARED_MULTI_SOLUTION =
            "000000000000000000789123456231564897564897231897231564312645978645978312978312645";

    @Test
    void solvesUniquePuzzleAndPreservesAllOriginalClues() {
        Board puzzle = new Board(UNIQUE_PUZZLE);

        UniquenessResult result = BacktrackingSolver.analyze(puzzle);

        assertThat(result.status()).isEqualTo(SolutionStatus.UNIQUE);
        assertThat(result.solution()).isPresent();
        Board solved = result.solution().get();
        assertThat(solved.isSolved()).isTrue();
        assertThat(solved.cells()).isEqualTo(UNIQUE_SOLUTION);

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            int clue = puzzle.digitAt(cell);
            if (clue != 0) {
                assertThat(solved.digitAt(cell)).isEqualTo(clue);
            }
        }
    }

    @Test
    void classifiesAlreadySolvedBoardAsUnique() {
        Board solved = new Board(UNIQUE_SOLUTION);

        UniquenessResult result = BacktrackingSolver.analyze(solved);

        assertThat(result.status()).isEqualTo(SolutionStatus.UNIQUE);
        assertThat(result.solution()).contains(solved);
    }

    @Test
    void classifiesImmediateDeadEndAndBacktrackingDeadEndAsNone() {
        // Cell 2 only allows {1,2,4}; placing them in non-conflicting col-2 cells leaves 0 candidates at cell 2
        Board immediateDeadEnd =
                new Board(UNIQUE_PUZZLE).withDigit(29, 2).withDigit(56, 1).withDigit(74, 4);
        UniquenessResult immediateResult = BacktrackingSolver.analyze(immediateDeadEnd);
        assertThat(immediateResult.status()).isEqualTo(SolutionStatus.NONE);
        assertThat(immediateResult.solution()).isEmpty();

        // Unique solution requires cell 2 == 4; forcing cell 2 == 2 keeps all cells with >=1 candidate initially
        Board deepDeadEnd = new Board(UNIQUE_PUZZLE).withDigit(2, 2);
        UniquenessResult deepResult = BacktrackingSolver.analyze(deepDeadEnd);
        assertThat(deepResult.status()).isEqualTo(SolutionStatus.NONE);
        assertThat(deepResult.solution()).isEmpty();
    }

    @Test
    void classifiesEmptyAndUnderconstrainedBoardsAsMultipleWithoutFullEnumeration() {
        UniquenessResult emptyResult = BacktrackingSolver.analyze(Board.empty());
        assertThat(emptyResult.status()).isEqualTo(SolutionStatus.MULTIPLE);
        assertThat(emptyResult.solution()).isEmpty();

        UniquenessResult multiResult = BacktrackingSolver.analyze(new Board(TWO_ROW_CLEARED_MULTI_SOLUTION));
        assertThat(multiResult.status()).isEqualTo(SolutionStatus.MULTIPLE);
        assertThat(multiResult.solution()).isEmpty();
    }

    @Test
    void rejectsNullBoard() {
        assertThatThrownBy(() -> BacktrackingSolver.analyze(null)).isInstanceOf(InvalidBoardException.class);
    }
}
