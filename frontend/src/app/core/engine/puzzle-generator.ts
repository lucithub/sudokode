import { analyzeUniqueness } from './backtracking-solver';
import { ALL_DIGITS_MASK, BOARD_CELL_COUNT } from './board.model';
import type { Difficulty, Technique } from './board.model';
import { gradeDifficulty, solveLogically } from './logical-solver';
import { bitCount, boxOf, colOf, rowOf } from './units';

export const DEFAULT_MAX_GENERATION_ATTEMPTS = 500;

export class PuzzleGenerationError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'PuzzleGenerationError';
  }
}

export interface GeneratedCasualPuzzle {
  readonly puzzle: string;
  readonly solution: string;
  readonly difficulty: Difficulty;
  readonly maxTechnique: Technique;
  readonly clueCount: number;
  readonly seed: number;
}

export function createMulberry32(seed: number): () => number {
  let state = seed >>> 0;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let t = state;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function shuffle(values: number[], random: () => number): void {
  for (let i = values.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1));
    const tmp = values[i];
    values[i] = values[j];
    values[j] = tmp;
  }
}

function fillBoard(
  digits: number[],
  rows: number[],
  cols: number[],
  boxes: number[],
  random: () => number,
): boolean {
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
      return false;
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
    return true;
  }
  const choices: number[] = [];
  for (let d = 0; d < 9; d++) {
    if ((bestMask & (1 << d)) !== 0) {
      choices.push(d + 1);
    }
  }
  shuffle(choices, random);
  const r = rowOf(bestCell);
  const c = colOf(bestCell);
  const b = boxOf(bestCell);
  for (const digit of choices) {
    const bit = 1 << (digit - 1);
    digits[bestCell] = digit;
    rows[r] |= bit;
    cols[c] |= bit;
    boxes[b] |= bit;
    if (fillBoard(digits, rows, cols, boxes, random)) {
      return true;
    }
    digits[bestCell] = 0;
    rows[r] ^= bit;
    cols[c] ^= bit;
    boxes[b] ^= bit;
  }
  return false;
}

function synthesizeSolvedBoard(random: () => number): string {
  const digits = new Array<number>(BOARD_CELL_COUNT).fill(0);
  fillBoard(
    digits,
    new Array<number>(9).fill(0),
    new Array<number>(9).fill(0),
    new Array<number>(9).fill(0),
    random,
  );
  return digits.join('');
}

function digPuzzle(solution: string, target: Difficulty, random: () => number): string {
  const order = Array.from({ length: BOARD_CELL_COUNT }, (_, i) => i);
  shuffle(order, random);
  let current = solution;
  for (const cell of order) {
    const candidate = current.slice(0, cell) + '0' + current.slice(cell + 1);
    if (
      analyzeUniqueness(candidate).status === 'UNIQUE' &&
      solveLogically(candidate, target).solved
    ) {
      current = candidate;
    }
  }
  return current;
}

/** Offline Casual generator: unique-solution puzzle graded to exactly the requested difficulty. */
export function generateCasualPuzzle(
  difficulty: Difficulty,
  options?: { readonly seed?: number; readonly maxAttempts?: number },
): GeneratedCasualPuzzle {
  const seed = options?.seed ?? Math.floor(Math.random() * 0xffffffff);
  const maxAttempts = options?.maxAttempts ?? DEFAULT_MAX_GENERATION_ATTEMPTS;
  const random = createMulberry32(seed);
  for (let attempt = 0; attempt < maxAttempts; attempt++) {
    const solution = synthesizeSolvedBoard(random);
    const puzzle = digPuzzle(solution, difficulty, random);
    const grade = gradeDifficulty(puzzle);
    if (grade.solved && grade.difficulty === difficulty && grade.maxTechnique !== null) {
      return {
        puzzle,
        solution,
        difficulty,
        maxTechnique: grade.maxTechnique,
        clueCount: puzzle.split('').filter((ch) => ch !== '0').length,
        seed,
      };
    }
  }
  throw new PuzzleGenerationError(
    `Failed to generate ${difficulty} puzzle within ${maxAttempts} attempts`,
  );
}
