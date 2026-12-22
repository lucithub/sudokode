package com.sudokode.game.domain;

import com.sudokode.game.domain.technique.GradeResult;
import com.sudokode.game.domain.technique.LogicalSolveResult;
import com.sudokode.game.domain.technique.SolveStep;
import java.util.List;

public final class ParTimeCalculator {

    private final ParTimePolicy policy;

    public ParTimeCalculator() {
        this(ParTimePolicy.defaults());
    }

    public ParTimeCalculator(ParTimePolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("ParTimePolicy must not be null");
        }
        this.policy = policy;
    }

    public int calculateSeconds(GradeResult gradeResult) {
        if (gradeResult == null || !gradeResult.solved()) {
            throw new IllegalArgumentException("Cannot calculate par time from unsolved or null GradeResult");
        }
        return calculateSeconds(gradeResult.steps());
    }

    public int calculateSeconds(LogicalSolveResult solveResult) {
        if (solveResult == null || !solveResult.solved()) {
            throw new IllegalArgumentException("Cannot calculate par time from unsolved or null LogicalSolveResult");
        }
        return calculateSeconds(solveResult.steps());
    }

    public int calculateSeconds(List<SolveStep> steps) {
        if (steps == null) {
            throw new IllegalArgumentException("Steps must not be null");
        }
        long total = policy.overheadSeconds();
        for (SolveStep step : steps) {
            if (step == null) {
                throw new IllegalArgumentException("SolveStep must not be null");
            }
            total += policy.secondsPerStep().get(step.technique());
        }
        return Math.clamp(total, policy.minSeconds(), policy.maxSeconds());
    }
}
