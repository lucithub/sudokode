import { InvalidBoardError } from './board.model';
import type { Digit } from './board.model';
import {
  applyNoteEliminations,
  canRedo,
  canUndo,
  clearCell,
  createBoardSession,
  deserializeSession,
  fillAutoNotes,
  isGivenCell,
  placeDigit,
  redo,
  serializeSession,
  toggleCellNote,
  undo,
} from './game-history';
import type { BoardSessionState } from './game-history';
import { digitMask } from './units';

function fresh(): BoardSessionState {
  return createBoardSession(CLASSIC_PUZZLE);
}

const CLASSIC_PUZZLE =
  '530070000600195000098000060800060003400803001700020006060000280000419005000080079';

describe('game-history', () => {
  it('rejects invalid initial boards', () => {
    expect(() => createBoardSession('1'.repeat(81))).toThrow(InvalidBoardError);
  });

  it('places a digit with auto-prune and restores exact notes on undo/redo', () => {
    let state = fillAutoNotes(fresh());
    const before = state;
    state = placeDigit(state, 2, 4);
    expect(state.cells[2]).toBe(4);
    expect(state.notes[2]).toBe(0);
    expect(before.notes[10] & digitMask(4)).not.toBe(0);
    expect(state.notes[10] & digitMask(4)).toBe(0);
    expect(canUndo(state)).toBe(true);

    const undone = undo(state);
    expect(undone.cells).toEqual(before.cells);
    expect(undone.notes).toEqual(before.notes);
    expect(canRedo(undone)).toBe(true);

    const redone = redo(undone);
    expect(redone.cells).toEqual(state.cells);
    expect(redone.notes).toEqual(state.notes);
    expect(canRedo(redone)).toBe(false);
  });

  it('supports placing without auto-prune and replacing an existing digit', () => {
    let state = fillAutoNotes(fresh());
    state = placeDigit(state, 2, 4, { autoPrune: false });
    expect(state.notes[10] & digitMask(4)).not.toBe(0);
    const same = placeDigit(state, 2, 4);
    expect(same).toBe(state);
    const replaced = placeDigit(state, 2, 1);
    expect(replaced.cells[2]).toBe(1);
    expect(undo(replaced).cells[2]).toBe(4);
  });

  it('never mutates given cells', () => {
    const state = fresh();
    expect(isGivenCell(state, 0)).toBe(true);
    expect(placeDigit(state, 0, 9)).toBe(state);
    expect(clearCell(state, 0)).toBe(state);
    expect(toggleCellNote(state, 0, 1)).toBe(state);
  });

  it('clears digits and notes with undo/redo', () => {
    let state = fresh();
    expect(clearCell(state, 2)).toBe(state);
    state = toggleCellNote(state, 2, 1);
    state = placeDigit(state, 2, 4);
    const cleared = clearCell(state, 2);
    expect(cleared.cells[2]).toBe(0);
    expect(undo(cleared).cells[2]).toBe(4);
    expect(redo(undo(cleared)).cells[2]).toBe(0);

    const noted = toggleCellNote(fresh(), 2, 1);
    const clearedNotes = clearCell(noted, 2);
    expect(clearedNotes.notes[2]).toBe(0);
    expect(undo(clearedNotes).notes[2]).toBe(digitMask(1));
  });

  it('toggles notes with undo/redo and ignores filled cells', () => {
    let state = toggleCellNote(fresh(), 2, 1);
    expect(state.notes[2]).toBe(digitMask(1));
    expect(state.history.past[0]).toMatchObject({ type: 'TOGGLE_NOTE', added: true });
    state = toggleCellNote(state, 2, 1);
    expect(state.notes[2]).toBe(0);
    expect(undo(state).notes[2]).toBe(digitMask(1));
    expect(redo(undo(state)).notes[2]).toBe(0);
    const filled = placeDigit(fresh(), 2, 4);
    expect(toggleCellNote(filled, 2, 1)).toBe(filled);
  });

  it('fills auto notes and is a no-op when already filled', () => {
    const filled = fillAutoNotes(fresh());
    expect(filled.notes[2]).not.toBe(0);
    expect(fillAutoNotes(filled)).toBe(filled);
    expect(undo(filled).notes.every((m) => m === 0)).toBe(true);
    expect(redo(undo(filled)).notes).toEqual(filled.notes);
  });

  it('applies note eliminations with undo/redo and ignores no-ops', () => {
    const filled = fillAutoNotes(fresh());
    const before = filled.notes[2];
    const eliminated = applyNoteEliminations(filled, [
      { cell: 2, digits: [1 as Digit, 9 as Digit] },
    ]);
    expect(eliminated.notes[2]).toBe(before & ~digitMask(1));
    expect(undo(eliminated).notes[2]).toBe(before);
    expect(redo(undo(eliminated)).notes[2]).toBe(before & ~digitMask(1));
    expect(applyNoteEliminations(filled, [{ cell: 2, digits: [9] }])).toBe(filled);
  });

  it('clears the redo stack when branching and ignores empty undo/redo', () => {
    const state = fresh();
    expect(undo(state)).toBe(state);
    expect(redo(state)).toBe(state);
    const placed = placeDigit(state, 2, 4);
    const undone = undo(placed);
    const branched = placeDigit(undone, 2, 1);
    expect(canRedo(branched)).toBe(false);
  });

  it('round-trips through JSON serialization', () => {
    let state = fillAutoNotes(fresh());
    state = placeDigit(state, 2, 4);
    state = clearCell(placeDigit(state, 3, 6), 3);
    state = toggleCellNote(state, 5, 8);
    state = applyNoteEliminations(state, [{ cell: 5, digits: [8] }]);
    state = undo(state);
    const restored = deserializeSession(JSON.parse(JSON.stringify(serializeSession(state))));
    expect(restored).toEqual(state);
    expect(redo(restored).notes).toEqual(redo(state).notes);
  });

  it('rejects corrupt serialized sessions', () => {
    const good = JSON.parse(JSON.stringify(serializeSession(placeDigit(fresh(), 2, 4)))) as Record<
      string,
      unknown
    >;
    const bad = (patch: Record<string, unknown>) => () => deserializeSession({ ...good, ...patch });
    expect(() => deserializeSession(null)).toThrow(InvalidBoardError);
    expect(bad({ version: 2 })).toThrow(InvalidBoardError);
    expect(bad({ initialBoard: 5 })).toThrow(InvalidBoardError);
    expect(bad({ currentBoard: '12' })).toThrow(InvalidBoardError);
    expect(bad({ currentBoard: '9' + CLASSIC_PUZZLE.slice(1) })).toThrow(InvalidBoardError);
    expect(bad({ notes: [1] })).toThrow(InvalidBoardError);
    expect(bad({ history: null })).toThrow(InvalidBoardError);
    expect(bad({ history: { past: [1], future: [] } })).toThrow(InvalidBoardError);
    expect(bad({ history: { past: [{ type: 'NOPE' }], future: [] } })).toThrow(InvalidBoardError);
    expect(bad({ history: { past: [{ type: 'SET_DIGIT', cell: 99 }], future: [] } })).toThrow(
      InvalidBoardError,
    );
    expect(bad({ history: { past: [{ type: 'CLEAR_CELL', cell: 1 }], future: [] } })).toThrow(
      InvalidBoardError,
    );
    expect(bad({ history: { past: [{ type: 'TOGGLE_NOTE', cell: 1 }], future: [] } })).toThrow(
      InvalidBoardError,
    );
    expect(bad({ history: { past: [{ type: 'FILL_AUTO_NOTES' }], future: [] } })).toThrow(
      InvalidBoardError,
    );
    expect(
      bad({
        history: { past: [{ type: 'APPLY_NOTE_ELIMINATIONS', eliminations: [{}] }], future: [] },
      }),
    ).toThrow(InvalidBoardError);
  });

  it('accepts every command shape on deserialize', () => {
    const base = serializeSession(fresh());
    const zeros = new Array<number>(81).fill(0);
    const restored = deserializeSession({
      ...base,
      history: {
        past: [
          { type: 'CLEAR_CELL', cell: 2, prevDigit: 0, prevCellNotes: 3 },
          { type: 'TOGGLE_NOTE', cell: 2, digit: 1, added: true },
          { type: 'FILL_AUTO_NOTES', prevNotes: zeros, nextNotes: zeros },
          { type: 'APPLY_NOTE_ELIMINATIONS', eliminations: [{ cell: 2, removedMask: 1 }] },
        ],
        future: [],
      },
    });
    expect(restored.history.past).toHaveLength(4);
  });
});
