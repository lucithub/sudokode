package com.sudokode.game.domain.solver;

import com.sudokode.game.domain.Board;
import java.util.Optional;

public record UniquenessResult(SolutionStatus status, Optional<Board> solution) {}
