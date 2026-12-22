package com.sudokode.game.domain.technique;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.CandidateGrid;
import com.sudokode.game.domain.Difficulty;
import java.util.Optional;

public interface TechniqueDetector {

    Difficulty difficulty();

    Optional<SolveStep> findNext(Board board, CandidateGrid candidates);
}
