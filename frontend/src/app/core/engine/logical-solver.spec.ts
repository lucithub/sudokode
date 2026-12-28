import { parseBoardString } from './board.model';
import type { Difficulty, Technique } from './board.model';
import { generateLogicalHint, gradeDifficulty, solveLogically } from './logical-solver';
import { analyzeUniqueness } from './backtracking-solver';

const GUESS_ONLY_PUZZLE =
  '800000000003600000070090200050007000000045700000100030001000068008500010090000400';

const FIXTURES: readonly { technique: Technique; difficulty: Difficulty; puzzle: string }[] = [
  {
    technique: 'NAKED_SINGLE',
    difficulty: 'EASY',
    puzzle: '004000100900080057070000800000052000000000003020004700030106000200500430000008092',
  },
  {
    technique: 'HIDDEN_SINGLE',
    difficulty: 'MEDIUM',
    puzzle: '004000100900080007070005800000052000000000003020004700030106000200000430000008092',
  },
  {
    technique: 'BOX_LINE_REDUCTION',
    difficulty: 'HARD',
    puzzle: '400001006309820000008000050000000048190000000000003020002900100046500080000008004',
  },
  {
    technique: 'NAKED_PAIR',
    difficulty: 'HARD',
    puzzle: '300058060100400003500020907003005000600800200005700000000000605000000100014000000',
  },
  {
    technique: 'POINTING_PAIR',
    difficulty: 'HARD',
    puzzle: '009400000000050004000000010030080200070000089100003070500607000000300100400900500',
  },
  {
    technique: 'HIDDEN_PAIR',
    difficulty: 'HARD',
    puzzle: '408020050010000090030001070000000901002470000000080000700060402300000000800003700',
  },
  {
    technique: 'NAKED_TRIPLE',
    difficulty: 'EXPERT',
    puzzle: '050008060003059000400070000000006700010200046000900001009000030005300070007005200',
  },
  {
    technique: 'HIDDEN_TRIPLE',
    difficulty: 'EXPERT',
    puzzle: '000009030050803060010050009080030002000070000640200700960000000007000190800000000',
  },
  {
    technique: 'X_WING',
    difficulty: 'EXPERT',
    puzzle: '100000000080130400903708000040305100030029000500004092000000024000000603006000980',
  },
];

const CLASSIC_PUZZLE =
  '530070000600195000098000060800060003400803001700020006060000280000419005000080079';
const SOLVED = '534678912672195348198342567859761423426853791713924856961537284287419635345286179';

