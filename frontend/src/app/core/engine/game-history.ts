import {
  ALL_DIGITS_MASK,
  BOARD_CELL_COUNT,
  InvalidBoardError,
  assertValidPuzzleString,
  parseBoardString,
  serializeBoard,
} from './board.model';
import type { CellValue, Digit } from './board.model';
import {
  autoPruneNotesForPlacement,
  clearCellNotes,
  computeAutoCandidates,
  createEmptyNotes,
  toggleNote,
} from './smart-notes';
import type { NotesGrid, PrunedNoteEntry } from './smart-notes';
import { digitMask, digitsToMask } from './units';

export type HistoryCommand =
  | {
      readonly type: 'SET_DIGIT';
      readonly cell: number;
      readonly prevDigit: CellValue;
      readonly nextDigit: Digit;
      readonly prevCellNotes: number;
      readonly prunedPeers: readonly PrunedNoteEntry[];
    }
  | {
      readonly type: 'CLEAR_CELL';
      readonly cell: number;
      readonly prevDigit: CellValue;
      readonly prevCellNotes: number;
    }
  | {
      readonly type: 'TOGGLE_NOTE';
      readonly cell: number;
      readonly digit: Digit;
      readonly added: boolean;
    }
  | {
      readonly type: 'FILL_AUTO_NOTES';
      readonly prevNotes: readonly number[];
      readonly nextNotes: readonly number[];
    }
  | {
      readonly type: 'APPLY_NOTE_ELIMINATIONS';
      readonly eliminations: readonly { readonly cell: number; readonly removedMask: number }[];
    };

export interface HistoryStack {
  readonly past: readonly HistoryCommand[];
  readonly future: readonly HistoryCommand[];
}

export interface BoardSessionState {
  readonly initialBoard: string;
  readonly cells: readonly CellValue[];
  readonly notes: NotesGrid;
  readonly history: HistoryStack;
}

export interface SerializedBoardSession {
  readonly version: 1;
  readonly initialBoard: string;
  readonly currentBoard: string;
  readonly notes: readonly number[];
  readonly history: HistoryStack;
}

export interface NoteElimination {
  readonly cell: number;
  readonly digits: readonly Digit[];
}

export function createBoardSession(initialBoard: string): BoardSessionState {
  const cells = assertValidPuzzleString(initialBoard);
  return { initialBoard, cells, notes: createEmptyNotes(), history: { past: [], future: [] } };
}

export function isGivenCell(state: BoardSessionState, cell: number): boolean {
  return state.initialBoard.charAt(cell) !== '0';
}

function withCell(cells: readonly CellValue[], cell: number, value: CellValue): CellValue[] {
  const next = [...cells];
  next[cell] = value;
  return next;
}

function commit(
  state: BoardSessionState,
  command: HistoryCommand,
  cells: readonly CellValue[],
  notes: NotesGrid,
) {
  return {
    initialBoard: state.initialBoard,
    cells,
    notes,
    history: { past: [...state.history.past, command], future: [] },
  } satisfies BoardSessionState;
}

export function placeDigit(
  state: BoardSessionState,
  cell: number,
  digit: Digit,
  options?: { readonly autoPrune?: boolean },
): BoardSessionState {
  if (isGivenCell(state, cell) || state.cells[cell] === digit) {
    return state;
  }
  const autoPrune = options?.autoPrune ?? true;
  const prevCellNotes = state.notes[cell];
  let notes: NotesGrid;
  let prunedPeers: readonly PrunedNoteEntry[] = [];
  if (autoPrune) {
    const result = autoPruneNotesForPlacement(state.notes, cell, digit);
    notes = result.notes;
    prunedPeers = result.prunedPeers;
  } else {
    notes = clearCellNotes(state.notes, cell);
  }
  const command: HistoryCommand = {
    type: 'SET_DIGIT',
    cell,
    prevDigit: state.cells[cell],
    nextDigit: digit,
    prevCellNotes,
    prunedPeers,
  };
  return commit(state, command, withCell(state.cells, cell, digit), notes);
}

export function clearCell(state: BoardSessionState, cell: number): BoardSessionState {
  if (isGivenCell(state, cell) || (state.cells[cell] === 0 && state.notes[cell] === 0)) {
    return state;
  }
  const command: HistoryCommand = {
    type: 'CLEAR_CELL',
    cell,
    prevDigit: state.cells[cell],
    prevCellNotes: state.notes[cell],
  };
  return commit(state, command, withCell(state.cells, cell, 0), clearCellNotes(state.notes, cell));
}

