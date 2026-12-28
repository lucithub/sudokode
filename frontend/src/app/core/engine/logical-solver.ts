import { CandidateGrid } from './candidate-grid';
import { detectConflicts } from './board-analysis';
import {
  BOARD_CELL_COUNT,
  DIFFICULTY_ORDER,
  TECHNIQUE_DIFFICULTY,
  TECHNIQUE_ORDER,
  assertValidPuzzleString,
  isBoardComplete,
  serializeBoard,
} from './board.model';
import type { CellValue, Difficulty, Digit, GameMode, Technique, UnitType } from './board.model';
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
  rowCells,
  rowOf,
  unitCells,
  unitMeta,
} from './units';

export interface HintRegion {
  readonly type: UnitType;
  readonly index: number;
  readonly cells: readonly number[];
}

export interface HintElimination {
  readonly cell: number;
  readonly digits: readonly Digit[];
}

export interface LogicalHint {
  readonly technique: Technique;
  readonly difficulty: Difficulty;
  readonly action: 'PLACEMENT' | 'ELIMINATION';
  readonly targetCell: number | null;
  readonly targetDigit: Digit | null;
  readonly eliminations: readonly HintElimination[];
  readonly region: HintRegion;
  readonly highlightCells: readonly number[];
  readonly digits: readonly Digit[];
  readonly explanation: string;
}

export interface LogicalSolveResult {
  readonly board: string;
  readonly solved: boolean;
  readonly steps: readonly LogicalHint[];
}

export interface GradeResult {
  readonly solved: boolean;
  readonly difficulty: Difficulty | null;
  readonly maxTechnique: Technique | null;
  readonly steps: readonly LogicalHint[];
}

export type HintResult =
  | { readonly kind: 'STEP'; readonly hint: LogicalHint }
  | { readonly kind: 'CONFLICT'; readonly conflictingCells: readonly number[] }
  | { readonly kind: 'SOLVED' }
  | { readonly kind: 'NO_LOGICAL_STEP' };

interface RawElimination {
  readonly cell: number;
  readonly mask: number;
}

type Detector = (cells: readonly CellValue[], grid: CandidateGrid) => LogicalHint | null;

interface DetectorEntry {
  readonly difficulty: Difficulty;
  readonly find: Detector;
}

const REGION_LABEL: Readonly<Record<UnitType, string>> = { ROW: 'Row', COL: 'Column', BOX: 'Box' };

const TECHNIQUE_LABEL: Readonly<Record<Technique, string>> = {
  NAKED_SINGLE: 'Naked Single',
  HIDDEN_SINGLE: 'Hidden Single',
  POINTING_PAIR: 'Pointing Pair',
  BOX_LINE_REDUCTION: 'Box/Line Reduction',
  NAKED_PAIR: 'Naked Pair',
  HIDDEN_PAIR: 'Hidden Pair',
  NAKED_TRIPLE: 'Naked Triple',
  HIDDEN_TRIPLE: 'Hidden Triple',
  X_WING: 'X-Wing',
};

function regionFor(type: UnitType, index: number): HintRegion {
  const cells =
    type === 'ROW' ? rowCells(index) : type === 'COL' ? colCells(index) : boxCells(index);
  return { type, index, cells };
}

function regionName(region: HintRegion): string {
  return `${REGION_LABEL[region.type]} ${region.index + 1}`;
}

function coords(cells: readonly number[]): string {
  return cells.map(formatCellCoord).join(', ');
}

function digitList(digits: readonly number[]): string {
  return digits.join(', ');
}

function describeEliminations(eliminations: readonly HintElimination[]): string {
  return eliminations
    .map((e) => `${digitList(e.digits)} from ${formatCellCoord(e.cell)}`)
    .join('; ');
}

function placementHint(
  technique: Technique,
  region: HintRegion,
  cell: number,
  digit: Digit,
  explanation: string,
): LogicalHint {
  return {
    technique,
    difficulty: TECHNIQUE_DIFFICULTY[technique],
    action: 'PLACEMENT',
    targetCell: cell,
    targetDigit: digit,
    eliminations: [],
    region,
    highlightCells: [cell],
    digits: [digit],
    explanation,
  };
}

