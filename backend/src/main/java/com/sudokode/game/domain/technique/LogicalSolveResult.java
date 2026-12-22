package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import java.util.List;

public record LogicalSolveResult(Board finalBoard, boolean solved, List<SolveStep> steps) {

    public LogicalSolveResult {
        steps = List.copyOf(steps);
    }
}
