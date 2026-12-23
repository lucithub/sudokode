package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.InvalidBoardException;
import com.sudokode.game.domain.Units;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class LogicalSolver {

    private static final List<TechniqueDetector> DETECTORS = List.of(
            new NakedSingleDetector(),
            new HiddenSingleDetector(),
            new LockedCandidatesDetector(),
            new NakedSubsetDetector(2),
            new HiddenSubsetDetector(2),
            new NakedSubsetDetector(3),
            new HiddenSubsetDetector(3),
            new XWingDetector());

    private LogicalSolver() {}

    public static LogicalSolveResult solve(Board board) {
        return solve(board, null);
    }

    public static LogicalSolveResult solve(Board board, Difficulty maxDifficulty) {
        if (board == null) {
            throw new InvalidBoardException("Board must not be null");
        }
        Board current = board;
        CandidateGrid candidates = new CandidateGrid(current);
        List<SolveStep> steps = new ArrayList<>();

        while (!current.isSolved()) {
            if (hasContradiction(current, candidates)) {
                return new LogicalSolveResult(current, false, steps);
            }
            boolean progressed = false;
            for (TechniqueDetector detector : DETECTORS) {
                if (maxDifficulty != null && detector.difficulty().ordinal() > maxDifficulty.ordinal()) {
                    break;
                }
                Optional<SolveStep> stepOpt = detector.findNext(current, candidates);
                if (stepOpt.isEmpty()) {
                    continue;
                }
                SolveStep step = stepOpt.get();
                if (step.placedCell() >= 0) {
                    current = current.withDigit(step.placedCell(), step.placedDigit());
                    candidates.place(step.placedCell(), step.placedDigit());
                } else {
                    for (Elimination elimination : step.eliminations()) {
                        candidates.eliminateMask(elimination.cell(), elimination.digitMask());
                    }
                }
                steps.add(step);
                progressed = true;
                break;
            }
            if (!progressed) {
                return new LogicalSolveResult(current, false, steps);
            }
        }
        return new LogicalSolveResult(current, true, steps);
    }

    private static boolean hasContradiction(Board board, CandidateGrid candidates) {
        for (int cell = 0; cell < Units.CELL_COUNT; cell++) {
            if (board.digitAt(cell) == 0 && candidates.countCandidates(cell) == 0) {
                return true;
            }
        }
        return false;
    }
}
