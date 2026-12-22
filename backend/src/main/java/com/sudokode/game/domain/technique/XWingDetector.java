package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class XWingDetector implements TechniqueDetector {

    @Override
    public Difficulty difficulty() {
        return Difficulty.EXPERT;
    }

    @Override
    public Optional<SolveStep> findNext(Board board, CandidateGrid candidates) {
        for (int digit = 1; digit <= Units.GRID_SIZE; digit++) {
            int bit = Units.digitMask(digit);
            SolveStep rowStep = findInOrientation(candidates, bit, true);
            if (rowStep != null) {
                return Optional.of(rowStep);
            }
            SolveStep colStep = findInOrientation(candidates, bit, false);
            if (colStep != null) {
                return Optional.of(colStep);
            }
        }
        return Optional.empty();
    }

    private static SolveStep findInOrientation(CandidateGrid candidates, int bit, boolean byRow) {
        int[] lineMasks = new int[Units.GRID_SIZE];
        for (int primary = 0; primary < Units.GRID_SIZE; primary++) {
            int mask = 0;
            for (int secondary = 0; secondary < Units.GRID_SIZE; secondary++) {
                int cell = byRow ? Units.cellOf(primary, secondary) : Units.cellOf(secondary, primary);
                if ((candidates.maskAt(cell) & bit) != 0) {
                    mask |= 1 << secondary;
                }
            }
            lineMasks[primary] = mask;
        }

        for (int p1 = 0; p1 < Units.GRID_SIZE; p1++) {
            int mask = lineMasks[p1];
            if (Integer.bitCount(mask) != 2) {
                continue;
            }
            for (int p2 = p1 + 1; p2 < Units.GRID_SIZE; p2++) {
                if (lineMasks[p2] != mask) {
                    continue;
                }
                int s1 = Integer.numberOfTrailingZeros(mask);
                int s2 = Integer.numberOfTrailingZeros(mask ^ (1 << s1));
                List<Elimination> eliminations = new ArrayList<>();
                for (int p = 0; p < Units.GRID_SIZE; p++) {
                    if (p == p1 || p == p2) {
                        continue;
                    }
                    addIfPresent(candidates, byRow ? Units.cellOf(p, s1) : Units.cellOf(s1, p), bit, eliminations);
                    addIfPresent(candidates, byRow ? Units.cellOf(p, s2) : Units.cellOf(s2, p), bit, eliminations);
                }
                if (!eliminations.isEmpty()) {
                    return SolveStep.elimination(Technique.X_WING, eliminations);
                }
            }
        }
        return null;
    }

    private static void addIfPresent(CandidateGrid candidates, int cell, int bit, List<Elimination> eliminations) {
        if ((candidates.maskAt(cell) & bit) != 0) {
            eliminations.add(new Elimination(cell, bit));
        }
    }
}
