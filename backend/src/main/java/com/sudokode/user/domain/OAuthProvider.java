package com.sudokode.user.domain;

import java.util.Locale;

public enum OAuthProvider {
    GOOGLE,
    GITHUB;

    public static OAuthProvider fromRegistrationId(String registrationId) {
        if (registrationId == null || registrationId.isBlank()) {
            throw new IllegalArgumentException("OAuth provider registrationId must not be blank");
        }
        return switch (registrationId.trim().toLowerCase(Locale.ROOT)) {
            case "google" -> GOOGLE;
            case "github" -> GITHUB;
            default -> throw new IllegalArgumentException("Unsupported OAuth provider: " + registrationId);
        };
    }
}
