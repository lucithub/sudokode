package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class NakedSubsetDetector implements TechniqueDetector {

    private final int size;
    private final Technique technique;

    public NakedSubsetDetector(int size) {
        if (size != 2 && size != 3) {
            throw new IllegalArgumentException("Naked subset size must be 2 or 3, got " + size);
        }
        this.size = size;
        this.technique = size == 2 ? Technique.NAKED_PAIR : Technique.NAKED_TRIPLE;
    }

    @Override
    public Difficulty difficulty() {
        return technique.difficulty();
    }

    @Override
    public Optional<SolveStep> findNext(Board board, CandidateGrid candidates) {
        int[] eligiblePos = new int[Units.GRID_SIZE];
        for (int unitIndex = 0; unitIndex < Units.UNIT_COUNT; unitIndex++) {
            int[] unitCells = Units.unitCells(unitIndex);
            int eligibleCount = 0;
            for (int pos = 0; pos < Units.GRID_SIZE; pos++) {
                int count = candidates.countCandidates(unitCells[pos]);
                if (count >= 2 && count <= size) {
                    eligiblePos[eligibleCount++] = pos;
                }
            }
            if (eligibleCount < size) {
                continue;
            }
            SolveStep step = searchSubset(candidates, unitCells, eligiblePos, eligibleCount, 0, 0, 0, 0);
            if (step != null) {
                return Optional.of(step);
            }
        }
        return Optional.empty();
    }

    private SolveStep searchSubset(
            CandidateGrid candidates,
            int[] unitCells,
            int[] eligiblePos,
            int eligibleCount,
            int startIdx,
            int depth,
            int unionMask,
            int chosenPosMask) {
        if (depth == size) {
            if (Integer.bitCount(unionMask) != size) {
                return null;
            }
            List<Elimination> eliminations = new ArrayList<>();
            for (int pos = 0; pos < Units.GRID_SIZE; pos++) {
                if ((chosenPosMask & (1 << pos)) != 0) {
                    continue;
                }
                int cell = unitCells[pos];
                int overlap = candidates.maskAt(cell) & unionMask;
                if (overlap != 0) {
                    eliminations.add(new Elimination(cell, overlap));
                }
            }
            return eliminations.isEmpty() ? null : SolveStep.elimination(technique, eliminations);
        }

        int maxStart = eligibleCount - (size - depth);
        for (int idx = startIdx; idx <= maxStart; idx++) {
            int pos = eligiblePos[idx];
            int nextUnion = unionMask | candidates.maskAt(unitCells[pos]);
            if (Integer.bitCount(nextUnion) > size) {
                continue;
            }
            SolveStep step = searchSubset(
                    candidates,
                    unitCells,
                    eligiblePos,
                    eligibleCount,
                    idx + 1,
                    depth + 1,
                    nextUnion,
                    chosenPosMask | (1 << pos));
            if (step != null) {
                return step;
            }
        }
        return null;
    }
}
