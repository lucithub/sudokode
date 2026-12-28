import { ALL_DIGITS_MASK, BOARD_CELL_COUNT } from './board.model';
import type { CellValue, Digit } from './board.model';
import { boxOf, colOf, digitMask, peersOf, rowOf } from './units';

/** 81 candidate bitmasks (bit `d-1` set when digit `d` is noted in the cell). */
export type NotesGrid = readonly number[];

export interface PrunedNoteEntry {
  readonly cell: number;
  readonly digit: Digit;
}

export interface AutoPruneResult {
  readonly notes: NotesGrid;
  readonly clearedCellMask: number;
  readonly prunedPeers: readonly PrunedNoteEntry[];
}

export function createEmptyNotes(): NotesGrid {
  return new Array<number>(BOARD_CELL_COUNT).fill(0);
}

export function hasNote(notes: NotesGrid, cell: number, digit: Digit): boolean {
  return (notes[cell] & digitMask(digit)) !== 0;
}

export function toggleNote(notes: NotesGrid, cell: number, digit: Digit): NotesGrid {
  const next = [...notes];
  next[cell] ^= digitMask(digit);
  return next;
}

export function clearCellNotes(notes: NotesGrid, cell: number): NotesGrid {
  const next = [...notes];
  next[cell] = 0;
  return next;
}

/** Valid candidate mask for every empty cell (`0` for filled cells). */
export function computeAutoCandidates(cells: readonly CellValue[]): NotesGrid {
  const rows = new Array<number>(9).fill(0);
  const cols = new Array<number>(9).fill(0);
  const boxes = new Array<number>(9).fill(0);
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    const digit = cells[cell];
    if (digit !== 0) {
      const bit = digitMask(digit);
      rows[rowOf(cell)] |= bit;
      cols[colOf(cell)] |= bit;
      boxes[boxOf(cell)] |= bit;
    }
  }
  return cells.map((digit, cell) =>
    digit === 0
      ? ALL_DIGITS_MASK & ~(rows[rowOf(cell)] | cols[colOf(cell)] | boxes[boxOf(cell)])
      : 0,
  );
}

/** Smart Notes: placing a digit clears the cell's notes and prunes it from every peer. */
export function autoPruneNotesForPlacement(
  notes: NotesGrid,
  cell: number,
  digit: Digit,
): AutoPruneResult {
  const bit = digitMask(digit);
  const next = [...notes];
  const clearedCellMask = next[cell];
  next[cell] = 0;
  const prunedPeers: PrunedNoteEntry[] = [];
  for (const peer of peersOf(cell)) {
    if ((next[peer] & bit) !== 0) {
      next[peer] &= ~bit;
      prunedPeers.push({ cell: peer, digit });
    }
  }
  return { notes: next, clearedCellMask, prunedPeers };
}
