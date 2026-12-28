import {
  countPlacedDigits,
  countRemainingDigits,
  detectConflicts,
  findEqualDigitCells,
  findEqualDigitCellsForSelection,
  getConflictsForCell,
} from './board-analysis';
import { parseBoardString } from './board.model';

function board(overrides: Record<number, number>): ReturnType<typeof parseBoardString> {
  const chars = EMPTY.split('');
  for (const [cell, digit] of Object.entries(overrides)) {
    chars[Number(cell)] = String(digit);
  }
  return parseBoardString(chars.join(''));
}

const CLASSIC_PUZZLE =
  '530070000600195000098000060800060003400803001700020006060000280000419005000080079';
const EMPTY = '0'.repeat(81);
const SOLVED = '534678912672195348198342567859761423426853791713924856961537284287419635345286179';

describe('board-analysis', () => {
  it('reports no conflicts on clean boards', () => {
    expect(detectConflicts(parseBoardString(CLASSIC_PUZZLE)).hasConflicts).toBe(false);
    expect(detectConflicts(parseBoardString(SOLVED)).hasConflicts).toBe(false);
  });

  it('detects row, column and box duplicates', () => {
    const row = detectConflicts(board({ 0: 5, 8: 5 }));
    expect([...row.conflictingCells]).toEqual(expect.arrayContaining([0, 8]));
    const col = detectConflicts(board({ 0: 5, 72: 5 }));
    expect(col.cellConflicts.get(0)).toEqual([72]);
    const box = detectConflicts(board({ 0: 5, 10: 5 }));
    expect(box.cellConflicts.get(10)).toEqual([0]);
  });

  it('merges multi-unit conflicts with sorted unique peers', () => {
    const report = detectConflicts(board({ 0: 5, 1: 5, 9: 5 }));
    expect(report.cellConflicts.get(0)).toEqual([1, 9]);
    expect(report.hasConflicts).toBe(true);
    expect(report.conflictingCells.size).toBe(3);
  });

  it('returns conflicts for a single cell', () => {
    const cells = board({ 0: 5, 1: 5, 40: 5 });
    expect(getConflictsForCell(cells, 0)).toEqual([1]);
    expect(getConflictsForCell(cells, 2)).toEqual([]);
  });

  it('counts placed and remaining digits', () => {
    const cells = parseBoardString(SOLVED);
    expect(countPlacedDigits(cells)[5]).toBe(9);
    expect(countRemainingDigits(cells)[5]).toBe(0);
    const over = parseBoardString('1'.repeat(81));
    expect(countRemainingDigits(over)[1]).toBe(0);
    const partial = board({ 0: 3, 1: 3 });
    expect(countRemainingDigits(partial)[3]).toBe(7);
    expect(countRemainingDigits(partial)[4]).toBe(9);
  });

  it('resolves equal-digit coordinates', () => {
    const cells = board({ 0: 3, 40: 3, 80: 3, 1: 4 });
    expect(findEqualDigitCells(cells, 3)).toEqual([0, 40, 80]);
    expect(findEqualDigitCellsForSelection(cells, 40)).toEqual([0, 40, 80]);
    expect(findEqualDigitCellsForSelection(cells, 20)).toEqual([]);
  });
});
