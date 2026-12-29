package com.sudokode.user.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record User(
        UUID id,
        Username username,
        String displayName,
        UserDivision division,
        long rankPoints,
        int currentStreak,
        int longestStreak,
        LocalDate lastActiveDate,
        Instant createdAt) {

    public static final int MAX_DISPLAY_NAME_LENGTH = 50;

    public User {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(username, "username must not be null");
        Objects.requireNonNull(division, "division must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        displayName = validateDisplayName(displayName);
        if (rankPoints < 0) {
            throw new IllegalArgumentException("rankPoints must be >= 0");
        }
        if (currentStreak < 0) {
            throw new IllegalArgumentException("currentStreak must be >= 0");
        }
        if (longestStreak < 0) {
            throw new IllegalArgumentException("longestStreak must be >= 0");
        }
    }

    public static User createNew(UUID id, Username username, String displayName, Instant createdAt) {
        return new User(id, username, displayName, UserDivision.CANDIDATE, 0L, 0, 0, null, createdAt);
    }

    public User withProfile(Username newUsername, String newDisplayName) {
        return new User(
                id,
                newUsername,
                newDisplayName,
                division,
                rankPoints,
                currentStreak,
                longestStreak,
                lastActiveDate,
                createdAt);
    }

    private static String validateDisplayName(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("displayName must not be null");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_DISPLAY_NAME_LENGTH) {
            throw new IllegalArgumentException("displayName must be between 1 and 50 characters");
        }
        return trimmed;
    }
}
