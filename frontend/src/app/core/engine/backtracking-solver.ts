import { ALL_DIGITS_MASK, BOARD_CELL_COUNT, assertValidPuzzleString } from './board.model';
import { bitCount, boxOf, colOf, rowOf } from './units';

export type SolutionStatus = 'NONE' | 'UNIQUE' | 'MULTIPLE';

export interface UniquenessResult {
  readonly status: SolutionStatus;
  readonly solution: string | null;
}

interface SearchState {
  readonly digits: number[];
  readonly rows: number[];
  readonly cols: number[];
  readonly boxes: number[];
  firstSolution: string | null;
}

function search(state: SearchState, found: number): number {
  const { digits, rows, cols, boxes } = state;
  let bestCell = -1;
  let bestMask = 0;
  let bestCount = 10;

  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    if (digits[cell] !== 0) {
      continue;
    }
    const used = rows[rowOf(cell)] | cols[colOf(cell)] | boxes[boxOf(cell)];
    const mask = ALL_DIGITS_MASK & ~used;
    const count = bitCount(mask);
    if (count === 0) {
      return found;
    }
    if (count < bestCount) {
      bestCount = count;
      bestCell = cell;
      bestMask = mask;
      if (count === 1) {
        break;
      }
    }
  }

  if (bestCell === -1) {
    if (found === 0) {
      state.firstSolution = digits.join('');
    }
    return found + 1;
  }

  const r = rowOf(bestCell);
  const c = colOf(bestCell);
  const b = boxOf(bestCell);
  let remaining = bestMask;
  let result = found;
  while (remaining !== 0) {
    const bit = remaining & -remaining;
    remaining ^= bit;
    digits[bestCell] = 31 - Math.clz32(bit) + 1;
    rows[r] |= bit;
    cols[c] |= bit;
    boxes[b] |= bit;

    result = search(state, result);

    digits[bestCell] = 0;
    rows[r] ^= bit;
    cols[c] ^= bit;
    boxes[b] ^= bit;

    if (result >= 2) {
      return result;
    }
  }
  return result;
}

/** MRV backtracking uniqueness verifier; stops as soon as two solutions are found. */
export function analyzeUniqueness(boardString: string): UniquenessResult {
  const parsed = assertValidPuzzleString(boardString);
  const state: SearchState = {
    digits: new Array<number>(BOARD_CELL_COUNT).fill(0),
    rows: new Array<number>(9).fill(0),
    cols: new Array<number>(9).fill(0),
    boxes: new Array<number>(9).fill(0),
    firstSolution: null,
  };
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    const digit = parsed[cell];
    if (digit !== 0) {
      const bit = 1 << (digit - 1);
      state.digits[cell] = digit;
      state.rows[rowOf(cell)] |= bit;
      state.cols[colOf(cell)] |= bit;
      state.boxes[boxOf(cell)] |= bit;
    }
  }
  const count = search(state, 0);
  if (count === 0) {
    return { status: 'NONE', solution: null };
  }
  if (count === 1) {
    return { status: 'UNIQUE', solution: state.firstSolution };
  }
  return { status: 'MULTIPLE', solution: null };
}
