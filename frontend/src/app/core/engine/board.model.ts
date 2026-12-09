/**
 * Pure TypeScript Sudoku domain boundary (zero Angular imports).
 * Full 9x9 bitmask solver, conflict detector, and Smart Notes engine arrive in M5.2.
 */
export const BOARD_DIMENSION = 9 as const;
export const BOARD_CELL_COUNT = 81 as const;

export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT';
export type GameMode = 'CASUAL' | 'RANKED' | 'DAILY';
