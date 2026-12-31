package com.sudokode.user.application.port.in;

import com.sudokode.user.domain.User;
import java.time.Instant;

public sealed interface RefreshOutcome permits RefreshOutcome.Rotated, RefreshOutcome.Invalid {

    record Rotated(
            User user,
            String accessToken,
            long accessTokenExpiresInSeconds,
            String refreshToken,
            Instant refreshExpiresAt)
            implements RefreshOutcome {}

    record Invalid(String reason) implements RefreshOutcome {}
}
