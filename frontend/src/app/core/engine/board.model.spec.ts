import {
  InvalidBoardError,
  assertValidPuzzleString,
  isBoardComplete,
  parseBoardString,
  serializeBoard,
  TECHNIQUE_DIFFICULTY,
} from './board.model';

const CLASSIC_PUZZLE =
  '530070000600195000098000060800060003400803001700020006060000280000419005000080079';
const EMPTY = '0'.repeat(81);
const SOLVED = '534678912672195348198342567859761423426853791713924856961537284287419635345286179';

describe('board.model', () => {
  it('round-trips the 81-char encoding', () => {
    expect(serializeBoard(parseBoardString(CLASSIC_PUZZLE))).toBe(CLASSIC_PUZZLE);
    expect(parseBoardString(EMPTY)).toHaveLength(81);
  });

  it('rejects invalid length and characters', () => {
    expect(() => parseBoardString('123')).toThrow(InvalidBoardError);
    expect(() => parseBoardString(null as unknown as string)).toThrow(InvalidBoardError);
    expect(() => parseBoardString('x' + '0'.repeat(80))).toThrow(InvalidBoardError);
  });

  it('allows conflicts in parseBoardString but not in assertValidPuzzleString', () => {
    const conflicting = '11' + '0'.repeat(79);
    expect(parseBoardString(conflicting)[1]).toBe(1);
    expect(() => assertValidPuzzleString(conflicting)).toThrow(InvalidBoardError);
    const colConflict = '1' + '0'.repeat(8) + '1' + '0'.repeat(71);
    expect(() => assertValidPuzzleString(colConflict)).toThrow(InvalidBoardError);
    const boxConflict = '1' + '0'.repeat(9) + '1' + '0'.repeat(70);
    expect(() => assertValidPuzzleString(boxConflict)).toThrow(InvalidBoardError);
    expect(assertValidPuzzleString(CLASSIC_PUZZLE)).toHaveLength(81);
  });

  it('serializeBoard validates input', () => {
    expect(() => serializeBoard([0, 1])).toThrow(InvalidBoardError);
    const bad = parseBoardString(EMPTY).slice() as number[];
    bad[3] = 12;
    expect(() => serializeBoard(bad as never)).toThrow(InvalidBoardError);
  });

  it('isBoardComplete detects solved, partial and conflicting boards', () => {
    expect(isBoardComplete(parseBoardString(SOLVED))).toBe(true);
    expect(isBoardComplete(parseBoardString(CLASSIC_PUZZLE))).toBe(false);
    expect(isBoardComplete(parseBoardString('1'.repeat(81)))).toBe(false);
    expect(isBoardComplete([1, 2])).toBe(false);
  });

  it('keeps technique difficulty parity with the backend', () => {
    expect(TECHNIQUE_DIFFICULTY.NAKED_SINGLE).toBe('EASY');
    expect(TECHNIQUE_DIFFICULTY.HIDDEN_SINGLE).toBe('MEDIUM');
    expect(TECHNIQUE_DIFFICULTY.X_WING).toBe('EXPERT');
  });
});
