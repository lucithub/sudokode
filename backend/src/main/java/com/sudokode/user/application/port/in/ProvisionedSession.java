package com.sudokode.user.application.port.in;

import com.sudokode.user.domain.User;
import java.time.Instant;
import java.util.Objects;

public record ProvisionedSession(User user, String refreshToken, Instant refreshExpiresAt) {

    public ProvisionedSession {
        Objects.requireNonNull(user, "user must not be null");
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new IllegalArgumentException("refreshToken must not be blank");
        }
        Objects.requireNonNull(refreshExpiresAt, "refreshExpiresAt must not be null");
    }
}
