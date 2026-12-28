import {
  bitCount,
  boxCells,
  boxOf,
  cellOf,
  colCells,
  colOf,
  digitMask,
  digitsToMask,
  formatCellCoord,
  maskToDigits,
  peersOf,
  rowCells,
  rowOf,
  unitCells,
  unitMeta,
} from './units';

describe('units', () => {
  it('maps cells to row, column and box', () => {
    expect(rowOf(40)).toBe(4);
    expect(colOf(40)).toBe(4);
    expect(boxOf(40)).toBe(4);
    expect(boxOf(80)).toBe(8);
    expect(boxOf(3)).toBe(1);
    expect(cellOf(2, 7)).toBe(25);
  });

  it('gives every cell exactly 20 sorted peers', () => {
    for (let cell = 0; cell < 81; cell++) {
      const peers = peersOf(cell);
      expect(peers).toHaveLength(20);
      expect(peers).not.toContain(cell);
      expect([...peers].sort((a, b) => a - b)).toEqual([...peers]);
    }
  });

  it('exposes 27 units of 9 cells', () => {
    for (let unit = 0; unit < 27; unit++) {
      expect(unitCells(unit)).toHaveLength(9);
    }
    expect(rowCells(0)).toEqual([0, 1, 2, 3, 4, 5, 6, 7, 8]);
    expect(colCells(0)).toEqual([0, 9, 18, 27, 36, 45, 54, 63, 72]);
    expect(boxCells(1)).toEqual([3, 4, 5, 12, 13, 14, 21, 22, 23]);
    expect(unitMeta(0)).toEqual({ type: 'ROW', index: 0 });
    expect(unitMeta(10)).toEqual({ type: 'COL', index: 1 });
    expect(unitMeta(26)).toEqual({ type: 'BOX', index: 8 });
  });

  it('handles bitmask helpers', () => {
    expect(digitMask(1)).toBe(1);
    expect(digitMask(9)).toBe(256);
    expect(bitCount(0b101101)).toBe(4);
    expect(maskToDigits(0b100000101)).toEqual([1, 3, 9]);
    expect(digitsToMask([1, 3, 9])).toBe(0b100000101);
  });

  it('formats coordinates 1-based', () => {
    expect(formatCellCoord(0)).toBe('R1C1');
    expect(formatCellCoord(80)).toBe('R9C9');
  });

  it('throws RangeError on out-of-range input', () => {
    expect(() => rowOf(81)).toThrow(RangeError);
    expect(() => colOf(-1)).toThrow(RangeError);
    expect(() => boxOf(1.5)).toThrow(RangeError);
    expect(() => cellOf(9, 0)).toThrow(RangeError);
    expect(() => cellOf(0, 9)).toThrow(RangeError);
    expect(() => peersOf(81)).toThrow(RangeError);
    expect(() => rowCells(9)).toThrow(RangeError);
    expect(() => colCells(9)).toThrow(RangeError);
    expect(() => boxCells(9)).toThrow(RangeError);
    expect(() => unitCells(27)).toThrow(RangeError);
    expect(() => unitMeta(27)).toThrow(RangeError);
    expect(() => digitMask(0)).toThrow(RangeError);
    expect(() => digitMask(10)).toThrow(RangeError);
  });
});