export function toggleCellNote(
  state: BoardSessionState,
  cell: number,
  digit: Digit,
): BoardSessionState {
  if (isGivenCell(state, cell) || state.cells[cell] !== 0) {
    return state;
  }
  const added = (state.notes[cell] & digitMask(digit)) === 0;
  const command: HistoryCommand = { type: 'TOGGLE_NOTE', cell, digit, added };
  return commit(state, command, state.cells, toggleNote(state.notes, cell, digit));
}

export function fillAutoNotes(state: BoardSessionState): BoardSessionState {
  const nextNotes = computeAutoCandidates(state.cells);
  if (nextNotes.every((mask, i) => mask === state.notes[i])) {
    return state;
  }
  const command: HistoryCommand = {
    type: 'FILL_AUTO_NOTES',
    prevNotes: [...state.notes],
    nextNotes: [...nextNotes],
  };
  return commit(state, command, state.cells, nextNotes);
}

export function applyNoteEliminations(
  state: BoardSessionState,
  eliminations: readonly NoteElimination[],
): BoardSessionState {
  const notes = [...state.notes];
  const applied: { cell: number; removedMask: number }[] = [];
  for (const elimination of eliminations) {
    const removedMask = notes[elimination.cell] & digitsToMask(elimination.digits);
    if (removedMask !== 0) {
      notes[elimination.cell] &= ~removedMask;
      applied.push({ cell: elimination.cell, removedMask });
    }
  }
  if (applied.length === 0) {
    return state;
  }
  return commit(
    state,
    { type: 'APPLY_NOTE_ELIMINATIONS', eliminations: applied },
    state.cells,
    notes,
  );
}

export function canUndo(state: BoardSessionState): boolean {
  return state.history.past.length > 0;
}

export function canRedo(state: BoardSessionState): boolean {
  return state.history.future.length > 0;
}

export function undo(state: BoardSessionState): BoardSessionState {
  const past = state.history.past;
  if (past.length === 0) {
    return state;
  }
  const command = past[past.length - 1];
  const cells = [...state.cells];
  const notes = [...state.notes];
  switch (command.type) {
    case 'SET_DIGIT':
      cells[command.cell] = command.prevDigit;
      notes[command.cell] = command.prevCellNotes;
      for (const peer of command.prunedPeers) {
        notes[peer.cell] |= digitMask(peer.digit);
      }
      break;
    case 'CLEAR_CELL':
      cells[command.cell] = command.prevDigit;
      notes[command.cell] = command.prevCellNotes;
      break;
    case 'TOGGLE_NOTE':
      notes[command.cell] ^= digitMask(command.digit);
      break;
    case 'FILL_AUTO_NOTES':
      command.prevNotes.forEach((mask, i) => (notes[i] = mask));
      break;
    case 'APPLY_NOTE_ELIMINATIONS':
      for (const e of command.eliminations) {
        notes[e.cell] |= e.removedMask;
      }
      break;
  }
  return {
    initialBoard: state.initialBoard,
    cells,
    notes,
    history: { past: past.slice(0, -1), future: [command, ...state.history.future] },
  };
}

export function redo(state: BoardSessionState): BoardSessionState {
  const future = state.history.future;
  if (future.length === 0) {
    return state;
  }
  const command = future[0];
  const cells = [...state.cells];
  const notes = [...state.notes];
  switch (command.type) {
    case 'SET_DIGIT':
      cells[command.cell] = command.nextDigit;
      notes[command.cell] = 0;
      for (const peer of command.prunedPeers) {
        notes[peer.cell] &= ~digitMask(peer.digit);
      }
      break;
    case 'CLEAR_CELL':
      cells[command.cell] = 0;
      notes[command.cell] = 0;
      break;
    case 'TOGGLE_NOTE':
      notes[command.cell] ^= digitMask(command.digit);
      break;
    case 'FILL_AUTO_NOTES':
      command.nextNotes.forEach((mask, i) => (notes[i] = mask));
      break;
    case 'APPLY_NOTE_ELIMINATIONS':
      for (const e of command.eliminations) {
        notes[e.cell] &= ~e.removedMask;
      }
      break;
  }
  return {
    initialBoard: state.initialBoard,
    cells,
    notes,
    history: { past: [...state.history.past, command], future: future.slice(1) },
  };
}

export function serializeSession(state: BoardSessionState): SerializedBoardSession {
  return {
    version: 1,
    initialBoard: state.initialBoard,
    currentBoard: serializeBoard(state.cells),
    notes: [...state.notes],
    history: {
      past: state.history.past.map((c) => ({ ...c })),
      future: state.history.future.map((c) => ({ ...c })),
    },
  };
}

