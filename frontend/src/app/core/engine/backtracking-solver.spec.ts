import { analyzeUniqueness } from './backtracking-solver';
import { InvalidBoardError } from './board.model';

const CLASSIC_PUZZLE =
  '530070000600195000098000060800060003400803001700020006060000280000419005000080079';
const EMPTY = '0'.repeat(81);
const SOLVED = '534678912672195348198342567859761423426853791713924856961537284287419635345286179';

describe('backtracking-solver', () => {
  it('finds the unique solution of a classic puzzle', () => {
    const result = analyzeUniqueness(CLASSIC_PUZZLE);
    expect(result.status).toBe('UNIQUE');
    expect(result.solution).toBe(SOLVED);
  });

  it('returns the board itself when already solved', () => {
    expect(analyzeUniqueness(SOLVED)).toEqual({ status: 'UNIQUE', solution: SOLVED });
  });

  it('detects multiple solutions', () => {
    expect(analyzeUniqueness(EMPTY)).toEqual({ status: 'MULTIPLE', solution: null });
    const twoHoles = SOLVED.replace(/[1-9]/g, (ch, i) => (i === 0 || i === 1 ? '0' : ch));
    expect(analyzeUniqueness(twoHoles).status).toBe('UNIQUE');
  });

  it('detects unsolvable boards without peer conflicts', () => {
    // Cell 0 has no candidate: row holds 1..8, column holds 9.
    const chars = EMPTY.split('');
    for (let i = 1; i <= 8; i++) {
      chars[i] = String(i);
    }
    chars[27] = '9';
    expect(analyzeUniqueness(chars.join(''))).toEqual({ status: 'NONE', solution: null });
  });

  it('rejects invalid boards', () => {
    expect(() => analyzeUniqueness('1'.repeat(81))).toThrow(InvalidBoardError);
  });
});
