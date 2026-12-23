package com.sudokode.game.domain.technique;

import java.util.List;

public record SolveStep(Technique technique, int placedCell, int placedDigit, List<Elimination> eliminations) {

    public SolveStep {
        eliminations = List.copyOf(eliminations);
    }

    public static SolveStep placement(Technique technique, int placedCell, int placedDigit) {
        return new SolveStep(technique, placedCell, placedDigit, List.of());
    }

    public static SolveStep elimination(Technique technique, List<Elimination> eliminations) {
        return new SolveStep(technique, -1, 0, eliminations);
    }
}
