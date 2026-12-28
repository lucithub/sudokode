import { ALL_DIGITS_MASK, BOARD_CELL_COUNT } from './board.model';
import type { CellValue, Digit } from './board.model';
import { bitCount, boxOf, colOf, digitMask, peersOf, rowOf } from './units';

/** Mutable bitmask candidate grid (parity with backend `CandidateGrid`). */
export class CandidateGrid {
  private readonly masks: number[];

  constructor(cells: readonly CellValue[] | number[], prebuiltMasks?: number[]) {
    if (prebuiltMasks) {
      this.masks = prebuiltMasks;
      return;
    }
    this.masks = new Array<number>(BOARD_CELL_COUNT).fill(0);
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
    for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
      if (cells[cell] === 0) {
        this.masks[cell] =
          ALL_DIGITS_MASK & ~(rows[rowOf(cell)] | cols[colOf(cell)] | boxes[boxOf(cell)]);
      }
    }
  }

  candidatesMask(cell: number): number {
    return this.masks[cell];
  }

  hasCandidate(cell: number, digit: Digit): boolean {
    return (this.masks[cell] & digitMask(digit)) !== 0;
  }

  countCandidates(cell: number): number {
    return bitCount(this.masks[cell]);
  }

  onlyCandidate(cell: number): Digit | null {
    const mask = this.masks[cell];
    if (bitCount(mask) !== 1) {
      return null;
    }
    return (31 - Math.clz32(mask) + 1) as Digit;
  }

  place(cell: number, digit: Digit): void {
    const clear = ~digitMask(digit);
    this.masks[cell] = 0;
    for (const peer of peersOf(cell)) {
      this.masks[peer] &= clear;
    }
  }

  eliminate(cell: number, digit: Digit): boolean {
    return this.eliminateMask(cell, digitMask(digit)) !== 0;
  }

  eliminateMask(cell: number, mask: number): number {
    const removed = this.masks[cell] & mask & ALL_DIGITS_MASK;
    this.masks[cell] &= ~removed;
    return removed;
  }

  copy(): CandidateGrid {
    return new CandidateGrid([], [...this.masks]);
  }
}
