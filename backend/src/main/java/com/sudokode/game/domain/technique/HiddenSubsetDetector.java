package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.Units;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class HiddenSubsetDetector implements TechniqueDetector {

    private final int size;
    private final Technique technique;

    public HiddenSubsetDetector(int size) {
        if (size != 2 && size != 3) {
            throw new IllegalArgumentException("Hidden subset size must be 2 or 3, got " + size);
        }
        this.size = size;
        this.technique = size == 2 ? Technique.HIDDEN_PAIR : Technique.HIDDEN_TRIPLE;
    }

    @Override
    public Difficulty difficulty() {
        return technique.difficulty();
    }

    @Override
    public Optional<SolveStep> findNext(Board board, CandidateGrid candidates) {
        int[] digitPosMasks = new int[Units.GRID_SIZE];
        int[] eligibleDigits = new int[Units.GRID_SIZE];
        for (int unitIndex = 0; unitIndex < Units.UNIT_COUNT; unitIndex++) {
            int[] unitCells = Units.unitCells(unitIndex);
            for (int d = 0; d < Units.GRID_SIZE; d++) {
                digitPosMasks[d] = 0;
            }
            for (int pos = 0; pos < Units.GRID_SIZE; pos++) {
                int cellMask = candidates.maskAt(unitCells[pos]);
                while (cellMask != 0) {
                    int bit = cellMask & -cellMask;
                    cellMask ^= bit;
                    int d = Integer.numberOfTrailingZeros(bit);
                    digitPosMasks[d] |= 1 << pos;
                }
            }
            int eligibleCount = 0;
            for (int d = 0; d < Units.GRID_SIZE; d++) {
                int count = Integer.bitCount(digitPosMasks[d]);
                if (count >= 2 && count <= size) {
                    eligibleDigits[eligibleCount++] = d;
                }
            }
            if (eligibleCount < size) {
                continue;
            }
            SolveStep step =
                    searchSubset(candidates, unitCells, digitPosMasks, eligibleDigits, eligibleCount, 0, 0, 0, 0);
            if (step != null) {
                return Optional.of(step);
            }
        }
        return Optional.empty();
    }

    private SolveStep searchSubset(
            CandidateGrid candidates,
            int[] unitCells,
            int[] digitPosMasks,
            int[] eligibleDigits,
            int eligibleCount,
            int startIdx,
            int depth,
            int cellPosMask,
            int digitMask) {
        if (depth == size) {
            if (Integer.bitCount(cellPosMask) != size) {
                return null;
            }
            List<Elimination> eliminations = new ArrayList<>();
            int remaining = cellPosMask;
            while (remaining != 0) {
                int posBit = remaining & -remaining;
                remaining ^= posBit;
                int pos = Integer.numberOfTrailingZeros(posBit);
                int cell = unitCells[pos];
                int toRemove = candidates.maskAt(cell) & ~digitMask;
                if (toRemove != 0) {
                    eliminations.add(new Elimination(cell, toRemove));
                }
            }
            return eliminations.isEmpty() ? null : SolveStep.elimination(technique, eliminations);
        }

        int maxStart = eligibleCount - (size - depth);
        for (int idx = startIdx; idx <= maxStart; idx++) {
            int d = eligibleDigits[idx];
            int nextPosMask = cellPosMask | digitPosMasks[d];
            if (Integer.bitCount(nextPosMask) > size) {
                continue;
            }
            SolveStep step = searchSubset(
                    candidates,
                    unitCells,
                    digitPosMasks,
                    eligibleDigits,
                    eligibleCount,
                    idx + 1,
                    depth + 1,
                    nextPosMask,
                    digitMask | (1 << d));
            if (step != null) {
                return step;
            }
        }
        return null;
    }
}
