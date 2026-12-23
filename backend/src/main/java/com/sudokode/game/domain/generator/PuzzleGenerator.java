package com.sudokode.game.domain.generator;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.ParTimeCalculator;
import com.sudokode.game.domain.ParTimePolicy;
import com.sudokode.game.domain.Units;
import com.sudokode.game.domain.solver.BacktrackingSolver;
import com.sudokode.game.domain.solver.SolutionStatus;
import com.sudokode.game.domain.technique.DifficultyGrader;
import com.sudokode.game.domain.technique.GradeResult;
import com.sudokode.game.domain.technique.LogicalSolver;
import java.util.random.RandomGenerator;

public final class PuzzleGenerator {

    public static final int DEFAULT_MAX_ATTEMPTS = 500;

    private final RandomGenerator rng;
    private final ParTimeCalculator parTimeCalculator;
    private final int maxAttempts;

    public PuzzleGenerator(RandomGenerator rng) {
        this(rng, ParTimePolicy.defaults(), DEFAULT_MAX_ATTEMPTS);
    }

    public PuzzleGenerator(RandomGenerator rng, ParTimePolicy parTimePolicy, int maxAttempts) {
        if (rng == null) {
            throw new IllegalArgumentException("RandomGenerator must not be null");
        }
        if (parTimePolicy == null) {
            throw new IllegalArgumentException("ParTimePolicy must not be null");
        }
        if (maxAttempts <= 0) {
            throw new IllegalArgumentException("maxAttempts must be positive, got " + maxAttempts);
        }
        this.rng = rng;
        this.parTimeCalculator = new ParTimeCalculator(parTimePolicy);
        this.maxAttempts = maxAttempts;
    }

    public GeneratedPuzzle generate(Difficulty target) {
        if (target == null) {
            throw new IllegalArgumentException("Target difficulty must not be null");
        }
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            Board solution = synthesizeSolvedBoard();
            Board puzzle = digPuzzle(solution, target);
            GradeResult grade = DifficultyGrader.grade(puzzle);
            if (grade.solved()
                    && grade.difficulty().isPresent()
                    && grade.difficulty().get() == target
                    && grade.maxTechnique().isPresent()) {
                int parTimeSeconds = parTimeCalculator.calculateSeconds(grade);
                return new GeneratedPuzzle(
                        puzzle, solution, target, grade.maxTechnique().get(), parTimeSeconds, puzzle.clueCount());
            }
        }
        throw new PuzzleGenerationException(
                "Failed to generate " + target + " puzzle within " + maxAttempts + " attempts");
    }

    private Board synthesizeSolvedBoard() {
        int[] digits = new int[Units.CELL_COUNT];
        int[] rows = new int[Units.GRID_SIZE];
        int[] cols = new int[Units.GRID_SIZE];
        int[] boxes = new int[Units.GRID_SIZE];
        fillBoard(digits, rows, cols, boxes);
        char[] chars = new char[Units.CELL_COUNT];
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            chars[cell] = (char) ('0' + digits[cell]);
        }
        return new Board(new String(chars));
    }

    private boolean fillBoard(int[] digits, int[] rows, int[] cols, int[] boxes) {
        int bestCell = -1;
        int bestMask = 0;
        int bestCount = Units.GRID_SIZE + 1;

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (digits[cell] != 0) {
                continue;
            }
            int used = rows[Units.rowOf(cell)] | cols[Units.colOf(cell)] | boxes[Units.boxOf(cell)];
            int mask = Units.ALL_DIGITS_MASK & ~used;
            int count = Integer.bitCount(mask);
            if (count == 0) {
                return false;
            }
            if (count < bestCount) {
                bestCount = count;
                bestCell = cell;
                bestMask = mask;
                if (count == 1) {
                    break;
                }
            }
        }
        if (bestCell == -1) {
            return true;
        }

        int[] choices = new int[bestCount];
        int idx = 0;
        int remaining = bestMask;
        while (remaining != 0) {
            int bit = remaining & -remaining;
            remaining ^= bit;
            choices[idx++] = Integer.numberOfTrailingZeros(bit) + 1;
        }
        shuffle(choices);

        int r = Units.rowOf(bestCell);
        int c = Units.colOf(bestCell);
        int b = Units.boxOf(bestCell);
        for (int digit : choices) {
            int bit = Units.digitMask(digit);
            digits[bestCell] = digit;
            rows[r] |= bit;
            cols[c] |= bit;
            boxes[b] |= bit;
            if (fillBoard(digits, rows, cols, boxes)) {
                return true;
            }
            digits[bestCell] = 0;
            rows[r] ^= bit;
            cols[c] ^= bit;
            boxes[b] ^= bit;
        }
        return false;
    }

    private Board digPuzzle(Board solution, Difficulty target) {
        int[] order = new int[Units.CELL_COUNT];
        for (int i = 0; i < Units.CELL_COUNT; i++) {
            order[i] = i;
        }
        shuffle(order);

        Board current = solution;
        for (int cell : order) {
            Board candidate = current.withDigit(cell, 0);
            if (BacktrackingSolver.analyze(candidate).status() == SolutionStatus.UNIQUE
                    && LogicalSolver.solve(candidate, target).solved()) {
                current = candidate;
            }
        }
        return current;
    }

    private void shuffle(int[] values) {
        for (int i = values.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = values[i];
            values[i] = values[j];
            values[j] = tmp;
        }
    }
}
