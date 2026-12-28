import { BOARD_CELL_COUNT, DIGITS, UNIT_COUNT } from './board.model';
import type { CellValue, Digit } from './board.model';
import { peersOf, unitCells } from './units';

export interface ConflictReport {
  readonly hasConflicts: boolean;
  readonly conflictingCells: ReadonlySet<number>;
  readonly cellConflicts: ReadonlyMap<number, readonly number[]>;
}

/** Structural conflict detector: every pair of equal digits sharing a row, column or box. */
export function detectConflicts(cells: readonly CellValue[]): ConflictReport {
  const pairs = new Map<number, Set<number>>();
  for (let unit = 0; unit < UNIT_COUNT; unit++) {
    const byDigit = new Map<number, number[]>();
    for (const cell of unitCells(unit)) {
      const digit = cells[cell];
      if (digit === 0) {
        continue;
      }
      const list = byDigit.get(digit) ?? [];
      list.push(cell);
      byDigit.set(digit, list);
    }
    for (const group of byDigit.values()) {
      if (group.length < 2) {
        continue;
      }
      for (const a of group) {
        const set = pairs.get(a) ?? new Set<number>();
        for (const b of group) {
          if (a !== b) {
            set.add(b);
          }
        }
        pairs.set(a, set);
      }
    }
  }
  const cellConflicts = new Map<number, readonly number[]>();
  for (const [cell, set] of pairs) {
    cellConflicts.set(
      cell,
      [...set].sort((x, y) => x - y),
    );
  }
  return {
    hasConflicts: cellConflicts.size > 0,
    conflictingCells: new Set(cellConflicts.keys()),
    cellConflicts,
  };
}

export function getConflictsForCell(cells: readonly CellValue[], cell: number): readonly number[] {
  const digit = cells[cell];
  if (digit === 0) {
    return [];
  }
  return peersOf(cell).filter((peer) => cells[peer] === digit);
}

export function countPlacedDigits(cells: readonly CellValue[]): Readonly<Record<Digit, number>> {
  const counts: Record<Digit, number> = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0, 6: 0, 7: 0, 8: 0, 9: 0 };
  for (let i = 0; i < BOARD_CELL_COUNT; i++) {
    const digit = cells[i];
    if (digit !== 0) {
      counts[digit]++;
    }
  }
  return counts;
}

export function countRemainingDigits(cells: readonly CellValue[]): Readonly<Record<Digit, number>> {
  const placed = countPlacedDigits(cells);
  const remaining: Record<Digit, number> = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0, 6: 0, 7: 0, 8: 0, 9: 0 };
  for (const digit of DIGITS) {
    remaining[digit] = Math.max(0, 9 - placed[digit]);
  }
  return remaining;
}

export function findEqualDigitCells(cells: readonly CellValue[], digit: Digit): readonly number[] {
  const result: number[] = [];
  for (let i = 0; i < BOARD_CELL_COUNT; i++) {
    if (cells[i] === digit) {
      result.push(i);
    }
  }
  return result;
}

export function findEqualDigitCellsForSelection(
  cells: readonly CellValue[],
  selectedCell: number,
): readonly number[] {
  const digit = cells[selectedCell];
  return digit === 0 ? [] : findEqualDigitCells(cells, digit);
}