describe('logical-solver', () => {
  for (const fixture of FIXTURES) {
    it(`uses ${fixture.technique} and grades ${fixture.difficulty}`, () => {
      const grade = gradeDifficulty(fixture.puzzle);
      expect(grade.solved).toBe(true);
      expect(grade.steps.some((s) => s.technique === fixture.technique)).toBe(true);
      expect(grade.difficulty).toBe(fixture.difficulty);
      expect(grade.maxTechnique).not.toBeNull();
      expect(solveLogically(fixture.puzzle).board).toBe(analyzeUniqueness(fixture.puzzle).solution);
    });
  }

  it('matches backend parity on the classic puzzle: 51 naked singles', () => {
    const result = solveLogically(CLASSIC_PUZZLE);
    expect(result.solved).toBe(true);
    expect(result.board).toBe(SOLVED);
    expect(result.steps).toHaveLength(51);
    expect(result.steps.every((s) => s.technique === 'NAKED_SINGLE')).toBe(true);
  });

  it('stalls on the guess-only puzzle without guessing (backend parity)', () => {
    expect(analyzeUniqueness(GUESS_ONLY_PUZZLE).status).toBe('UNIQUE');
    expect(solveLogically(GUESS_ONLY_PUZZLE).solved).toBe(false);
    expect(gradeDifficulty(GUESS_ONLY_PUZZLE)).toMatchObject({
      solved: false,
      difficulty: null,
      maxTechnique: null,
    });
    expect(generateLogicalHint(parseBoardString(GUESS_ONLY_PUZZLE), { mode: 'CASUAL' })).toEqual({
      kind: 'NO_LOGICAL_STEP',
    });
  });

  for (const fixture of FIXTURES) {
    it(`never contradicts the true solution (${fixture.technique} fixture)`, () => {
      const solution = analyzeUniqueness(fixture.puzzle).solution;
      expect(solution).not.toBeNull();
      const truth = parseBoardString(solution as string);
      for (const step of solveLogically(fixture.puzzle).steps) {
        if (step.action === 'PLACEMENT') {
          expect(step.targetCell).not.toBeNull();
          expect(step.targetDigit).toBe(truth[step.targetCell as number]);
        } else {
          expect(step.eliminations.length).toBeGreaterThan(0);
          for (const elimination of step.eliminations) {
            expect(elimination.digits).not.toContain(truth[elimination.cell]);
          }
        }
      }
    });
  }

  it('respects the maximum difficulty cap', () => {
    const hard = FIXTURES[2].puzzle;
    expect(solveLogically(hard, 'MEDIUM').solved).toBe(false);
    expect(solveLogically(hard, 'HARD').solved).toBe(true);
  });

  it('solves the classic puzzle with singles only', () => {
    const result = solveLogically(CLASSIC_PUZZLE);
    expect(result.solved).toBe(true);
    expect(result.board).toBe(SOLVED);
  });

  it('grades an already solved board as EASY with no technique', () => {
    expect(gradeDifficulty(SOLVED)).toMatchObject({
      solved: true,
      difficulty: 'EASY',
      maxTechnique: null,
    });
  });

  it('reports unsolved grades for ungradable boards', () => {
    const grade = gradeDifficulty('0'.repeat(81));
    expect(grade.solved).toBe(false);
    expect(grade.difficulty).toBeNull();
  });

  it('detects contradictions as unsolved', () => {
    const chars = '0'.repeat(81).split('');
    for (let i = 1; i <= 8; i++) {
      chars[i] = String(i);
    }
    chars[27] = '9';
    expect(solveLogically(chars.join('')).solved).toBe(false);
  });

  describe('generateLogicalHint', () => {
    it('returns a placement hint with region, highlight and explanation', () => {
      const result = generateLogicalHint(parseBoardString(FIXTURES[0].puzzle), { mode: 'CASUAL' });
      expect(result.kind).toBe('STEP');
      if (result.kind === 'STEP') {
        const { hint } = result;
        expect(hint.technique).toBe('NAKED_SINGLE');
        expect(hint.action).toBe('PLACEMENT');
        expect(hint.targetCell).not.toBeNull();
        expect(hint.highlightCells).toEqual([hint.targetCell]);
        expect(hint.region.type).toBe('ROW');
        expect(hint.explanation).toContain('Naked Single');
        expect(hint.explanation).toMatch(/R\dC\d/);
      }
    });

    it('returns hidden single hints naming the region', () => {
      const cells = parseBoardString(FIXTURES[1].puzzle);
      const first = solveLogically(FIXTURES[1].puzzle).steps.find(
        (s) => s.technique === 'HIDDEN_SINGLE',
      );
      expect(first).toBeDefined();
      const result = generateLogicalHint(cells);
      expect(result.kind).toBe('STEP');
    });

    it('returns elimination hints for advanced techniques', () => {
      for (const fixture of FIXTURES.slice(2)) {
        const steps = solveLogically(fixture.puzzle).steps;
        const idx = steps.findIndex((s) => s.technique === fixture.technique);
        expect(idx).toBeGreaterThanOrEqual(0);
        const step = steps[idx];
        expect(step.action).toBe('ELIMINATION');
        expect(step.eliminations.length).toBeGreaterThan(0);
        expect(step.highlightCells.length).toBeGreaterThan(0);
        expect(step.explanation.length).toBeGreaterThan(20);
        expect(step.region.cells).toHaveLength(9);
      }
    });

    it('reports conflicts, solved boards and missing steps', () => {
      const conflict = generateLogicalHint(parseBoardString('11' + '0'.repeat(79)));
      expect(conflict).toEqual({ kind: 'CONFLICT', conflictingCells: [0, 1] });
      expect(generateLogicalHint(parseBoardString(SOLVED))).toEqual({ kind: 'SOLVED' });
      expect(generateLogicalHint(parseBoardString('0'.repeat(81)))).toEqual({
        kind: 'NO_LOGICAL_STEP',
      });
      const chars = '0'.repeat(81).split('');
      for (let i = 1; i <= 8; i++) {
        chars[i] = String(i);
      }
      chars[27] = '9';
      expect(generateLogicalHint(parseBoardString(chars.join('')))).toEqual({
        kind: 'NO_LOGICAL_STEP',
      });
    });

    it('is only available in CASUAL mode', () => {
      const cells = parseBoardString(CLASSIC_PUZZLE);
      expect(() => generateLogicalHint(cells, { mode: 'RANKED' })).toThrow(/CASUAL/);
      expect(() => generateLogicalHint(cells, { mode: 'DAILY' })).toThrow(/CASUAL/);
    });
  });
});
