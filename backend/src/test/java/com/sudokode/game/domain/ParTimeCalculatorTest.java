package com.sudokode.game.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.game.domain.technique.DifficultyGrader;
import com.sudokode.game.domain.technique.GradeResult;
import com.sudokode.game.domain.technique.LogicalSolveResult;
import com.sudokode.game.domain.technique.LogicalSolver;
import com.sudokode.game.domain.technique.SolveStep;
import com.sudokode.game.domain.technique.Technique;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ParTimeCalculatorTest {

    private static final String EASY_PUZZLE =
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
    private static final String EASY_SOLUTION =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
    private static final String GUESS_ONLY_PUZZLE =
            "800000000003600000070090200050007000000045700000100030001000068008500010090000400";

    @Test
    void calculatesWeightedSumClampedAtMinNormalAndMaxWithDefaultPolicy() {
        ParTimeCalculator calculator = new ParTimeCalculator();
        ParTimePolicy defaults = ParTimePolicy.defaults();
        assertThat(defaults.overheadSeconds()).isEqualTo(30);
        assertThat(defaults.minSeconds()).isEqualTo(90);
        assertThat(defaults.maxSeconds()).isEqualTo(1500);

        // Low count (0 steps on complete solved board): overhead=30 clamped up to min=90
        GradeResult zeroStepSolved = DifficultyGrader.grade(new Board(EASY_SOLUTION));
        assertThat(calculator.calculateSeconds(zeroStepSolved)).isEqualTo(90);

        // Normal solved puzzle: 51 NAKED_SINGLE * 3 + 30 = 183
        GradeResult easySolved = DifficultyGrader.grade(new Board(EASY_PUZZLE));
        assertThat(calculator.calculateSeconds(easySolved)).isEqualTo(183);

        // LogicalSolveResult overload produces identical result
        LogicalSolveResult logicalSolved = LogicalSolver.solve(new Board(EASY_PUZZLE));
        assertThat(calculator.calculateSeconds(logicalSolved)).isEqualTo(183);

        // High count: 20 X_WING * 110 + 30 = 2230 clamped down to max=1500
        List<SolveStep> heavyTrace = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            heavyTrace.add(SolveStep.elimination(Technique.X_WING, List.of()));
        }
        assertThat(calculator.calculateSeconds(heavyTrace)).isEqualTo(1500);
    }

    @Test
    void supportsCustomInjectablePolicyAndOverflowSafeClamping() {
        Map<Technique, Integer> weights = uniformWeights(10);
        weights.put(Technique.X_WING, 1_000_000_000);
        ParTimePolicy policy = new ParTimePolicy(0, weights, 5, 500);
        ParTimeCalculator calculator = new ParTimeCalculator(policy);

        List<SolveStep> trace = List.of(
                SolveStep.placement(Technique.NAKED_SINGLE, 0, 1), SolveStep.placement(Technique.HIDDEN_SINGLE, 1, 2));
        assertThat(calculator.calculateSeconds(trace)).isEqualTo(20);

        // Verify long accumulation clamps instead of overflowing 32-bit int
        List<SolveStep> overflowTrace = List.of(
                SolveStep.elimination(Technique.X_WING, List.of()),
                SolveStep.elimination(Technique.X_WING, List.of()),
                SolveStep.elimination(Technique.X_WING, List.of()));
        assertThat(calculator.calculateSeconds(overflowTrace)).isEqualTo(500);
    }

    @Test
    void rejectsUnsolvedTracesAndNullArguments() {
        ParTimeCalculator calculator = new ParTimeCalculator();
        GradeResult ungraded = DifficultyGrader.grade(new Board(GUESS_ONLY_PUZZLE));
        LogicalSolveResult stalled = LogicalSolver.solve(new Board(GUESS_ONLY_PUZZLE));

        assertThatThrownBy(() -> calculator.calculateSeconds(ungraded)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.calculateSeconds((GradeResult) null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.calculateSeconds(stalled)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.calculateSeconds((LogicalSolveResult) null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.calculateSeconds((List<SolveStep>) null))
                .isInstanceOf(IllegalArgumentException.class);

        List<SolveStep> withNullStep = new ArrayList<>();
        withNullStep.add(null);
        assertThatThrownBy(() -> calculator.calculateSeconds(withNullStep))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ParTimeCalculator(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidPolicyParameters() {
        Map<Technique, Integer> valid = uniformWeights(10);

        assertThatThrownBy(() -> new ParTimePolicy(-1, valid, 10, 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ParTimePolicy(10, null, 10, 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ParTimePolicy(10, valid, 0, 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ParTimePolicy(10, valid, -5, 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ParTimePolicy(10, valid, 101, 100)).isInstanceOf(IllegalArgumentException.class);

        Map<Technique, Integer> negativeWeight = uniformWeights(10);
        negativeWeight.put(Technique.NAKED_PAIR, -1);
        assertThatThrownBy(() -> new ParTimePolicy(10, negativeWeight, 10, 100))
                .isInstanceOf(IllegalArgumentException.class);

        Map<Technique, Integer> missingWeight = uniformWeights(10);
        missingWeight.remove(Technique.X_WING);
        assertThatThrownBy(() -> new ParTimePolicy(10, missingWeight, 10, 100))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static Map<Technique, Integer> uniformWeights(int weight) {
        Map<Technique, Integer> weights = new EnumMap<>(Technique.class);
        for (Technique technique : Technique.values()) {
            weights.put(technique, weight);
        }
        return weights;
    }
}