function fail(message: string): never {
  throw new InvalidBoardError(`Corrupt session: ${message}`);
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isCell(value: unknown): value is number {
  return Number.isInteger(value) && (value as number) >= 0 && (value as number) < BOARD_CELL_COUNT;
}

function isMask(value: unknown): value is number {
  return Number.isInteger(value) && (value as number) >= 0 && (value as number) <= ALL_DIGITS_MASK;
}

function isDigit(value: unknown): value is Digit {
  return Number.isInteger(value) && (value as number) >= 1 && (value as number) <= 9;
}

function isCellValue(value: unknown): value is CellValue {
  return value === 0 || isDigit(value);
}

function isMaskArray(value: unknown): value is number[] {
  return Array.isArray(value) && value.length === BOARD_CELL_COUNT && value.every(isMask);
}

function validateCommand(raw: unknown): HistoryCommand {
  if (!isObject(raw)) {
    return fail('history command must be an object');
  }
  switch (raw['type']) {
    case 'SET_DIGIT': {
      const peers = raw['prunedPeers'];
      if (
        !isCell(raw['cell']) ||
        !isCellValue(raw['prevDigit']) ||
        !isDigit(raw['nextDigit']) ||
        !isMask(raw['prevCellNotes']) ||
        !Array.isArray(peers) ||
        !peers.every((p) => isObject(p) && isCell(p['cell']) && isDigit(p['digit']))
      ) {
        return fail('invalid SET_DIGIT command');
      }
      return {
        type: 'SET_DIGIT',
        cell: raw['cell'],
        prevDigit: raw['prevDigit'],
        nextDigit: raw['nextDigit'],
        prevCellNotes: raw['prevCellNotes'],
        prunedPeers: (peers as { cell: number; digit: Digit }[]).map((p) => ({
          cell: p.cell,
          digit: p.digit,
        })),
      };
    }
    case 'CLEAR_CELL':
      if (!isCell(raw['cell']) || !isCellValue(raw['prevDigit']) || !isMask(raw['prevCellNotes'])) {
        return fail('invalid CLEAR_CELL command');
      }
      return {
        type: 'CLEAR_CELL',
        cell: raw['cell'],
        prevDigit: raw['prevDigit'],
        prevCellNotes: raw['prevCellNotes'],
      };
    case 'TOGGLE_NOTE':
      if (!isCell(raw['cell']) || !isDigit(raw['digit']) || typeof raw['added'] !== 'boolean') {
        return fail('invalid TOGGLE_NOTE command');
      }
      return { type: 'TOGGLE_NOTE', cell: raw['cell'], digit: raw['digit'], added: raw['added'] };
    case 'FILL_AUTO_NOTES':
      if (!isMaskArray(raw['prevNotes']) || !isMaskArray(raw['nextNotes'])) {
        return fail('invalid FILL_AUTO_NOTES command');
      }
      return { type: 'FILL_AUTO_NOTES', prevNotes: raw['prevNotes'], nextNotes: raw['nextNotes'] };
    case 'APPLY_NOTE_ELIMINATIONS': {
      const list = raw['eliminations'];
      if (
        !Array.isArray(list) ||
        !list.every((e) => isObject(e) && isCell(e['cell']) && isMask(e['removedMask']))
      ) {
        return fail('invalid APPLY_NOTE_ELIMINATIONS command');
      }
      return {
        type: 'APPLY_NOTE_ELIMINATIONS',
        eliminations: (list as { cell: number; removedMask: number }[]).map((e) => ({
          cell: e.cell,
          removedMask: e.removedMask,
        })),
      };
    }
    default:
      return fail('unknown history command type');
  }
}

export function deserializeSession(raw: unknown): BoardSessionState {
  if (!isObject(raw) || raw['version'] !== 1) {
    return fail('unsupported or missing version');
  }
  const { initialBoard, currentBoard, notes, history } = raw;
  if (typeof initialBoard !== 'string' || typeof currentBoard !== 'string') {
    return fail('board strings must be strings');
  }
  assertValidPuzzleString(initialBoard);
  const cells = parseBoardString(currentBoard);
  if (!isMaskArray(notes)) {
    return fail('notes must be 81 candidate masks');
  }
  if (!isObject(history) || !Array.isArray(history['past']) || !Array.isArray(history['future'])) {
    return fail('history must contain past and future arrays');
  }
  for (let i = 0; i < BOARD_CELL_COUNT; i++) {
    if (initialBoard.charAt(i) !== '0' && initialBoard.charAt(i) !== currentBoard.charAt(i)) {
      return fail('given cells were modified');
    }
  }
  return {
    initialBoard,
    cells,
    notes,
    history: {
      past: history['past'].map(validateCommand),
      future: history['future'].map(validateCommand),
    },
  };
}
