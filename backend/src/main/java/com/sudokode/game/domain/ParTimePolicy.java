package com.sudokode.game.domain;

import com.sudokode.game.domain.technique.Technique;
import java.util.EnumMap;
import java.util.Map;

public record ParTimePolicy(
        int overheadSeconds, Map<Technique, Integer> secondsPerStep, int minSeconds, int maxSeconds) {

    public ParTimePolicy {
        if (overheadSeconds < 0) {
            throw new IllegalArgumentException("Overhead seconds must be non-negative, got " + overheadSeconds);
        }
        if (minSeconds <= 0 || minSeconds > maxSeconds) {
            throw new IllegalArgumentException("Invalid par time bounds: min=" + minSeconds + ", max=" + maxSeconds);
        }
        if (secondsPerStep == null) {
            throw new IllegalArgumentException("secondsPerStep must not be null");
        }
        for (Technique technique : Technique.values()) {
            Integer weight = secondsPerStep.get(technique);
            if (weight == null || weight < 0) {
                throw new IllegalArgumentException("Missing or negative weight for technique " + technique);
            }
        }
        secondsPerStep = Map.copyOf(secondsPerStep);
    }

    public static ParTimePolicy defaults() {
        Map<Technique, Integer> weights = new EnumMap<>(Technique.class);
        weights.put(Technique.NAKED_SINGLE, 3);
        weights.put(Technique.HIDDEN_SINGLE, 14);
        weights.put(Technique.POINTING_PAIR, 35);
        weights.put(Technique.BOX_LINE_REDUCTION, 40);
        weights.put(Technique.NAKED_PAIR, 45);
        weights.put(Technique.HIDDEN_PAIR, 55);
        weights.put(Technique.NAKED_TRIPLE, 75);
        weights.put(Technique.HIDDEN_TRIPLE, 90);
        weights.put(Technique.X_WING, 110);
        return new ParTimePolicy(30, weights, 90, 1500);
    }
}
