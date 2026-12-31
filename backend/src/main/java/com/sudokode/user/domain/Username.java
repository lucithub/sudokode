package com.sudokode.user.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public record Username(String value) {

    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 24;
    private static final int SUFFIX_TOTAL_LENGTH = 5; // "_" + 4 hex chars
    private static final Pattern VALID_PATTERN = Pattern.compile("^[a-z0-9_]{3,24}$");
    private static final Pattern FOUR_HEX_PATTERN = Pattern.compile("^[0-9a-f]{4}$");
    private static final Pattern NON_ALLOWED_CHARS = Pattern.compile("[^a-z0-9_]+");
    private static final Pattern EDGE_UNDERSCORES = Pattern.compile("(^_+)|(_+$)");

    private static final Set<String> RESERVED = Set.of(
            "admin",
            "api",
            "auth",
            "callback",
            "daily",
            "duel",
            "duels",
            "explore",
            "game",
            "games",
            "health",
            "help",
            "home",
            "leaderboard",
            "login",
            "logout",
            "me",
            "oauth",
            "oauth2",
            "play",
            "privacy",
            "profile",
            "puzzles",
            "ranking",
            "rankings",
            "register",
            "root",
            "settings",
            "signup",
            "stats",
            "sudokode",
            "support",
            "system",
            "terms",
            "user",
            "users");

    public Username {
        if (value == null) {
            throw new InvalidUsernameException("Username must not be null");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!VALID_PATTERN.matcher(normalized).matches()) {
            throw new InvalidUsernameException(
                    "Username must be 3-24 characters using only lowercase letters, digits, and underscores");
        }
        if (RESERVED.contains(normalized)) {
            throw new InvalidUsernameException("Username '" + normalized + "' is reserved");
        }
        value = normalized;
    }

    public static Username of(String raw) {
        return new Username(raw);
    }

    public static Username fromSeed(String rawSeed, Supplier<String> fourHexSupplier) {
        Objects.requireNonNull(fourHexSupplier, "fourHexSupplier must not be null");
        if (rawSeed != null && !rawSeed.isBlank()) {
            String sanitized = sanitize(rawSeed);
            if (VALID_PATTERN.matcher(sanitized).matches() && !RESERVED.contains(sanitized)) {
                return new Username(sanitized);
            }
        }
        return fallback(fourHexSupplier.get());
    }

    public static Username fallback(String fourHex) {
        return new Username("solver_" + validateFourHex(fourHex));
    }

    public Username withCollisionSuffix(String fourHex) {
        String hex = validateFourHex(fourHex);
        int maxBaseLength = MAX_LENGTH - SUFFIX_TOTAL_LENGTH;
        String base = value.length() > maxBaseLength ? value.substring(0, maxBaseLength) : value;
        base = EDGE_UNDERSCORES.matcher(base).replaceAll("");
        if (base.isEmpty()) {
            base = "solver";
        }
        return new Username(base + "_" + hex);
    }

    private static String sanitize(String rawSeed) {
        String lower = rawSeed.trim().toLowerCase(Locale.ROOT);
        String collapsed = NON_ALLOWED_CHARS.matcher(lower).replaceAll("_");
        String trimmed = EDGE_UNDERSCORES.matcher(collapsed).replaceAll("");
        if (trimmed.length() > MAX_LENGTH) {
            trimmed = trimmed.substring(0, MAX_LENGTH);
            trimmed = EDGE_UNDERSCORES.matcher(trimmed).replaceAll("");
        }
        return trimmed;
    }

    private static String validateFourHex(String fourHex) {
        if (fourHex == null || !FOUR_HEX_PATTERN.matcher(fourHex).matches()) {
            throw new IllegalArgumentException("Collision suffix must be 4 lowercase hexadecimal characters");
        }
        return fourHex;
    }
}
