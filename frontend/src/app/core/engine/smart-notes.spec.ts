import { parseBoardString } from './board.model';
import {
  autoPruneNotesForPlacement,
  clearCellNotes,
  computeAutoCandidates,
  createEmptyNotes,
  hasNote,
  toggleNote,
} from './smart-notes';
import { digitMask } from './units';

const CLASSIC_PUZZLE =
  '530070000600195000098000060800060003400803001700020006060000280000419005000080079';

describe('smart-notes', () => {
  it('toggles and clears notes immutably', () => {
    const empty = createEmptyNotes();
    const added = toggleNote(empty, 4, 7);
    expect(empty[4]).toBe(0);
    expect(hasNote(added, 4, 7)).toBe(true);
    expect(hasNote(toggleNote(added, 4, 7), 4, 7)).toBe(false);
    expect(clearCellNotes(added, 4)[4]).toBe(0);
    expect(added[4]).toBe(digitMask(7));
  });

  it('computes valid auto candidates', () => {
    const cells = parseBoardString(CLASSIC_PUZZLE);
    const notes = computeAutoCandidates(cells);
    expect(notes[0]).toBe(0);
    expect(notes[2]).toBe(digitMask(1) | digitMask(2) | digitMask(4));
  });

  it('auto-prunes the digit from all peers and clears the target cell', () => {
    let notes = createEmptyNotes();
    for (const cell of [0, 1, 9, 10, 80, 8, 72]) {
      notes = toggleNote(notes, cell, 5);
    }
    notes = toggleNote(notes, 0, 6);
    const snapshot = [...notes];
    const result = autoPruneNotesForPlacement(notes, 0, 5);
    expect(notes).toEqual(snapshot);
    expect(result.clearedCellMask).toBe(digitMask(5) | digitMask(6));
    expect(result.notes[0]).toBe(0);
    expect(result.prunedPeers.map((p) => p.cell)).toEqual([1, 8, 9, 10, 72]);
    expect(result.prunedPeers.every((p) => p.digit === 5)).toBe(true);
    expect(hasNote(result.notes, 80, 5)).toBe(true);
    expect(hasNote(result.notes, 1, 5)).toBe(false);
  });
});
