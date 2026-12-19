package com.sudokode.game.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UnitsTest {

    @Test
    void mapsCoordinatesAcrossAllEightyOneCellsConsistently() {
        for (int row = 0; row < Units.GRID_SIZE; row++) {
            for (int col = 0; col < Units.GRID_SIZE; col++) {
                int cell = Units.cellOf(row, col);
                assertThat(cell).isEqualTo(row * 9 + col);
                assertThat(Units.rowOf(cell)).isEqualTo(row);
                assertThat(Units.colOf(cell)).isEqualTo(col);
                assertThat(Units.boxOf(cell)).isEqualTo((row / 3) * 3 + (col / 3));
            }
        }
    }

    @Test
    void rowColBoxAndUnifiedUnitTablesContainNineDistinctCellsEach() {
        for (int idx = 0; idx < Units.GRID_SIZE; idx++) {
            int[] row = Units.rowCells(idx);
            int[] col = Units.colCells(idx);
            int[] box = Units.boxCells(idx);

            assertDistinctCells(row, Units.GRID_SIZE);
            assertDistinctCells(col, Units.GRID_SIZE);
            assertDistinctCells(box, Units.GRID_SIZE);

            for (int cell : row) {
                assertThat(Units.rowOf(cell)).isEqualTo(idx);
            }
            for (int cell : col) {
                assertThat(Units.colOf(cell)).isEqualTo(idx);
            }
            for (int cell : box) {
                assertThat(Units.boxOf(cell)).isEqualTo(idx);
            }

            assertThat(Units.unitCells(idx)).containsExactly(row);
            assertThat(Units.unitCells(Units.GRID_SIZE + idx)).containsExactly(col);
            assertThat(Units.unitCells(2 * Units.GRID_SIZE + idx)).containsExactly(box);
        }
    }

    @Test
    void everyCellHasTwentySymmetricDistinctPeersSharingAUnit() {
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            int[] peers = Units.peersOf(cell);
            assertDistinctCells(peers, Units.PEER_COUNT);

            for (int peer : peers) {
                assertThat(peer).isNotEqualTo(cell);
                boolean sharesUnit = Units.rowOf(peer) == Units.rowOf(cell)
                        || Units.colOf(peer) == Units.colOf(cell)
                        || Units.boxOf(peer) == Units.boxOf(cell);
                assertThat(sharesUnit).isTrue();
                assertThat(Units.peersOf(peer)).contains(cell);
            }
        }
    }

    @Test
    void lookupMethodsReturnDefensiveCopies() {
        int[] peers = Units.peersOf(0);
        int expectedPeer = peers[0];
        peers[0] = -99;
        assertThat(Units.peersOf(0)[0]).isEqualTo(expectedPeer);

        int[] row = Units.rowCells(0);
        row[0] = -99;
        assertThat(Units.rowCells(0)[0]).isEqualTo(0);

        int[] col = Units.colCells(0);
        col[0] = -99;
        assertThat(Units.colCells(0)[0]).isEqualTo(0);

        int[] box = Units.boxCells(0);
        box[0] = -99;
        assertThat(Units.boxCells(0)[0]).isEqualTo(0);

        int[] unit = Units.unitCells(0);
        unit[0] = -99;
        assertThat(Units.unitCells(0)[0]).isEqualTo(0);
    }

    @Test
    void digitMaskMapsDigitsOneThroughNineAndRejectsOutOfRangeInputs() {
        int combined = 0;
        for (int digit = 1; digit <= Units.GRID_SIZE; digit++) {
            int mask = Units.digitMask(digit);
            assertThat(mask).isEqualTo(1 << (digit - 1));
            combined |= mask;
        }
        assertThat(combined).isEqualTo(Units.ALL_DIGITS_MASK);

        assertThatThrownBy(() -> Units.rowOf(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.colOf(81)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.cellOf(-1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.cellOf(0, 9)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.rowCells(9)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.colCells(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.boxCells(9)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.unitCells(27)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.digitMask(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.digitMask(10)).isInstanceOf(IllegalArgumentException.class);
    }

    private static void assertDistinctCells(int[] cells, int expectedSize) {
        assertThat(cells).hasSize(expectedSize);
        Set<Integer> seen = new HashSet<>();
        for (int cell : cells) {
            assertThat(cell).isBetween(0, Units.CELL_COUNT - 1);
            assertThat(seen.add(cell)).isTrue();
        }
    }
}
