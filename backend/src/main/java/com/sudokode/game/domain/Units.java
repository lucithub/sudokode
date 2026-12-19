package com.sudokode.game.domain;

public final class Units {

    public static final int GRID_SIZE = 9;
    public static final int CELL_COUNT = 81;
    public static final int BOX_SIZE = 3;
    public static final int UNIT_COUNT = 27;
    public static final int PEER_COUNT = 20;
    public static final int ALL_DIGITS_MASK = 0x1FF;

    private static final int[][] ROWS = new int[GRID_SIZE][GRID_SIZE];
    private static final int[][] COLS = new int[GRID_SIZE][GRID_SIZE];
    private static final int[][] BOXES = new int[GRID_SIZE][GRID_SIZE];
    private static final int[][] ALL_UNITS = new int[UNIT_COUNT][GRID_SIZE];
    private static final int[][] PEERS = new int[CELL_COUNT][PEER_COUNT];

    static {
        for (int r = 0; r < GRID_SIZE; r++) {
            for (int c = 0; c < GRID_SIZE; c++) {
                int cell = r * GRID_SIZE + c;
                ROWS[r][c] = cell;
                COLS[c][r] = cell;
                int box = (r / BOX_SIZE) * BOX_SIZE + (c / BOX_SIZE);
                int boxPos = (r % BOX_SIZE) * BOX_SIZE + (c % BOX_SIZE);
                BOXES[box][boxPos] = cell;
            }
        }
        for (int i = 0; i < GRID_SIZE; i++) {
            ALL_UNITS[i] = ROWS[i];
            ALL_UNITS[GRID_SIZE + i] = COLS[i];
            ALL_UNITS[2 * GRID_SIZE + i] = BOXES[i];
        }
        for (int cell = 0; cell < CELL_COUNT; cell++) {
            int r = cell / GRID_SIZE;
            int c = cell % GRID_SIZE;
            int b = (r / BOX_SIZE) * BOX_SIZE + (c / BOX_SIZE);
            int idx = 0;
            for (int other = 0; other < CELL_COUNT; other++) {
                if (other == cell) {
                    continue;
                }
                int or = other / GRID_SIZE;
                int oc = other % GRID_SIZE;
                int ob = (or / BOX_SIZE) * BOX_SIZE + (oc / BOX_SIZE);
                if (or == r || oc == c || ob == b) {
                    PEERS[cell][idx++] = other;
                }
            }
        }
    }

    private Units() {}

    public static int rowOf(int cell) {
        requireValidCell(cell);
        return cell / GRID_SIZE;
    }

    public static int colOf(int cell) {
        requireValidCell(cell);
        return cell % GRID_SIZE;
    }

    public static int boxOf(int cell) {
        requireValidCell(cell);
        return (cell / (GRID_SIZE * BOX_SIZE)) * BOX_SIZE + ((cell % GRID_SIZE) / BOX_SIZE);
    }

    public static int cellOf(int row, int col) {
        requireValidIndex(row, GRID_SIZE, "Row");
        requireValidIndex(col, GRID_SIZE, "Column");
        return row * GRID_SIZE + col;
    }

    public static int[] peersOf(int cell) {
        requireValidCell(cell);
        return PEERS[cell].clone();
    }

    public static int[] rowCells(int row) {
        requireValidIndex(row, GRID_SIZE, "Row");
        return ROWS[row].clone();
    }

    public static int[] colCells(int col) {
        requireValidIndex(col, GRID_SIZE, "Column");
        return COLS[col].clone();
    }

    public static int[] boxCells(int box) {
        requireValidIndex(box, GRID_SIZE, "Box");
        return BOXES[box].clone();
    }

    public static int[] unitCells(int unitIndex) {
        requireValidIndex(unitIndex, UNIT_COUNT, "Unit");
        return ALL_UNITS[unitIndex].clone();
    }

    public static int digitMask(int digit) {
        if (digit < 1 || digit > GRID_SIZE) {
            throw new IllegalArgumentException("Digit must be in 1..9, got " + digit);
        }
        return 1 << (digit - 1);
    }

    static void requireValidCell(int cell) {
        requireValidIndex(cell, CELL_COUNT, "Cell");
    }

    private static void requireValidIndex(int index, int limit, String label) {
        if (index < 0 || index >= limit) {
            throw new IllegalArgumentException(label + " index must be in 0.." + (limit - 1) + ", got " + index);
        }
    }
}
