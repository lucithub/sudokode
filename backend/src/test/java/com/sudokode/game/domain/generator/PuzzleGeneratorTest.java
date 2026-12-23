package com.sudokode.game.domain.generator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.ParTimeCalculator;
import com.sudokode.game.domain.ParTimePolicy;
import com.sudokode.game.domain.Units;
import com.sudokode.game.domain.solver.BacktrackingSolver;
import com.sudokode.game.domain.solver.SolutionStatus;
import com.sudokode.game.domain.solver.UniquenessResult;
import com.sudokode.game.domain.technique.DifficultyGrader;
import com.sudokode.game.domain.technique.GradeResult;
import com.sudokode.game.domain.technique.Technique;
import java.util.EnumMap;
import java.util.Map;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class PuzzleGeneratorTest {

    @Test
    void generatesDeterministicUniqueTargetGradedPuzzlesAcrossAllDifficulties() {
        ParTimeCalculator calculator = new ParTimeCalculator();

        for (Difficulty target : Difficulty.values()) {
            long seed = 20261222L + target.ordinal();
            PuzzleGenerator firstGen = new PuzzleGenerator(new SplittableRandom(seed));
            PuzzleGenerator secondGen = new PuzzleGenerator(new SplittableRandom(seed));

            GeneratedPuzzle first = firstGen.generate(target);
            GeneratedPuzzle second = secondGen.generate(target);

            assertThat(first).isEqualTo(second);
            assertValidGeneratedPuzzle(first, target, calculator);
        }
    }

    @Test
    void usesInjectedParTimePolicyAndThrowsWhenMaxAttemptsExhausted() {
        Map<Technique, Integer> weights = new EnumMap<>(Technique.class);
        for (Technique technique : Technique.values()) {
            weights.put(technique, 10);
        }
        ParTimePolicy customPolicy = new ParTimePolicy(20, weights, 50, 2000);
        PuzzleGenerator customGen = new PuzzleGenerator(new SplittableRandom(77L), customPolicy, 1);

        GeneratedPuzzle easy = customGen.generate(Difficulty.EASY);
        assertValidGeneratedPuzzle(easy, Difficulty.EASY, new ParTimeCalculator(customPolicy));

        PuzzleGenerator tightExpertGen = new PuzzleGenerator(new SplittableRandom(1L), customPolicy, 1);
        assertThatThrownBy(() -> tightExpertGen.generate(Difficulty.EXPERT))
                .isInstanceOf(PuzzleGenerationException.class);
    }

    @Test
    void generatesExpertPuzzlesConsistentlyAcrossMultipleSeeds() {
        ParTimeCalculator calculator = new ParTimeCalculator();

        for (long seed = 100L; seed < 105L; seed++) {
            PuzzleGenerator generator = new PuzzleGenerator(new SplittableRandom(seed));
            GeneratedPuzzle puzzle = generator.generate(Difficulty.EXPERT);
            assertValidGeneratedPuzzle(puzzle, Difficulty.EXPERT, calculator);
        }
    }

    @Test
    void rejectsInvalidConstructorAndGenerateArguments() {
        assertThatThrownBy(() -> new PuzzleGenerator(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PuzzleGenerator(new SplittableRandom(1L), null, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PuzzleGenerator(new SplittableRandom(1L), ParTimePolicy.defaults(), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PuzzleGenerator(new SplittableRandom(1L), ParTimePolicy.defaults(), -5))
                .isInstanceOf(IllegalArgumentException.class);

        PuzzleGenerator generator = new PuzzleGenerator(new SplittableRandom(1L));
        assertThatThrownBy(() -> generator.generate(null)).isInstanceOf(IllegalArgumentException.class);
    }

    private static void assertValidGeneratedPuzzle(
            GeneratedPuzzle puzzle, Difficulty target, ParTimeCalculator calculator) {
        Board initial = puzzle.initialBoard();
        Board solution = puzzle.solutionBoard();

        assertThat(solution.isSolved()).isTrue();
        assertThat(puzzle.difficulty()).isEqualTo(target);
        assertThat(puzzle.maxTechnique().difficulty()).isEqualTo(target);
        assertThat(puzzle.clueCount()).isEqualTo(initial.clueCount()).isLessThan(Units.CELL_COUNT);

        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            int clue = initial.digitAt(cell);
            if (clue != 0) {
                assertThat(clue).isEqualTo(solution.digitAt(cell));
            }
        }

        UniquenessResult uniqueness = BacktrackingSolver.analyze(initial);
        assertThat(uniqueness.status()).isEqualTo(SolutionStatus.UNIQUE);
        assertThat(uniqueness.solution()).contains(solution);

        GradeResult grade = DifficultyGrader.grade(initial);
        assertThat(grade.solved()).isTrue();
        assertThat(grade.difficulty()).contains(target);
        assertThat(grade.maxTechnique()).contains(puzzle.maxTechnique());
        assertThat(puzzle.parTimeSeconds()).isEqualTo(calculator.calculateSeconds(grade));
    }
}
