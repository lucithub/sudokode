package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.Difficulty;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class DifficultyGrader {

    private DifficultyGrader() {}

    public static GradeResult grade(Board board) {
        LogicalSolveResult result = LogicalSolver.solve(board);
        List<SolveStep> steps = result.steps();
        Map<Technique, Integer> counts = new EnumMap<>(Technique.class);
        Technique peak = null;

        for (SolveStep step : steps) {
            Technique technique = step.technique();
            counts.put(technique, counts.getOrDefault(technique, 0) + 1);
            if (peak == null || technique.ordinal() > peak.ordinal()) {
                peak = technique;
            }
        }

        if (!result.solved()) {
            return new GradeResult(false, Optional.empty(), Optional.empty(), counts, steps);
        }
        if (peak == null) {
            return new GradeResult(true, Optional.of(Difficulty.EASY), Optional.empty(), counts, steps);
        }
        return new GradeResult(true, Optional.of(peak.difficulty()), Optional.of(peak), counts, steps);
    }
}
