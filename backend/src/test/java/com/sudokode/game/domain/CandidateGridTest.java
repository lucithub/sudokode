package com.sudokode.game.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CandidateGridTest {

    private static final String VALID_PUZZLE =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";

    @Test
    void initializesEmptyCellsMinusPeerCluesAndLeavesFilledCellsEmpty() {
        CandidateGrid grid = new CandidateGrid(new Board(VALID_PUZZLE));

        assertThat(grid.maskAt(0)).isEqualTo(0);
        assertThat(grid.countCandidates(0)).isEqualTo(0);
        assertThat(grid.hasCandidate(0, 5)).isFalse();

        // Cell 2 (r0,c2,b0): row0={3,5,7}, col2={8}, box0={3,5,6,8,9} -> remaining={1,2,4}
        int expectedMask = Units.digitMask(1) | Units.digitMask(2) | Units.digitMask(4);
        assertThat(grid.maskAt(2)).isEqualTo(expectedMask);
        assertThat(grid.countCandidates(2)).isEqualTo(3);
        assertThat(grid.hasCandidate(2, 1)).isTrue();
        assertThat(grid.hasCandidate(2, 2)).isTrue();
        assertThat(grid.hasCandidate(2, 4)).isTrue();
        assertThat(grid.hasCandidate(2, 3)).isFalse();
        assertThat(grid.hasCandidate(2, 5)).isFalse();

        CandidateGrid emptyGrid = new CandidateGrid(Board.empty());
        assertThat(emptyGrid.maskAt(40)).isEqualTo(Units.ALL_DIGITS_MASK);
        assertThat(emptyGrid.countCandidates(40)).isEqualTo(9);
    }

    @Test
    void placeClearsTargetCellAndPrunesAllTwentyPeersOnly() {
        CandidateGrid grid = new CandidateGrid(Board.empty());
        int targetCell = 40; // (4, 4)

        grid.place(targetCell, 5);

        assertThat(grid.maskAt(targetCell)).isEqualTo(0);
        assertThat(grid.countCandidates(targetCell)).isEqualTo(0);

        Set<Integer> peerSet = new HashSet<>();
        int[] peers = Units.peersOf(targetCell);
        assertThat(peers).hasSize(Units.PEER_COUNT);
        for (int peer : peers) {
            peerSet.add(peer);
            assertThat(grid.hasCandidate(peer, 5)).isFalse();
            assertThat(grid.countCandidates(peer)).isEqualTo(8);
        }

        int nonPeerCount = 0;
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (cell != targetCell && !peerSet.contains(cell)) {
                nonPeerCount++;
                assertThat(grid.hasCandidate(cell, 5)).isTrue();
                assertThat(grid.countCandidates(cell)).isEqualTo(9);
            }
        }
        assertThat(nonPeerCount).isEqualTo(60);
    }

    @Test
    void copyIsolatesMutationsBetweenOriginalAndCopy() {
        CandidateGrid original = new CandidateGrid(new Board(VALID_PUZZLE));
        CandidateGrid copy = original.copy();

        assertThat(original.hasCandidate(8, 4)).isTrue();
        assertThat(copy.hasCandidate(8, 4)).isTrue();
        assertThat(copy.hasCandidate(8, 2)).isTrue();

        copy.place(2, 4);
        assertThat(copy.maskAt(2)).isEqualTo(0);
        assertThat(copy.hasCandidate(8, 4)).isFalse();
        assertThat(original.hasCandidate(2, 4)).isTrue();
        assertThat(original.hasCandidate(8, 4)).isTrue();

        assertThat(original.eliminate(8, 2)).isTrue();
        assertThat(original.hasCandidate(8, 2)).isFalse();
        assertThat(copy.hasCandidate(8, 2)).isTrue();
    }

    @Test
    void eliminateAndEliminateMaskReturnExactRemovedState() {
        CandidateGrid grid = new CandidateGrid(new Board(VALID_PUZZLE));

        assertThat(grid.eliminate(2, 4)).isTrue();
        assertThat(grid.eliminate(2, 4)).isFalse();
        assertThat(grid.countCandidates(2)).isEqualTo(2);

        int requested = Units.digitMask(2) | Units.digitMask(3) | Units.digitMask(4);
        int removed = grid.eliminateMask(2, requested);
        assertThat(removed).isEqualTo(Units.digitMask(2));
        assertThat(grid.maskAt(2)).isEqualTo(Units.digitMask(1));
        assertThat(grid.eliminateMask(2, requested)).isEqualTo(0);
    }

    @Test
    void rejectsNullBoardAndOutOfBoundsArguments() {
        assertThatThrownBy(() -> new CandidateGrid(null)).isInstanceOf(IllegalArgumentException.class);

        CandidateGrid grid = new CandidateGrid(Board.empty());
        assertThatThrownBy(() -> grid.maskAt(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grid.hasCandidate(81, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grid.hasCandidate(0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grid.place(0, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grid.eliminate(-1, 5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grid.eliminateMask(81, 1)).isInstanceOf(IllegalArgumentException.class);
    }
}
