package com.sudokode.game.domain;

public enum Difficulty {
    EASY("Naked Singles", 180, 15),
    MEDIUM("Hidden Singles", 360, 25),
    HARD("Pairs & Box-Line", 600, 40),
    EXPERT("Triples & X-Wing", 900, 60);

    private final String maxTechniqueLabel;
    private final int parTimeSeconds;
    private final int baseRankPoints;

    Difficulty(String maxTechniqueLabel, int parTimeSeconds, int baseRankPoints) {
        this.maxTechniqueLabel = maxTechniqueLabel;
        this.parTimeSeconds = parTimeSeconds;
        this.baseRankPoints = baseRankPoints;
    }

    public String maxTechniqueLabel() {
        return maxTechniqueLabel;
    }

    public int parTimeSeconds() {
        return parTimeSeconds;
    }

    public int baseRankPoints() {
        return baseRankPoints;
    }
}
