package com.sudokode.game.domain;

public record Board(String cells) {

    private static final String EMPTY_GRID = "0".repeat(Units.CELL_COUNT);

    public Board {
        if (cells == null || cells.length() != Units.CELL_COUNT) {
            throw new InvalidBoardException("Board must be a non-null 81-character string");
        }
        int[] rowMasks = new int[Units.GRID_SIZE];
        int[] colMasks = new int[Units.GRID_SIZE];
        int[] boxMasks = new int[Units.GRID_SIZE];

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            char ch = cells.charAt(cell);
            if (ch < '0' || ch > '9') {
                throw new InvalidBoardException("Invalid cell character '" + ch + "' at index " + cell);
            }
            if (ch == '0') {
                continue;
            }
            int digit = ch - '0';
            int bit = Units.digitMask(digit);
            int r = Units.rowOf(cell);
            int c = Units.colOf(cell);
            int b = Units.boxOf(cell);
            if ((rowMasks[r] & bit) != 0 || (colMasks[c] & bit) != 0 || (boxMasks[b] & bit) != 0) {
                throw new InvalidBoardException("Peer conflict for digit " + digit + " at cell " + cell);
            }
            rowMasks[r] |= bit;
            colMasks[c] |= bit;
            boxMasks[b] |= bit;
        }
    }

    public static Board empty() {
        return new Board(EMPTY_GRID);
    }

    public int digitAt(int cell) {
        requireValidCell(cell);
        return cells.charAt(cell) - '0';
    }

    public Board withDigit(int cell, int digit) {
        requireValidCell(cell);
        if (digit < 0 || digit > Units.GRID_SIZE) {
            throw new InvalidBoardException("Digit must be in 0..9, got " + digit);
        }
        char[] updated = cells.toCharArray();
        updated[cell] = (char) ('0' + digit);
        return new Board(new String(updated));
    }

    public int clueCount() {
        int count = 0;
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (cells.charAt(cell) != '0') {
                count++;
            }
        }
        return count;
    }

    public boolean isSolved() {
        return clueCount() == Units.CELL_COUNT;
    }

    private static void requireValidCell(int cell) {
        if (cell < 0 || cell >= Units.CELL_COUNT) {
            throw new InvalidBoardException("Cell index must be in 0..80, got " + cell);
        }
    }
}
