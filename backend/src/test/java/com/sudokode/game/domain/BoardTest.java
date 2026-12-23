package com.sudokode.game.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BoardTest {

    private static final String VALID_PUZZLE =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
    private static final String VALID_SOLUTION =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";

    @Test
    void createsValidBoardAndReportsDigitsClueCountAndSolvedState() {
        Board puzzle = new Board(VALID_PUZZLE);
        assertThat(puzzle.cells()).isEqualTo(VALID_PUZZLE);
        assertThat(puzzle.digitAt(0)).isEqualTo(5);
        assertThat(puzzle.digitAt(2)).isEqualTo(0);
        assertThat(puzzle.clueCount()).isEqualTo(30);
        assertThat(puzzle.isSolved()).isFalse();

        Board empty = Board.empty();
        assertThat(empty.clueCount()).isEqualTo(0);
        assertThat(empty.digitAt(40)).isEqualTo(0);
        assertThat(empty.isSolved()).isFalse();

        Board solved = new Board(VALID_SOLUTION);
        assertThat(solved.clueCount()).isEqualTo(81);
        assertThat(solved.isSolved()).isTrue();
    }

    @Test
    void rejectsNullWrongLengthAndUnsupportedCharacters() {
        assertThatThrownBy(() -> new Board(null)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> new Board("0".repeat(80))).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> new Board("0".repeat(82))).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> new Board("." + "0".repeat(80))).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> new Board("a" + "0".repeat(80))).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> new Board("/" + "0".repeat(80))).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> new Board(":" + "0".repeat(80))).isInstanceOf(InvalidBoardException.class);
    }

    @Test
    void rejectsInitialPeerConflictsInRowColumnAndBox() {
        char[] rowConflict = VALID_PUZZLE.toCharArray();
        rowConflict[2] = '5';
        assertThatThrownBy(() -> new Board(new String(rowConflict))).isInstanceOf(InvalidBoardException.class);

        char[] colConflict = VALID_PUZZLE.toCharArray();
        colConflict[72] = '5';
        assertThatThrownBy(() -> new Board(new String(colConflict))).isInstanceOf(InvalidBoardException.class);

        char[] boxConflict = VALID_PUZZLE.toCharArray();
        boxConflict[19] = '5';
        assertThatThrownBy(() -> new Board(new String(boxConflict))).isInstanceOf(InvalidBoardException.class);
    }

    @Test
    void withDigitProducesNewImmutableBoardAndSupportsClearingToZero() {
        Board original = new Board(VALID_PUZZLE);
        Board placed = original.withDigit(2, 4);

        assertThat(placed.digitAt(2)).isEqualTo(4);
        assertThat(placed.clueCount()).isEqualTo(31);
        assertThat(original.digitAt(2)).isEqualTo(0);
        assertThat(original.clueCount()).isEqualTo(30);

        Board cleared = placed.withDigit(2, 0);
        assertThat(cleared).isEqualTo(original);
    }

    @Test
    void rejectsOutOfBoundsReadsAndOutOfBoundsOrConflictingEdits() {
        Board puzzle = new Board(VALID_PUZZLE);

        assertThatThrownBy(() -> puzzle.digitAt(-1)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> puzzle.digitAt(81)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> puzzle.withDigit(-1, 4)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> puzzle.withDigit(81, 4)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> puzzle.withDigit(2, -1)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> puzzle.withDigit(2, 10)).isInstanceOf(InvalidBoardException.class);
        assertThatThrownBy(() -> puzzle.withDigit(2, 5)).isInstanceOf(InvalidBoardException.class);
    }
}
