package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Difficulty;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record GradeResult(
        boolean solved,
        Optional<Difficulty> difficulty,
        Optional<Technique> maxTechnique,
        Map<Technique, Integer> stepCounts,
        List<SolveStep> steps) {

    public GradeResult {
        stepCounts = Map.copyOf(stepCounts);
        steps = List.copyOf(steps);
    }
}
