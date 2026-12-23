package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import java.util.Optional;

public final class NakedSingleDetector implements TechniqueDetector {

    @Override
    public Difficulty difficulty() {
        return Difficulty.EASY;
    }

    @Override
    public Optional<SolveStep> findNext(Board board, CandidateGrid candidates) {
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (board.digitAt(cell) == 0 && candidates.countCandidates(cell) == 1) {
                int digit = Integer.numberOfTrailingZeros(candidates.maskAt(cell)) + 1;
                return Optional.of(SolveStep.placement(Technique.NAKED_SINGLE, cell, digit));
            }
        }
        return Optional.empty();
    }
}
