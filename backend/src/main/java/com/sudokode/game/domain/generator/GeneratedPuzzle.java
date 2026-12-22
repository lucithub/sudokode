package com.sudokode.game.domain.generator;

import com.sudokode.game.domain.Board;
import com.sudokode.game.domain.Difficulty;
import com.sudokode.game.domain.technique.Technique;

public record GeneratedPuzzle(
        Board initialBoard,
        Board solutionBoard,
        Difficulty difficulty,
        Technique maxTechnique,
        int parTimeSeconds,
        int clueCount) {}
