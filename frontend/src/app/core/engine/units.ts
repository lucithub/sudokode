import {
  ALL_DIGITS_MASK,
  BOARD_CELL_COUNT,
  BOARD_DIMENSION,
  DIGITS,
  UNIT_COUNT,
} from './board.model';
import type { Digit, UnitType } from './board.model';

function requireIndex(index: number, limit: number, label: string): void {
  if (!Number.isInteger(index) || index < 0 || index >= limit) {
    throw new RangeError(`${label} index must be in 0..${limit - 1}, got ${index}`);
  }
}

const ROWS: number[][] = [];
const COLS: number[][] = [];
const BOXES: number[][] = [];
for (let i = 0; i < BOARD_DIMENSION; i++) {
  ROWS.push([]);
  COLS.push([]);
  BOXES.push([]);
}
for (let r = 0; r < BOARD_DIMENSION; r++) {
  for (let c = 0; c < BOARD_DIMENSION; c++) {
    const cell = r * BOARD_DIMENSION + c;
    ROWS[r].push(cell);
    COLS[c].push(cell);
    BOXES[Math.floor(r / 3) * 3 + Math.floor(c / 3)].push(cell);
  }
}

const ALL_UNITS: readonly (readonly number[])[] = [...ROWS, ...COLS, ...BOXES];

const PEERS: readonly (readonly number[])[] = (() => {
  const result: number[][] = [];
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    const r = Math.floor(cell / 9);
    const c = cell % 9;
    const b = Math.floor(r / 3) * 3 + Math.floor(c / 3);
    const peers: number[] = [];
    for (let other = 0; other < BOARD_CELL_COUNT; other++) {
      if (other === cell) {
        continue;
      }
      const or = Math.floor(other / 9);
      const oc = other % 9;
      const ob = Math.floor(or / 3) * 3 + Math.floor(oc / 3);
      if (or === r || oc === c || ob === b) {
        peers.push(other);
      }
    }
    result.push(peers);
  }
  return result;
})();

export function rowOf(cell: number): number {
  requireIndex(cell, BOARD_CELL_COUNT, 'Cell');
  return Math.floor(cell / 9);
}

export function colOf(cell: number): number {
  requireIndex(cell, BOARD_CELL_COUNT, 'Cell');
  return cell % 9;
}

export function boxOf(cell: number): number {
  requireIndex(cell, BOARD_CELL_COUNT, 'Cell');
  return Math.floor(cell / 27) * 3 + Math.floor((cell % 9) / 3);
}

export function cellOf(row: number, col: number): number {
  requireIndex(row, BOARD_DIMENSION, 'Row');
  requireIndex(col, BOARD_DIMENSION, 'Column');
  return row * 9 + col;
}

export function peersOf(cell: number): readonly number[] {
  requireIndex(cell, BOARD_CELL_COUNT, 'Cell');
  return PEERS[cell];
}

export function rowCells(row: number): readonly number[] {
  requireIndex(row, BOARD_DIMENSION, 'Row');
  return ROWS[row];
}

export function colCells(col: number): readonly number[] {
  requireIndex(col, BOARD_DIMENSION, 'Column');
  return COLS[col];
}

export function boxCells(box: number): readonly number[] {
  requireIndex(box, BOARD_DIMENSION, 'Box');
  return BOXES[box];
}

/** Units 0..8 are rows, 9..17 columns and 18..26 boxes. */
export function unitCells(unitIndex: number): readonly number[] {
  requireIndex(unitIndex, UNIT_COUNT, 'Unit');
  return ALL_UNITS[unitIndex];
}

export function unitMeta(unitIndex: number): { readonly type: UnitType; readonly index: number } {
  requireIndex(unitIndex, UNIT_COUNT, 'Unit');
  if (unitIndex < 9) {
    return { type: 'ROW', index: unitIndex };
  }
  if (unitIndex < 18) {
    return { type: 'COL', index: unitIndex - 9 };
  }
  return { type: 'BOX', index: unitIndex - 18 };
}

export function digitMask(digit: number): number {
  if (!Number.isInteger(digit) || digit < 1 || digit > 9) {
    throw new RangeError(`Digit must be in 1..9, got ${digit}`);
  }
  return 1 << (digit - 1);
}

export function bitCount(mask: number): number {
  let value = mask >>> 0;
  let count = 0;
  while (value !== 0) {
    value &= value - 1;
    count++;
  }
  return count;
}

export function maskToDigits(mask: number): readonly Digit[] {
  return DIGITS.filter((d) => (mask & (1 << (d - 1))) !== 0);
}

export function digitsToMask(digits: readonly number[]): number {
  let mask = 0;
  for (const digit of digits) {
    mask |= digitMask(digit);
  }
  return mask & ALL_DIGITS_MASK;
}

/** 1-based `R{row}C{col}` coordinate used in hint explanations. */
export function formatCellCoord(cell: number): string {
  return `R${rowOf(cell) + 1}C${colOf(cell) + 1}`;
}
