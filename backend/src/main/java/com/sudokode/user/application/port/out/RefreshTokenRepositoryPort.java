package com.sudokode.user.application.port.out;

import com.sudokode.user.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepositoryPort {

    RefreshToken save(RefreshToken refreshToken);

    Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash);

    int revokeFamily(UUID familyId, Instant revokedAt);
}
