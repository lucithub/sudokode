/**
 * Pure TypeScript Sudoku domain boundary (zero Angular imports).
 * Mirrors the backend `com.sudokode.game.domain` encoding: 81-char row-major strings,
 * `'0'` for empty cells and `'1'..'9'` for digits.
 */
export const BOARD_DIMENSION = 9 as const;
export const BOARD_CELL_COUNT = 81 as const;
export const BOX_DIMENSION = 3 as const;
export const UNIT_COUNT = 27 as const;
export const PEER_COUNT = 20 as const;
export const ALL_DIGITS_MASK = 0x1ff as const;
export const EMPTY_BOARD_STRING = '0'.repeat(BOARD_CELL_COUNT);

export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT';
export type GameMode = 'CASUAL' | 'RANKED' | 'DAILY';
export type Digit = 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9;
export type CellValue = 0 | Digit;
export type UnitType = 'ROW' | 'COL' | 'BOX';

export const DIGITS: readonly Digit[] = [1, 2, 3, 4, 5, 6, 7, 8, 9];

export type Technique =
  | 'NAKED_SINGLE'
  | 'HIDDEN_SINGLE'
  | 'POINTING_PAIR'
  | 'BOX_LINE_REDUCTION'
  | 'NAKED_PAIR'
  | 'HIDDEN_PAIR'
  | 'NAKED_TRIPLE'
  | 'HIDDEN_TRIPLE'
  | 'X_WING';

export const TECHNIQUE_DIFFICULTY: Readonly<Record<Technique, Difficulty>> = {
  NAKED_SINGLE: 'EASY',
  HIDDEN_SINGLE: 'MEDIUM',
  POINTING_PAIR: 'HARD',
  BOX_LINE_REDUCTION: 'HARD',
  NAKED_PAIR: 'HARD',
  HIDDEN_PAIR: 'HARD',
  NAKED_TRIPLE: 'EXPERT',
  HIDDEN_TRIPLE: 'EXPERT',
  X_WING: 'EXPERT',
};

/** Technique declaration order, identical to the backend enum ordinal. */
export const TECHNIQUE_ORDER: readonly Technique[] = [
  'NAKED_SINGLE',
  'HIDDEN_SINGLE',
  'POINTING_PAIR',
  'BOX_LINE_REDUCTION',
  'NAKED_PAIR',
  'HIDDEN_PAIR',
  'NAKED_TRIPLE',
  'HIDDEN_TRIPLE',
  'X_WING',
];

export const DIFFICULTY_ORDER: Readonly<Record<Difficulty, number>> = {
  EASY: 0,
  MEDIUM: 1,
  HARD: 2,
  EXPERT: 3,
};

export class InvalidBoardError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'InvalidBoardError';
  }
}

function boxIndexOf(cell: number): number {
  return Math.floor(cell / 27) * 3 + Math.floor((cell % 9) / 3);
}

/** Parses an 81-char board string. Structural conflicts are allowed (live gameplay state). */
export function parseBoardString(cells: string): readonly CellValue[] {
  if (typeof cells !== 'string' || cells.length !== BOARD_CELL_COUNT) {
    throw new InvalidBoardError('Board must be a non-null 81-character string');
  }
  const result: CellValue[] = [];
  for (let i = 0; i < BOARD_CELL_COUNT; i++) {
    const code = cells.charCodeAt(i);
    if (code < 48 || code > 57) {
      throw new InvalidBoardError(`Invalid cell character '${cells.charAt(i)}' at index ${i}`);
    }
    result.push((code - 48) as CellValue);
  }
  return result;
}

/** Parses a board string and rejects any row/column/box duplicate (backend `Board` parity). */
export function assertValidPuzzleString(cells: string): readonly CellValue[] {
  const parsed = parseBoardString(cells);
  const rows = new Array<number>(9).fill(0);
  const cols = new Array<number>(9).fill(0);
  const boxes = new Array<number>(9).fill(0);
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    const digit = parsed[cell];
    if (digit === 0) {
      continue;
    }
    const bit = 1 << (digit - 1);
    const r = Math.floor(cell / 9);
    const c = cell % 9;
    const b = boxIndexOf(cell);
    if ((rows[r] & bit) !== 0 || (cols[c] & bit) !== 0 || (boxes[b] & bit) !== 0) {
      throw new InvalidBoardError(`Peer conflict for digit ${digit} at cell ${cell}`);
    }
    rows[r] |= bit;
    cols[c] |= bit;
    boxes[b] |= bit;
  }
  return parsed;
}

export function serializeBoard(cells: readonly CellValue[]): string {
  if (cells.length !== BOARD_CELL_COUNT) {
    throw new InvalidBoardError('Board must have exactly 81 cells');
  }
  let out = '';
  for (let i = 0; i < BOARD_CELL_COUNT; i++) {
    const value = cells[i];
    if (!Number.isInteger(value) || value < 0 || value > 9) {
      throw new InvalidBoardError(`Digit must be in 0..9, got ${value} at index ${i}`);
    }
    out += String(value);
  }
  return out;
}

/** True iff all 81 cells hold a digit with no row/column/box duplicates. */
export function isBoardComplete(cells: readonly CellValue[]): boolean {
  if (cells.length !== BOARD_CELL_COUNT) {
    return false;
  }
  const rows = new Array<number>(9).fill(0);
  const cols = new Array<number>(9).fill(0);
  const boxes = new Array<number>(9).fill(0);
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    const digit = cells[cell];
    if (digit < 1 || digit > 9) {
      return false;
    }
    const bit = 1 << (digit - 1);
    const r = Math.floor(cell / 9);
    const c = cell % 9;
    const b = boxIndexOf(cell);
    if ((rows[r] & bit) !== 0 || (cols[c] & bit) !== 0 || (boxes[b] & bit) !== 0) {
      return false;
    }
    rows[r] |= bit;
    cols[c] |= bit;
    boxes[b] |= bit;
  }
  return true;
}
