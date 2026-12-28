import { analyzeUniqueness } from './backtracking-solver';
import { assertValidPuzzleString } from './board.model';
import type { Difficulty } from './board.model';
import { gradeDifficulty } from './logical-solver';
import { PuzzleGenerationError, createMulberry32, generateCasualPuzzle } from './puzzle-generator';

describe('puzzle-generator', () => {
  const cases: readonly { difficulty: Difficulty; seed: number }[] = [
    { difficulty: 'EASY', seed: 1 },
    { difficulty: 'MEDIUM', seed: 1 },
    { difficulty: 'HARD', seed: 2 },
    { difficulty: 'EXPERT', seed: 3 },
  ];

  for (const { difficulty, seed } of cases) {
    it(`generates a unique ${difficulty} puzzle deterministically`, () => {
      const generated = generateCasualPuzzle(difficulty, { seed, maxAttempts: 100 });
      assertValidPuzzleString(generated.puzzle);
      expect(generated.difficulty).toBe(difficulty);
      expect(generated.seed).toBe(seed);
      expect(analyzeUniqueness(generated.puzzle)).toEqual({
        status: 'UNIQUE',
        solution: generated.solution,
      });
      expect(gradeDifficulty(generated.puzzle).difficulty).toBe(difficulty);
      expect(generated.clueCount).toBe(generated.puzzle.replace(/0/g, '').length);
      expect(generateCasualPuzzle(difficulty, { seed, maxAttempts: 100 })).toEqual(generated);
    }, 120_000);
  }

  it('works without explicit options', () => {
    expect(generateCasualPuzzle('EASY').puzzle).toHaveLength(81);
  });

  it('throws when attempts are exhausted', () => {
    expect(() => generateCasualPuzzle('EXPERT', { seed: 1, maxAttempts: 1 })).toThrow(
      PuzzleGenerationError,
    );
  });

  it('createMulberry32 is deterministic and in [0, 1)', () => {
    const a = createMulberry32(42);
    const b = createMulberry32(42);
    for (let i = 0; i < 20; i++) {
      const value = a();
      expect(value).toBe(b());
      expect(value).toBeGreaterThanOrEqual(0);
      expect(value).toBeLessThan(1);
    }
  });
});
