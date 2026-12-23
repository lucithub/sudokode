package com.sudokode.game.domain;

public final class CandidateGrid {

    private final int[] masks;

    public CandidateGrid(Board board) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        this.masks = new int[Units.CELL_COUNT];
        int[] rowUsed = new int[Units.GRID_SIZE];
        int[] colUsed = new int[Units.GRID_SIZE];
        int[] boxUsed = new int[Units.GRID_SIZE];

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            int digit = board.digitAt(cell);
            if (digit != 0) {
                int bit = Units.digitMask(digit);
                rowUsed[Units.rowOf(cell)] |= bit;
                colUsed[Units.colOf(cell)] |= bit;
                boxUsed[Units.boxOf(cell)] |= bit;
            }
        }
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (board.digitAt(cell) == 0) {
                int used = rowUsed[Units.rowOf(cell)] | colUsed[Units.colOf(cell)] | boxUsed[Units.boxOf(cell)];
                this.masks[cell] = Units.ALL_DIGITS_MASK & ~used;
            }
        }
    }

    private CandidateGrid(int[] masks) {
        this.masks = masks;
    }

    public int maskAt(int cell) {
        Units.requireValidCell(cell);
        return masks[cell];
    }

    public boolean hasCandidate(int cell, int digit) {
        Units.requireValidCell(cell);
        return (masks[cell] & Units.digitMask(digit)) != 0;
    }

    public int countCandidates(int cell) {
        Units.requireValidCell(cell);
        return Integer.bitCount(masks[cell]);
    }

    public void place(int cell, int digit) {
        Units.requireValidCell(cell);
        int clearMask = ~Units.digitMask(digit);
        masks[cell] = 0;
        for (int peer : Units.peersOf(cell)) {
            masks[peer] &= clearMask;
        }
    }

    public boolean eliminate(int cell, int digit) {
        return eliminateMask(cell, Units.digitMask(digit)) != 0;
    }

    public int eliminateMask(int cell, int digitMask) {
        Units.requireValidCell(cell);
        int removed = masks[cell] & (digitMask & Units.ALL_DIGITS_MASK);
        masks[cell] &= ~removed;
        return removed;
    }

    public CandidateGrid copy() {
        return new CandidateGrid(masks.clone());
    }
}