function eliminationHint(
  technique: Technique,
  region: HintRegion,
  highlightCells: readonly number[],
  digits: readonly Digit[],
  raw: readonly RawElimination[],
  describe: (eliminationText: string) => string,
): LogicalHint {
  const eliminations: HintElimination[] = raw.map((e) => ({
    cell: e.cell,
    digits: maskToDigits(e.mask),
  }));
  return {
    technique,
    difficulty: TECHNIQUE_DIFFICULTY[technique],
    action: 'ELIMINATION',
    targetCell: null,
    targetDigit: null,
    eliminations,
    region,
    highlightCells,
    digits,
    explanation: describe(describeEliminations(eliminations)),
  };
}

function lowestDigit(mask: number): Digit {
  return (31 - Math.clz32(mask & -mask) + 1) as Digit;
}

// ---------------------------------------------------------------- detectors

const findNakedSingle: Detector = (cells, grid) => {
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    if (cells[cell] === 0 && grid.countCandidates(cell) === 1) {
      const digit = lowestDigit(grid.candidatesMask(cell));
      return placementHint(
        'NAKED_SINGLE',
        regionFor('ROW', rowOf(cell)),
        cell,
        digit,
        `Naked Single: ${formatCellCoord(cell)} has only one possible candidate left, ${digit}. Place ${digit} there.`,
      );
    }
  }
  return null;
};

const findHiddenSingle: Detector = (_cells, grid) => {
  for (let unit = 0; unit < 27; unit++) {
    const members = unitCells(unit);
    let seenOnce = 0;
    let seenMore = 0;
    for (const cell of members) {
      const mask = grid.candidatesMask(cell);
      seenMore |= seenOnce & mask;
      seenOnce |= mask;
    }
    const hiddenMask = seenOnce & ~seenMore;
    if (hiddenMask !== 0) {
      const bit = hiddenMask & -hiddenMask;
      const digit = lowestDigit(bit);
      for (const cell of members) {
        if ((grid.candidatesMask(cell) & bit) !== 0) {
          const meta = unitMeta(unit);
          const region = regionFor(meta.type, meta.index);
          return placementHint(
            'HIDDEN_SINGLE',
            region,
            cell,
            digit,
            `Hidden Single: in ${regionName(region)}, ${digit} can only go in ${formatCellCoord(cell)}. Place ${digit} there.`,
          );
        }
      }
    }
  }
  return null;
};

function collectCells(
  grid: CandidateGrid,
  cells: readonly number[],
  bit: number,
  keep: (cell: number) => boolean,
): RawElimination[] {
  const result: RawElimination[] = [];
  for (const cell of cells) {
    if (keep(cell) && (grid.candidatesMask(cell) & bit) !== 0) {
      result.push({ cell, mask: bit });
    }
  }
  return result;
}

function findPointing(grid: CandidateGrid): LogicalHint | null {
  for (let box = 0; box < 9; box++) {
    const members = boxCells(box);
    for (let digit = 1; digit <= 9; digit++) {
      const bit = digitMask(digit);
      let rowMask = 0;
      let colMask = 0;
      const holders: number[] = [];
      for (const cell of members) {
        if ((grid.candidatesMask(cell) & bit) !== 0) {
          holders.push(cell);
          rowMask |= 1 << rowOf(cell);
          colMask |= 1 << colOf(cell);
        }
      }
      if (holders.length < 2) {
        continue;
      }
      const lines: { type: UnitType; index: number; mask: number }[] = [
        { type: 'ROW', index: 31 - Math.clz32(rowMask), mask: rowMask },
        { type: 'COL', index: 31 - Math.clz32(colMask), mask: colMask },
      ];
      for (const line of lines) {
        if (bitCount(line.mask) !== 1) {
          continue;
        }
        const lineRegion = regionFor(line.type, line.index);
        const raw = collectCells(grid, lineRegion.cells, bit, (cell) => boxOf(cell) !== box);
        if (raw.length > 0) {
          return eliminationHint(
            'POINTING_PAIR',
            regionFor('BOX', box),
            holders,
            [digit as Digit],
            raw,
            (text) =>
              `Pointing Pair: in Box ${box + 1}, ${digit} is confined to ${regionName(lineRegion)} (${coords(holders)}), so it cannot appear elsewhere in ${regionName(lineRegion)}. Remove ${text}.`,
          );
        }
      }
    }
  }
  return null;
}

