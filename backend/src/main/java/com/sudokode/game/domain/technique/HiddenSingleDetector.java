package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import java.util.Optional;

public final class HiddenSingleDetector implements TechniqueDetector {

    @Override
    public Difficulty difficulty() {
        return Difficulty.MEDIUM;
    }

    @Override
    public Optional<SolveStep> findNext(Board board, CandidateGrid candidates) {
        for (int unitIndex = 0; unitIndex < Units.UNIT_COUNT; unitIndex++) {
            int[] cells = Units.unitCells(unitIndex);
            int seenOnce = 0;
            int seenMore = 0;
            for (int cell : cells) {
                int mask = candidates.maskAt(cell);
                seenMore |= seenOnce & mask;
                seenOnce |= mask;
            }
            int hiddenMask = seenOnce & ~seenMore;
            if (hiddenMask != 0) {
                int bit = hiddenMask & -hiddenMask;
                int digit = Integer.numberOfTrailingZeros(bit) + 1;
                for (int cell : cells) {
                    if ((candidates.maskAt(cell) & bit) != 0) {
                        return Optional.of(SolveStep.placement(Technique.HIDDEN_SINGLE, cell, digit));
                    }
                }
            }
        }
        return Optional.empty();
    }
}
