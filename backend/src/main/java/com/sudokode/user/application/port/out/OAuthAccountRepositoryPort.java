package com.sudokode.user.application.port.out;

import com.sudokode.user.domain.OAuthProvider;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OAuthAccountRepositoryPort {

    void save(UUID id, UUID userId, OAuthProvider provider, String providerUserId, Instant createdAt);

    Optional<UUID> findUserIdByProviderAndProviderUserId(OAuthProvider provider, String providerUserId);
}