function findBoxLineReduction(grid: CandidateGrid): LogicalHint | null {
  for (let line = 0; line < 18; line++) {
    const members = unitCells(line);
    const meta = unitMeta(line);
    for (let digit = 1; digit <= 9; digit++) {
      const bit = digitMask(digit);
      let boxMask = 0;
      const holders: number[] = [];
      for (const cell of members) {
        if ((grid.candidatesMask(cell) & bit) !== 0) {
          holders.push(cell);
          boxMask |= 1 << boxOf(cell);
        }
      }
      if (holders.length >= 2 && bitCount(boxMask) === 1) {
        const box = 31 - Math.clz32(boxMask);
        const lineRegion = regionFor(meta.type, meta.index);
        const raw = collectCells(grid, boxCells(box), bit, (cell) =>
          meta.type === 'ROW' ? rowOf(cell) !== meta.index : colOf(cell) !== meta.index,
        );
        if (raw.length > 0) {
          return eliminationHint(
            'BOX_LINE_REDUCTION',
            lineRegion,
            holders,
            [digit as Digit],
            raw,
            (text) =>
              `Box/Line Reduction: in ${regionName(lineRegion)}, ${digit} is confined to Box ${box + 1} (${coords(holders)}), so it cannot appear elsewhere in Box ${box + 1}. Remove ${text}.`,
          );
        }
      }
    }
  }
  return null;
}

const findLockedCandidates: Detector = (_cells, grid) =>
  findPointing(grid) ?? findBoxLineReduction(grid);

function nakedSubsetDetector(size: 2 | 3): Detector {
  const technique: Technique = size === 2 ? 'NAKED_PAIR' : 'NAKED_TRIPLE';
  return (_cells, grid) => {
    for (let unit = 0; unit < 27; unit++) {
      const members = unitCells(unit);
      const eligible: number[] = [];
      for (let pos = 0; pos < 9; pos++) {
        const count = grid.countCandidates(members[pos]);
        if (count >= 2 && count <= size) {
          eligible.push(pos);
        }
      }
      if (eligible.length < size) {
        continue;
      }
      const search = (
        start: number,
        depth: number,
        union: number,
        chosen: number,
      ): LogicalHint | null => {
        if (depth === size) {
          if (bitCount(union) !== size) {
            return null;
          }
          const raw: RawElimination[] = [];
          for (let pos = 0; pos < 9; pos++) {
            if ((chosen & (1 << pos)) !== 0) {
              continue;
            }
            const overlap = grid.candidatesMask(members[pos]) & union;
            if (overlap !== 0) {
              raw.push({ cell: members[pos], mask: overlap });
            }
          }
          if (raw.length === 0) {
            return null;
          }
          const meta = unitMeta(unit);
          const region = regionFor(meta.type, meta.index);
          const subset = members.filter((_, pos) => (chosen & (1 << pos)) !== 0);
          const digits = maskToDigits(union);
          return eliminationHint(
            technique,
            region,
            subset,
            digits,
            raw,
            (text) =>
              `${TECHNIQUE_LABEL[technique]}: ${coords(subset)} in ${regionName(region)} contain only the candidates ${digitList(digits)} between them, so those digits cannot appear in any other cell of ${regionName(region)}. Remove ${text}.`,
          );
        }
        for (let idx = start; idx <= eligible.length - (size - depth); idx++) {
          const pos = eligible[idx];
          const nextUnion = union | grid.candidatesMask(members[pos]);
          if (bitCount(nextUnion) > size) {
            continue;
          }
          const found = search(idx + 1, depth + 1, nextUnion, chosen | (1 << pos));
          if (found) {
            return found;
          }
        }
        return null;
      };
      const step = search(0, 0, 0, 0);
      if (step) {
        return step;
      }
    }
    return null;
  };
}

