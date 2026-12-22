package com.sudokode.game.domain.technique;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import com.sudokode.game.domain.solver.BacktrackingSolver;
import com.sudokode.game.domain.solver.SolutionStatus;
import com.sudokode.game.domain.solver.UniquenessResult;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class TechniqueDetectorsTest {

    private static final String SOLVED_GRID =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";

    @Test
    void techniqueEnumMapsEachTechniqueToExpectedDifficulty() {
        assertThat(Technique.NAKED_SINGLE.difficulty()).isEqualTo(Difficulty.EASY);
        assertThat(Technique.HIDDEN_SINGLE.difficulty()).isEqualTo(Difficulty.MEDIUM);
        assertThat(Technique.POINTING_PAIR.difficulty()).isEqualTo(Difficulty.HARD);
        assertThat(Technique.BOX_LINE_REDUCTION.difficulty()).isEqualTo(Difficulty.HARD);
        assertThat(Technique.NAKED_PAIR.difficulty()).isEqualTo(Difficulty.HARD);
        assertThat(Technique.HIDDEN_PAIR.difficulty()).isEqualTo(Difficulty.HARD);
        assertThat(Technique.NAKED_TRIPLE.difficulty()).isEqualTo(Difficulty.EXPERT);
        assertThat(Technique.HIDDEN_TRIPLE.difficulty()).isEqualTo(Difficulty.EXPERT);
        assertThat(Technique.X_WING.difficulty()).isEqualTo(Difficulty.EXPERT);
    }

    @Test
    void nakedSingleDetectorMatchesSingleCandidateAndSkipsMultiCandidateBoard() {
        NakedSingleDetector detector = new NakedSingleDetector();
        assertThat(detector.difficulty()).isEqualTo(Difficulty.EASY);

        Board oneEmpty = new Board(SOLVED_GRID).withDigit(0, 0);
        Optional<SolveStep> match = detector.findNext(oneEmpty, new CandidateGrid(oneEmpty));
        assertThat(match).isPresent();
        assertThat(match.get().technique()).isEqualTo(Technique.NAKED_SINGLE);
        assertThat(match.get().placedCell()).isEqualTo(0);
        assertThat(match.get().placedDigit()).isEqualTo(5);
        assertThat(match.get().eliminations()).isEmpty();

        Board empty = Board.empty();
        CandidateGrid emptyGrid = new CandidateGrid(empty);
        assertThat(detector.findNext(empty, emptyGrid)).isEmpty();
    }

    @Test
    void hiddenSingleDetectorMatchesRowColumnAndBoxOrientationsAndSkipsAbsentPattern() {
        HiddenSingleDetector detector = new HiddenSingleDetector();
        assertThat(detector.difficulty()).isEqualTo(Difficulty.MEDIUM);

        // Row orientation: digit 5 placed in cols 1..8 across rows 1..8 forces (0,0)=5 in row 0
        Board rowBoard = Board.empty()
                .withDigit(Units.cellOf(3, 1), 5)
                .withDigit(Units.cellOf(8, 2), 5)
                .withDigit(Units.cellOf(6, 3), 5)
                .withDigit(Units.cellOf(4, 4), 5)
                .withDigit(Units.cellOf(1, 5), 5)
                .withDigit(Units.cellOf(2, 6), 5)
                .withDigit(Units.cellOf(5, 7), 5)
                .withDigit(Units.cellOf(7, 8), 5);
        Optional<SolveStep> rowStep = detector.findNext(rowBoard, new CandidateGrid(rowBoard));
        assertThat(rowStep).isPresent();
        assertThat(rowStep.get().technique()).isEqualTo(Technique.HIDDEN_SINGLE);
        assertThat(rowStep.get().placedCell()).isEqualTo(0);
        assertThat(rowStep.get().placedDigit()).isEqualTo(5);

        // Column orientation: col 0 has only (3,0),(6,0),(8,0) empty; 5 at (7,2) blocks box 6
        Board colBoard = Board.empty()
                .withDigit(Units.cellOf(0, 0), 1)
                .withDigit(Units.cellOf(1, 0), 2)
                .withDigit(Units.cellOf(2, 0), 3)
                .withDigit(Units.cellOf(4, 0), 4)
                .withDigit(Units.cellOf(5, 0), 6)
                .withDigit(Units.cellOf(7, 0), 7)
                .withDigit(Units.cellOf(7, 2), 5);
        Optional<SolveStep> colStep = detector.findNext(colBoard, new CandidateGrid(colBoard));
        assertThat(colStep).isPresent();
        assertThat(colStep.get().technique()).isEqualTo(Technique.HIDDEN_SINGLE);
        assertThat(colStep.get().placedCell()).isEqualTo(Units.cellOf(3, 0));
        assertThat(colStep.get().placedDigit()).isEqualTo(5);

        // Box orientation: box 0 has (0,0),(0,1),(0,2) empty; 5 in cols 1 & 2 forces (0,0)=5 in box 0
        Board boxBoard = Board.empty()
                .withDigit(Units.cellOf(1, 0), 1)
                .withDigit(Units.cellOf(1, 1), 2)
                .withDigit(Units.cellOf(1, 2), 3)
                .withDigit(Units.cellOf(2, 0), 4)
                .withDigit(Units.cellOf(2, 1), 6)
                .withDigit(Units.cellOf(2, 2), 7)
                .withDigit(Units.cellOf(4, 1), 5)
                .withDigit(Units.cellOf(7, 2), 5);
        Optional<SolveStep> boxStep = detector.findNext(boxBoard, new CandidateGrid(boxBoard));
        assertThat(boxStep).isPresent();
        assertThat(boxStep.get().technique()).isEqualTo(Technique.HIDDEN_SINGLE);
        assertThat(boxStep.get().placedCell()).isEqualTo(0);
        assertThat(boxStep.get().placedDigit()).isEqualTo(5);

        Board empty = Board.empty();
        assertThat(detector.findNext(empty, new CandidateGrid(empty))).isEmpty();
    }

    @Test
    void lockedCandidatesDetectorMatchesPointingAndBoxLineInRowAndColAndSkipsAbsentPattern() {
        LockedCandidatesDetector detector = new LockedCandidatesDetector();
        assertThat(detector.difficulty()).isEqualTo(Difficulty.HARD);

        // Pointing row: in box 0, digit 5 only in (0,0),(0,1) -> prune 5 from row 0 outside box 0 (box 2)
        Board pointingRow = Board.empty()
                .withDigit(Units.cellOf(0, 2), 1)
                .withDigit(Units.cellOf(1, 4), 5)
                .withDigit(Units.cellOf(2, 0), 2)
                .withDigit(Units.cellOf(2, 1), 3)
                .withDigit(Units.cellOf(2, 2), 4);
        Optional<SolveStep> pointingRowStep = detector.findNext(pointingRow, new CandidateGrid(pointingRow));
        assertThat(pointingRowStep).isPresent();
        assertThat(pointingRowStep.get().technique()).isEqualTo(Technique.POINTING_PAIR);
        assertEliminatesDigitAtCells(
                pointingRowStep.get(), 5, Units.cellOf(0, 6), Units.cellOf(0, 7), Units.cellOf(0, 8));

        // Pointing col: in box 0, digit 5 only in (0,0),(1,0) -> prune 5 from col 0 outside box 0 (box 6)
        Board pointingCol = Board.empty()
                .withDigit(Units.cellOf(2, 0), 1)
                .withDigit(Units.cellOf(4, 1), 5)
                .withDigit(Units.cellOf(0, 2), 2)
                .withDigit(Units.cellOf(1, 2), 3)
                .withDigit(Units.cellOf(2, 2), 4);
        Optional<SolveStep> pointingColStep = detector.findNext(pointingCol, new CandidateGrid(pointingCol));
        assertThat(pointingColStep).isPresent();
        assertThat(pointingColStep.get().technique()).isEqualTo(Technique.POINTING_PAIR);
        assertEliminatesDigitAtCells(
                pointingColStep.get(), 5, Units.cellOf(6, 0), Units.cellOf(7, 0), Units.cellOf(8, 0));

        // Box-line reduction row: row 0 only has empty cells (0,0),(0,1) in box 0 -> prune 5 from box 0
        Board boxLineRow = Board.empty()
                .withDigit(Units.cellOf(0, 2), 1)
                .withDigit(Units.cellOf(0, 3), 2)
                .withDigit(Units.cellOf(0, 4), 3)
                .withDigit(Units.cellOf(0, 5), 4)
                .withDigit(Units.cellOf(0, 6), 6)
                .withDigit(Units.cellOf(0, 7), 7)
                .withDigit(Units.cellOf(0, 8), 8);
        Optional<SolveStep> boxLineRowStep = detector.findNext(boxLineRow, new CandidateGrid(boxLineRow));
        assertThat(boxLineRowStep).isPresent();
        assertThat(boxLineRowStep.get().technique()).isEqualTo(Technique.BOX_LINE_REDUCTION);
        assertEliminatesDigitAtCells(
                boxLineRowStep.get(),
                5,
                Units.cellOf(1, 0),
                Units.cellOf(1, 1),
                Units.cellOf(1, 2),
                Units.cellOf(2, 0),
                Units.cellOf(2, 1),
                Units.cellOf(2, 2));

        // Box-line reduction col: col 0 only has empty cells (0,0),(1,0) in box 0 -> prune 5 from box 0
        Board boxLineCol = Board.empty()
                .withDigit(Units.cellOf(2, 0), 1)
                .withDigit(Units.cellOf(3, 0), 2)
                .withDigit(Units.cellOf(4, 0), 3)
                .withDigit(Units.cellOf(5, 0), 4)
                .withDigit(Units.cellOf(6, 0), 6)
                .withDigit(Units.cellOf(7, 0), 7)
                .withDigit(Units.cellOf(8, 0), 8);
        Optional<SolveStep> boxLineColStep = detector.findNext(boxLineCol, new CandidateGrid(boxLineCol));
        assertThat(boxLineColStep).isPresent();
        assertThat(boxLineColStep.get().technique()).isEqualTo(Technique.BOX_LINE_REDUCTION);
        assertEliminatesDigitAtCells(
                boxLineColStep.get(),
                5,
                Units.cellOf(0, 1),
                Units.cellOf(0, 2),
                Units.cellOf(1, 1),
                Units.cellOf(1, 2),
                Units.cellOf(2, 1),
                Units.cellOf(2, 2));

        Board empty = Board.empty();
        assertThat(detector.findNext(empty, new CandidateGrid(empty))).isEmpty();
    }

    @Test
    void nakedSubsetDetectorMatchesPairsAndTriplesAcrossOrientationsAndRejectsInvalidSize() {
        assertThatThrownBy(() -> new NakedSubsetDetector(1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NakedSubsetDetector(4)).isInstanceOf(IllegalArgumentException.class);

        NakedSubsetDetector pairDetector = new NakedSubsetDetector(2);
        assertThat(pairDetector.difficulty()).isEqualTo(Difficulty.HARD);

        // Row naked pair {1,2} at (0,0),(0,1) prunes {1,2} from (0,2)
        Board rowPairBoard = Board.empty()
                .withDigit(Units.cellOf(0, 3), 4)
                .withDigit(Units.cellOf(0, 4), 5)
                .withDigit(Units.cellOf(0, 5), 6)
                .withDigit(Units.cellOf(0, 6), 7)
                .withDigit(Units.cellOf(0, 7), 8)
                .withDigit(Units.cellOf(0, 8), 9)
                .withDigit(Units.cellOf(3, 0), 3)
                .withDigit(Units.cellOf(6, 1), 3);
        Optional<SolveStep> rowPair = pairDetector.findNext(rowPairBoard, new CandidateGrid(rowPairBoard));
        assertThat(rowPair).isPresent();
        assertThat(rowPair.get().technique()).isEqualTo(Technique.NAKED_PAIR);
        assertThat(rowPair.get().eliminations())
                .containsExactly(new Elimination(Units.cellOf(0, 2), Units.digitMask(1) | Units.digitMask(2)));

        // Column naked pair {1,2} at (0,0),(1,0) prunes {1,2} from (2,0)
        Board colPairBoard = Board.empty()
                .withDigit(Units.cellOf(3, 0), 4)
                .withDigit(Units.cellOf(4, 0), 5)
                .withDigit(Units.cellOf(5, 0), 6)
                .withDigit(Units.cellOf(6, 0), 7)
                .withDigit(Units.cellOf(7, 0), 8)
                .withDigit(Units.cellOf(8, 0), 9)
                .withDigit(Units.cellOf(0, 3), 3)
                .withDigit(Units.cellOf(1, 6), 3);
        Optional<SolveStep> colPair = pairDetector.findNext(colPairBoard, new CandidateGrid(colPairBoard));
        assertThat(colPair).isPresent();
        assertThat(colPair.get().technique()).isEqualTo(Technique.NAKED_PAIR);
        assertThat(colPair.get().eliminations())
                .containsExactly(new Elimination(Units.cellOf(2, 0), Units.digitMask(1) | Units.digitMask(2)));

        // Box naked pair {1,2} at (0,0),(1,1) prunes {1,2} from (1,0)
        Board boxPairBoard = Board.empty()
                .withDigit(Units.cellOf(0, 1), 4)
                .withDigit(Units.cellOf(0, 2), 5)
                .withDigit(Units.cellOf(1, 2), 6)
                .withDigit(Units.cellOf(2, 0), 7)
                .withDigit(Units.cellOf(2, 1), 8)
                .withDigit(Units.cellOf(2, 2), 9)
                .withDigit(Units.cellOf(0, 3), 3)
                .withDigit(Units.cellOf(3, 1), 3);
        Optional<SolveStep> boxPair = pairDetector.findNext(boxPairBoard, new CandidateGrid(boxPairBoard));
        assertThat(boxPair).isPresent();
        assertThat(boxPair.get().technique()).isEqualTo(Technique.NAKED_PAIR);
        assertThat(boxPair.get().eliminations())
                .containsExactly(new Elimination(Units.cellOf(1, 0), Units.digitMask(1) | Units.digitMask(2)));

        // Naked triple {1,2},{2,3},{1,3} at (0,0),(0,3),(0,6) prunes {1,2,3} from (0,8)
        NakedSubsetDetector tripleDetector = new NakedSubsetDetector(3);
        assertThat(tripleDetector.difficulty()).isEqualTo(Difficulty.EXPERT);
        Board tripleBoard = Board.empty()
                .withDigit(Units.cellOf(0, 1), 5)
                .withDigit(Units.cellOf(0, 2), 6)
                .withDigit(Units.cellOf(0, 4), 7)
                .withDigit(Units.cellOf(0, 5), 8)
                .withDigit(Units.cellOf(0, 7), 9)
                .withDigit(Units.cellOf(3, 0), 4)
                .withDigit(Units.cellOf(6, 0), 3)
                .withDigit(Units.cellOf(4, 3), 4)
                .withDigit(Units.cellOf(7, 3), 1)
                .withDigit(Units.cellOf(5, 6), 4)
                .withDigit(Units.cellOf(8, 6), 2);
        assertThat(pairDetector.findNext(tripleBoard, new CandidateGrid(tripleBoard)))
                .isEmpty();
        Optional<SolveStep> tripleStep = tripleDetector.findNext(tripleBoard, new CandidateGrid(tripleBoard));
        assertThat(tripleStep).isPresent();
        assertThat(tripleStep.get().technique()).isEqualTo(Technique.NAKED_TRIPLE);
        assertThat(tripleStep.get().eliminations())
                .containsExactly(new Elimination(
                        Units.cellOf(0, 8), Units.digitMask(1) | Units.digitMask(2) | Units.digitMask(3)));

        Board empty = Board.empty();
        assertThat(pairDetector.findNext(empty, new CandidateGrid(empty))).isEmpty();
        assertThat(tripleDetector.findNext(empty, new CandidateGrid(empty))).isEmpty();
    }

    @Test
    void hiddenSubsetDetectorMatchesPairsAndTriplesAcrossOrientationsAndRejectsInvalidSize() {
        assertThatThrownBy(() -> new HiddenSubsetDetector(1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new HiddenSubsetDetector(4)).isInstanceOf(IllegalArgumentException.class);

        HiddenSubsetDetector pairDetector = new HiddenSubsetDetector(2);
        assertThat(pairDetector.difficulty()).isEqualTo(Difficulty.HARD);

        // Row hidden pair {8,9} locked to (0,0),(0,1)
        Board rowPairBoard = Board.empty()
                .withDigit(Units.cellOf(1, 3), 8)
                .withDigit(Units.cellOf(2, 6), 8)
                .withDigit(Units.cellOf(3, 2), 8)
                .withDigit(Units.cellOf(4, 4), 8)
                .withDigit(Units.cellOf(5, 7), 8)
                .withDigit(Units.cellOf(6, 5), 8)
                .withDigit(Units.cellOf(7, 8), 8)
                .withDigit(Units.cellOf(1, 6), 9)
                .withDigit(Units.cellOf(2, 3), 9)
                .withDigit(Units.cellOf(3, 4), 9)
                .withDigit(Units.cellOf(4, 7), 9)
                .withDigit(Units.cellOf(5, 2), 9)
                .withDigit(Units.cellOf(6, 8), 9)
                .withDigit(Units.cellOf(8, 5), 9);
        Optional<SolveStep> rowPair = pairDetector.findNext(rowPairBoard, new CandidateGrid(rowPairBoard));
        assertThat(rowPair).isPresent();
        assertThat(rowPair.get().technique()).isEqualTo(Technique.HIDDEN_PAIR);
        int pruneOneThroughSeven = Units.ALL_DIGITS_MASK ^ (Units.digitMask(8) | Units.digitMask(9));
        assertThat(rowPair.get().eliminations())
                .containsExactly(new Elimination(0, pruneOneThroughSeven), new Elimination(1, pruneOneThroughSeven));

        // Column hidden pair {8,9} locked to (0,0),(1,0) via CandidateGrid state
        Board empty = Board.empty();
        CandidateGrid colPairGrid = new CandidateGrid(empty);
        for (int row = 2; row < Units.GRID_SIZE; row++) {
            colPairGrid.eliminate(Units.cellOf(row, 0), 8);
            colPairGrid.eliminate(Units.cellOf(row, 0), 9);
        }
        Optional<SolveStep> colPair = pairDetector.findNext(empty, colPairGrid);
        assertThat(colPair).isPresent();
        assertThat(colPair.get().technique()).isEqualTo(Technique.HIDDEN_PAIR);
        assertThat(colPair.get().eliminations())
                .containsExactly(
                        new Elimination(Units.cellOf(0, 0), pruneOneThroughSeven),
                        new Elimination(Units.cellOf(1, 0), pruneOneThroughSeven));

        // Box hidden pair {8,9} locked to (0,0),(1,1)
        CandidateGrid boxPairGrid = new CandidateGrid(empty);
        for (int cell : Units.boxCells(0)) {
            if (cell != Units.cellOf(0, 0) && cell != Units.cellOf(1, 1)) {
                boxPairGrid.eliminate(cell, 8);
                boxPairGrid.eliminate(cell, 9);
            }
        }
        Optional<SolveStep> boxPair = pairDetector.findNext(empty, boxPairGrid);
        assertThat(boxPair).isPresent();
        assertThat(boxPair.get().technique()).isEqualTo(Technique.HIDDEN_PAIR);
        assertThat(boxPair.get().eliminations())
                .containsExactly(
                        new Elimination(Units.cellOf(0, 0), pruneOneThroughSeven),
                        new Elimination(Units.cellOf(1, 1), pruneOneThroughSeven));

        // Hidden triple {7,8,9} locked to (0,0),(0,1),(0,2)
        HiddenSubsetDetector tripleDetector = new HiddenSubsetDetector(3);
        assertThat(tripleDetector.difficulty()).isEqualTo(Difficulty.EXPERT);
        Board tripleBoard = Board.empty()
                .withDigit(Units.cellOf(1, 3), 7)
                .withDigit(Units.cellOf(2, 6), 7)
                .withDigit(Units.cellOf(3, 4), 7)
                .withDigit(Units.cellOf(4, 7), 7)
                .withDigit(Units.cellOf(6, 5), 7)
                .withDigit(Units.cellOf(7, 8), 7)
                .withDigit(Units.cellOf(5, 1), 7)
                .withDigit(Units.cellOf(1, 6), 8)
                .withDigit(Units.cellOf(2, 3), 8)
                .withDigit(Units.cellOf(3, 5), 8)
                .withDigit(Units.cellOf(4, 8), 8)
                .withDigit(Units.cellOf(6, 4), 8)
                .withDigit(Units.cellOf(7, 7), 8)
                .withDigit(Units.cellOf(8, 2), 8)
                .withDigit(Units.cellOf(1, 7), 9)
                .withDigit(Units.cellOf(2, 4), 9)
                .withDigit(Units.cellOf(4, 3), 9)
                .withDigit(Units.cellOf(5, 6), 9)
                .withDigit(Units.cellOf(7, 5), 9)
                .withDigit(Units.cellOf(8, 8), 9)
                .withDigit(Units.cellOf(3, 0), 9);
        assertThat(pairDetector.findNext(tripleBoard, new CandidateGrid(tripleBoard)))
                .isEmpty();
        Optional<SolveStep> tripleStep = tripleDetector.findNext(tripleBoard, new CandidateGrid(tripleBoard));
        assertThat(tripleStep).isPresent();
        assertThat(tripleStep.get().technique()).isEqualTo(Technique.HIDDEN_TRIPLE);
        int pruneOneThroughSix = Units.ALL_DIGITS_MASK ^ (Units.digitMask(7) | Units.digitMask(8) | Units.digitMask(9));
        assertThat(tripleStep.get().eliminations())
                .containsExactly(
                        new Elimination(0, pruneOneThroughSix),
                        new Elimination(1, pruneOneThroughSix),
                        new Elimination(2, pruneOneThroughSix));

        assertThat(pairDetector.findNext(empty, new CandidateGrid(empty))).isEmpty();
        assertThat(tripleDetector.findNext(empty, new CandidateGrid(empty))).isEmpty();
    }

    @Test
    void xWingDetectorMatchesRowAndColumnOrientationsAndSkipsAbsentPattern() {
        XWingDetector detector = new XWingDetector();
        assertThat(detector.difficulty()).isEqualTo(Difficulty.EXPERT);

        // Row X-Wing for digit 5 on rows {0,3} x cols {0,3}
        Board rowXWing = Board.empty()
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
        Optional<SolveStep> rowStep = detector.findNext(rowXWing, new CandidateGrid(rowXWing));
        assertThat(rowStep).isPresent();
        assertThat(rowStep.get().technique()).isEqualTo(Technique.X_WING);
        assertEliminatesDigitAtCells(
                rowStep.get(),
                5,
                Units.cellOf(2, 0),
                Units.cellOf(2, 3),
                Units.cellOf(4, 0),
                Units.cellOf(4, 3),
                Units.cellOf(5, 0),
                Units.cellOf(5, 3),
                Units.cellOf(6, 0),
                Units.cellOf(6, 3),
                Units.cellOf(7, 0),
                Units.cellOf(7, 3),
                Units.cellOf(8, 0),
                Units.cellOf(8, 3));

        // Column X-Wing for digit 5 on cols {0,3} x rows {0,3}
        Board colXWing = Board.empty()
                .withDigit(Units.cellOf(1, 0), 1)
                .withDigit(Units.cellOf(2, 0), 2)
                .withDigit(Units.cellOf(4, 0), 3)
                .withDigit(Units.cellOf(5, 0), 4)
                .withDigit(Units.cellOf(6, 0), 6)
                .withDigit(Units.cellOf(7, 0), 7)
                .withDigit(Units.cellOf(1, 3), 2)
                .withDigit(Units.cellOf(2, 3), 1)
                .withDigit(Units.cellOf(4, 3), 4)
                .withDigit(Units.cellOf(5, 3), 3)
                .withDigit(Units.cellOf(6, 3), 7)
                .withDigit(Units.cellOf(7, 3), 6)
                .withDigit(Units.cellOf(8, 1), 5);
        Optional<SolveStep> colStep = detector.findNext(colXWing, new CandidateGrid(colXWing));
        assertThat(colStep).isPresent();
        assertThat(colStep.get().technique()).isEqualTo(Technique.X_WING);
        assertEliminatesDigitAtCells(
                colStep.get(),
                5,
                Units.cellOf(0, 2),
                Units.cellOf(3, 2),
                Units.cellOf(0, 4),
                Units.cellOf(3, 4),
                Units.cellOf(0, 5),
                Units.cellOf(3, 5),
                Units.cellOf(0, 6),
                Units.cellOf(3, 6),
                Units.cellOf(0, 7),
                Units.cellOf(3, 7),
                Units.cellOf(0, 8),
                Units.cellOf(3, 8));

        Board empty = Board.empty();
        assertThat(detector.findNext(empty, new CandidateGrid(empty))).isEmpty();
    }

    @Test
    void seededSoundnessPropertyNoDetectorEverEliminatesOrContradictsTrueSolutionDigit() {
        List<TechniqueDetector> detectors = List.of(
                new NakedSingleDetector(),
                new HiddenSingleDetector(),
                new LockedCandidatesDetector(),
                new NakedSubsetDetector(2),
                new HiddenSubsetDetector(2),
                new NakedSubsetDetector(3),
                new HiddenSubsetDetector(3),
                new XWingDetector());
        Board solved = new Board(SOLVED_GRID);
        Random rng = new Random(20261219L);
        int stepsChecked = 0;

        for (int trial = 0; trial < 8; trial++) {
            Board puzzle = digUniquePuzzle(solved, rng);
            UniquenessResult uniqueness = BacktrackingSolver.analyze(puzzle);
            assertThat(uniqueness.status()).isEqualTo(SolutionStatus.UNIQUE);
            Board trueSolution = uniqueness.solution().orElseThrow();

            Board current = puzzle;
            CandidateGrid candidates = new CandidateGrid(current);
            for (int iter = 0; iter < 120 && !current.isSolved(); iter++) {
                boolean anyApplied = false;
                for (TechniqueDetector detector : detectors) {
                    Optional<SolveStep> stepOpt = detector.findNext(current, candidates);
                    if (stepOpt.isEmpty()) {
                        continue;
                    }
                    SolveStep step = stepOpt.get();
                    assertThat(step.technique().difficulty()).isEqualTo(detector.difficulty());
                    if (step.placedCell() >= 0) {
                        assertThat(step.placedDigit()).isEqualTo(trueSolution.digitAt(step.placedCell()));
                    } else {
                        assertThat(step.eliminations()).isNotEmpty();
                        for (Elimination elimination : step.eliminations()) {
                            int solMask = Units.digitMask(trueSolution.digitAt(elimination.cell()));
                            assertThat(elimination.digitMask() & solMask).isZero();
                        }
                    }
                    if (!anyApplied) {
                        if (step.placedCell() >= 0) {
                            current = current.withDigit(step.placedCell(), step.placedDigit());
                            candidates.place(step.placedCell(), step.placedDigit());
                        } else {
                            for (Elimination elimination : step.eliminations()) {
                                candidates.eliminateMask(elimination.cell(), elimination.digitMask());
                            }
                        }
                        anyApplied = true;
                        stepsChecked++;
                    }
                }
                if (!anyApplied) {
                    break;
                }
            }
        }
        assertThat(stepsChecked).isGreaterThan(100);
    }

    @Test
    void noOpDetectionLeavesAllCandidateMasksUnchanged() {
        List<TechniqueDetector> detectors = List.of(
                new NakedSingleDetector(),
                new HiddenSingleDetector(),
                new LockedCandidatesDetector(),
                new NakedSubsetDetector(2),
                new HiddenSubsetDetector(2),
                new NakedSubsetDetector(3),
                new HiddenSubsetDetector(3),
                new XWingDetector());
        Board empty = Board.empty();
        CandidateGrid grid = new CandidateGrid(empty);

        for (TechniqueDetector detector : detectors) {
            assertThat(detector.findNext(empty, grid)).isEmpty();
            for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
                assertThat(grid.maskAt(cell)).isEqualTo(Units.ALL_DIGITS_MASK);
            }
        }
    }

    private static Board digUniquePuzzle(Board solved, Random rng) {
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
            if (BacktrackingSolver.analyze(candidate).status() == SolutionStatus.UNIQUE) {
                current = candidate;
            }
        }
        return current;
    }

    private static void assertEliminatesDigitAtCells(SolveStep step, int digit, int... expectedCells) {
        int expectedMask = Units.digitMask(digit);
        assertThat(step.placedCell()).isEqualTo(-1);
        assertThat(step.placedDigit()).isEqualTo(0);
        assertThat(step.eliminations()).hasSize(expectedCells.length);
        for (int i = 0; i < expectedCells.length; i++) {
            assertThat(step.eliminations().get(i)).isEqualTo(new Elimination(expectedCells[i], expectedMask));
        }
    }
}
