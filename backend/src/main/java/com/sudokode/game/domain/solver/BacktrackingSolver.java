package com.sudokode.game.domain.solver;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.InvalidBoardException;
import com.sudokode.game.domain.Units;
import java.util.Optional;

public final class BacktrackingSolver {

    private BacktrackingSolver() {}

    public static UniquenessResult analyze(Board board) {
        if (board == null) {
            throw new InvalidBoardException("Board must not be null");
        }
        int[] digits = new int[Units.CELL_COUNT];
        int[] rows = new int[Units.GRID_SIZE];
        int[] cols = new int[Units.GRID_SIZE];
        int[] boxes = new int[Units.GRID_SIZE];

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            int digit = board.digitAt(cell);
            if (digit != 0) {
                digits[cell] = digit;
                int bit = Units.digitMask(digit);
                rows[Units.rowOf(cell)] |= bit;
                cols[Units.colOf(cell)] |= bit;
                boxes[Units.boxOf(cell)] |= bit;
            }
        }

        int[] firstSolution = new int[Units.CELL_COUNT];
        int count = search(digits, rows, cols, boxes, 0, firstSolution);
        if (count == 0) {
            return new UniquenessResult(SolutionStatus.NONE, Optional.empty());
        }
        if (count == 1) {
            return new UniquenessResult(SolutionStatus.UNIQUE, Optional.of(toBoard(firstSolution)));
        }
        return new UniquenessResult(SolutionStatus.MULTIPLE, Optional.empty());
    }

    private static int search(int[] digits, int[] rows, int[] cols, int[] boxes, int found, int[] firstSolution) {
        int bestCell = -1;
        int bestMask = 0;
        int bestCount = Units.GRID_SIZE + 1;

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (digits[cell] != 0) {
                continue;
            }
            int used = rows[Units.rowOf(cell)] | cols[Units.colOf(cell)] | boxes[Units.boxOf(cell)];
            int mask = Units.ALL_DIGITS_MASK & ~used;
            int count = Integer.bitCount(mask);
            if (count == 0) {
                return found;
            }
            if (count < bestCount) {
                bestCount = count;
                bestCell = cell;
                bestMask = mask;
                if (count == 1) {
                    break;
                }
            }
        }

        if (bestCell == -1) {
            if (found == 0) {
                System.arraycopy(digits, 0, firstSolution, 0, Units.CELL_COUNT);
            }
            return found + 1;
        }

        int r = Units.rowOf(bestCell);
        int c = Units.colOf(bestCell);
        int b = Units.boxOf(bestCell);

        int remaining = bestMask;
        while (remaining != 0) {
            int bit = remaining & -remaining;
            remaining ^= bit;
            int digit = Integer.numberOfTrailingZeros(bit) + 1;

            digits[bestCell] = digit;
            rows[r] |= bit;
            cols[c] |= bit;
            boxes[b] |= bit;

            found = search(digits, rows, cols, boxes, found, firstSolution);

            digits[bestCell] = 0;
            rows[r] ^= bit;
            cols[c] ^= bit;
            boxes[b] ^= bit;

            if (found >= 2) {
                return found;
            }
        }
        return found;
    }

    private static Board toBoard(int[] digits) {
        char[] chars = new char[Units.CELL_COUNT];
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            chars[cell] = (char) ('0' + digits[cell]);
        }
        return new Board(new String(chars));
    }
}