function hiddenSubsetDetector(size: 2 | 3): Detector {
  const technique: Technique = size === 2 ? 'HIDDEN_PAIR' : 'HIDDEN_TRIPLE';
  return (_cells, grid) => {
    for (let unit = 0; unit < 27; unit++) {
      const members = unitCells(unit);
      const digitPos = new Array<number>(9).fill(0);
      for (let pos = 0; pos < 9; pos++) {
        let mask = grid.candidatesMask(members[pos]);
        while (mask !== 0) {
          const bit = mask & -mask;
          mask ^= bit;
          digitPos[31 - Math.clz32(bit)] |= 1 << pos;
        }
      }
      const eligible: number[] = [];
      for (let d = 0; d < 9; d++) {
        const count = bitCount(digitPos[d]);
        if (count >= 2 && count <= size) {
          eligible.push(d);
        }
      }
      if (eligible.length < size) {
        continue;
      }
      const search = (
        start: number,
        depth: number,
        posMask: number,
        dMask: number,
      ): LogicalHint | null => {
        if (depth === size) {
          if (bitCount(posMask) !== size) {
            return null;
          }
          const raw: RawElimination[] = [];
          const subset: number[] = [];
          for (let pos = 0; pos < 9; pos++) {
            if ((posMask & (1 << pos)) === 0) {
              continue;
            }
            subset.push(members[pos]);
            const toRemove = grid.candidatesMask(members[pos]) & ~dMask;
            if (toRemove !== 0) {
              raw.push({ cell: members[pos], mask: toRemove });
            }
          }
          if (raw.length === 0) {
            return null;
          }
          const meta = unitMeta(unit);
          const region = regionFor(meta.type, meta.index);
          const digits = maskToDigits(dMask);
          return eliminationHint(
            technique,
            region,
            subset,
            digits,
            raw,
            (text) =>
              `${TECHNIQUE_LABEL[technique]}: in ${regionName(region)}, the digits ${digitList(digits)} appear only in ${coords(subset)}, so those cells can hold nothing else. Remove ${text}.`,
          );
        }
        for (let idx = start; idx <= eligible.length - (size - depth); idx++) {
          const d = eligible[idx];
          const nextPos = posMask | digitPos[d];
          if (bitCount(nextPos) > size) {
            continue;
          }
          const found = search(idx + 1, depth + 1, nextPos, dMask | (1 << d));
          if (found) {
            return found;
          }
        }
        return null;
      };
      const step = search(0, 0, 0, 0);
      if (step) {
        return step;
      }
    }
    return null;
  };
}

function findXWingIn(grid: CandidateGrid, digit: number, byRow: boolean): LogicalHint | null {
  const bit = digitMask(digit);
  const cellAt = (primary: number, secondary: number): number =>
    byRow ? cellOf(primary, secondary) : cellOf(secondary, primary);
  const lineMasks: number[] = [];
  for (let primary = 0; primary < 9; primary++) {
    let mask = 0;
    for (let secondary = 0; secondary < 9; secondary++) {
      if ((grid.candidatesMask(cellAt(primary, secondary)) & bit) !== 0) {
        mask |= 1 << secondary;
      }
    }
    lineMasks.push(mask);
  }
  for (let p1 = 0; p1 < 9; p1++) {
    const mask = lineMasks[p1];
    if (bitCount(mask) !== 2) {
      continue;
    }
    for (let p2 = p1 + 1; p2 < 9; p2++) {
      if (lineMasks[p2] !== mask) {
        continue;
      }
      const s1 = 31 - Math.clz32(mask & -mask);
      const s2 = 31 - Math.clz32(mask ^ (1 << s1));
      const raw: RawElimination[] = [];
      for (let p = 0; p < 9; p++) {
        if (p === p1 || p === p2) {
          continue;
        }
        for (const s of [s1, s2]) {
          const cell = cellAt(p, s);
          if ((grid.candidatesMask(cell) & bit) !== 0) {
            raw.push({ cell, mask: bit });
          }
        }
      }
      if (raw.length > 0) {
        const corners = [cellAt(p1, s1), cellAt(p1, s2), cellAt(p2, s1), cellAt(p2, s2)];
        const lineType: UnitType = byRow ? 'ROW' : 'COL';
        const crossType: UnitType = byRow ? 'COL' : 'ROW';
        const lineName = REGION_LABEL[lineType];
        const crossName = REGION_LABEL[crossType];
        return eliminationHint(
          'X_WING',
          regionFor(lineType, p1),
          corners,
          [digit as Digit],
          raw,
          (text) =>
            `X-Wing: ${digit} appears in only two cells in ${lineName} ${p1 + 1} and ${lineName} ${p2 + 1}, both in ${crossName} ${s1 + 1} and ${crossName} ${s2 + 1} (${coords(corners)}), so ${digit} cannot appear elsewhere in those ${crossName.toLowerCase()}s. Remove ${text}.`,
        );
      }
    }
  }
  return null;
}

const findXWing: Detector = (_cells, grid) => {
  for (let digit = 1; digit <= 9; digit++) {
    const rowStep = findXWingIn(grid, digit, true);
    if (rowStep) {
      return rowStep;
    }
    const colStep = findXWingIn(grid, digit, false);
    if (colStep) {
      return colStep;
    }
  }
  return null;
};

