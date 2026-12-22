package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class LockedCandidatesDetector implements TechniqueDetector {

    @Override
    public Difficulty difficulty() {
        return Difficulty.HARD;
    }

    @Override
    public Optional<SolveStep> findNext(Board board, CandidateGrid candidates) {
        SolveStep pointing = findPointing(candidates);
        if (pointing != null) {
            return Optional.of(pointing);
        }
        return Optional.ofNullable(findBoxLineReduction(candidates));
    }

    private static SolveStep findPointing(CandidateGrid candidates) {
        for (int box = 0; box < Units.GRID_SIZE; box++) {
            int[] boxCells = Units.boxCells(box);
            for (int digit = 1; digit <= Units.GRID_SIZE; digit++) {
                int bit = Units.digitMask(digit);
                int rowMask = 0;
                int colMask = 0;
                int count = 0;
                for (int cell : boxCells) {
                    if ((candidates.maskAt(cell) & bit) != 0) {
                        count++;
                        rowMask |= 1 << Units.rowOf(cell);
                        colMask |= 1 << Units.colOf(cell);
                    }
                }
                if (count < 2) {
                    continue;
                }
                if (Integer.bitCount(rowMask) == 1) {
                    int row = Integer.numberOfTrailingZeros(rowMask);
                    List<Elimination> elims = collectOutsideBox(candidates, Units.rowCells(row), box, bit);
                    if (!elims.isEmpty()) {
                        return SolveStep.elimination(Technique.POINTING_PAIR, elims);
                    }
                }
                if (Integer.bitCount(colMask) == 1) {
                    int col = Integer.numberOfTrailingZeros(colMask);
                    List<Elimination> elims = collectOutsideBox(candidates, Units.colCells(col), box, bit);
                    if (!elims.isEmpty()) {
                        return SolveStep.elimination(Technique.POINTING_PAIR, elims);
                    }
                }
            }
        }
        return null;
    }

    private static SolveStep findBoxLineReduction(CandidateGrid candidates) {
        int lineUnitCount = 2 * Units.GRID_SIZE;
        for (int lineIndex = 0; lineIndex < lineUnitCount; lineIndex++) {
            int[] lineCells = Units.unitCells(lineIndex);
            for (int digit = 1; digit <= Units.GRID_SIZE; digit++) {
                int bit = Units.digitMask(digit);
                int boxMask = 0;
                int count = 0;
                for (int cell : lineCells) {
                    if ((candidates.maskAt(cell) & bit) != 0) {
                        count++;
                        boxMask |= 1 << Units.boxOf(cell);
                    }
                }
                if (count >= 2 && Integer.bitCount(boxMask) == 1) {
                    int box = Integer.numberOfTrailingZeros(boxMask);
                    List<Elimination> elims = collectOutsideLine(candidates, Units.boxCells(box), lineIndex, bit);
                    if (!elims.isEmpty()) {
                        return SolveStep.elimination(Technique.BOX_LINE_REDUCTION, elims);
                    }
                }
            }
        }
        return null;
    }

    private static List<Elimination> collectOutsideBox(
            CandidateGrid candidates, int[] lineCells, int excludedBox, int bit) {
        List<Elimination> elims = new ArrayList<>();
        for (int cell : lineCells) {
            if (Units.boxOf(cell) != excludedBox && (candidates.maskAt(cell) & bit) != 0) {
                elims.add(new Elimination(cell, bit));
            }
        }
        return elims;
    }

    private static List<Elimination> collectOutsideLine(
            CandidateGrid candidates, int[] boxCells, int lineIndex, int bit) {
        boolean isRow = lineIndex < Units.GRID_SIZE;
        int targetCoord = isRow ? lineIndex : lineIndex - Units.GRID_SIZE;
        List<Elimination> elims = new ArrayList<>();
        for (int cell : boxCells) {
            int coord = isRow ? Units.rowOf(cell) : Units.colOf(cell);
            if (coord != targetCoord && (candidates.maskAt(cell) & bit) != 0) {
                elims.add(new Elimination(cell, bit));
            }
        }
        return elims;
    }
}