/** Detector priority order identical to the backend `LogicalSolver`. */
const DETECTORS: readonly DetectorEntry[] = [
  { difficulty: 'EASY', find: findNakedSingle },
  { difficulty: 'MEDIUM', find: findHiddenSingle },
  { difficulty: 'HARD', find: findLockedCandidates },
  { difficulty: 'HARD', find: nakedSubsetDetector(2) },
  { difficulty: 'HARD', find: hiddenSubsetDetector(2) },
  { difficulty: 'EXPERT', find: nakedSubsetDetector(3) },
  { difficulty: 'EXPERT', find: hiddenSubsetDetector(3) },
  { difficulty: 'EXPERT', find: findXWing },
];

function findNextStep(
  cells: readonly CellValue[],
  grid: CandidateGrid,
  maxDifficulty?: Difficulty,
): LogicalHint | null {
  for (const detector of DETECTORS) {
    if (maxDifficulty && DIFFICULTY_ORDER[detector.difficulty] > DIFFICULTY_ORDER[maxDifficulty]) {
      break;
    }
    const step = detector.find(cells, grid);
    if (step) {
      return step;
    }
  }
  return null;
}

function hasContradiction(cells: readonly CellValue[], grid: CandidateGrid): boolean {
  for (let cell = 0; cell < BOARD_CELL_COUNT; cell++) {
    if (cells[cell] === 0 && grid.countCandidates(cell) === 0) {
      return true;
    }
  }
  return false;
}

export function solveLogically(
  boardString: string,
  maxDifficulty?: Difficulty,
): LogicalSolveResult {
  const cells: CellValue[] = [...assertValidPuzzleString(boardString)];
  const grid = new CandidateGrid(cells);
  const steps: LogicalHint[] = [];

  while (cells.includes(0)) {
    if (hasContradiction(cells, grid)) {
      return { board: serializeBoard(cells), solved: false, steps };
    }
    const step = findNextStep(cells, grid, maxDifficulty);
    if (!step) {
      return { board: serializeBoard(cells), solved: false, steps };
    }
    if (step.targetCell !== null && step.targetDigit !== null) {
      cells[step.targetCell] = step.targetDigit;
      grid.place(step.targetCell, step.targetDigit);
    } else {
      for (const elimination of step.eliminations) {
        grid.eliminateMask(elimination.cell, digitsToMask(elimination.digits));
      }
    }
    steps.push(step);
  }
  return { board: serializeBoard(cells), solved: true, steps };
}

export function gradeDifficulty(boardString: string): GradeResult {
  const result = solveLogically(boardString);
  let peak: Technique | null = null;
  for (const step of result.steps) {
    if (peak === null || TECHNIQUE_ORDER.indexOf(step.technique) > TECHNIQUE_ORDER.indexOf(peak)) {
      peak = step.technique;
    }
  }
  if (!result.solved) {
    return { solved: false, difficulty: null, maxTechnique: null, steps: result.steps };
  }
  if (peak === null) {
    return { solved: true, difficulty: 'EASY', maxTechnique: null, steps: result.steps };
  }
  return {
    solved: true,
    difficulty: TECHNIQUE_DIFFICULTY[peak],
    maxTechnique: peak,
    steps: result.steps,
  };
}

/** Reasoned Logical Hint (Casual only): the next deduction with its region, cells and explanation. */
export function generateLogicalHint(
  cells: readonly CellValue[],
  options?: { readonly mode?: GameMode },
): HintResult {
  if (options?.mode !== undefined && options.mode !== 'CASUAL') {
    throw new Error('Logical hints are only available in CASUAL mode');
  }
  const report = detectConflicts(cells);
  if (report.hasConflicts) {
    return {
      kind: 'CONFLICT',
      conflictingCells: [...report.conflictingCells].sort((a, b) => a - b),
    };
  }
  if (isBoardComplete(cells)) {
    return { kind: 'SOLVED' };
  }
  const grid = new CandidateGrid(cells);
  if (hasContradiction(cells, grid)) {
    return { kind: 'NO_LOGICAL_STEP' };
  }
  const hint = findNextStep(cells, grid);
  return hint ? { kind: 'STEP', hint } : { kind: 'NO_LOGICAL_STEP' };
}
