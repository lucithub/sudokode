package com.sudokode.user.adapter.out.persistence;

import com.sudokode.user.application.port.out.OAuthAccountRepositoryPort;
import com.sudokode.user.domain.OAuthProvider;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class OAuthAccountPersistenceAdapter implements OAuthAccountRepositoryPort {

    private final SpringDataOAuthAccountRepository repository;

    OAuthAccountPersistenceAdapter(SpringDataOAuthAccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(UUID id, UUID userId, OAuthProvider provider, String providerUserId, Instant createdAt) {
        repository.save(new OAuthAccountJpaEntity(id, userId, provider, providerUserId, createdAt));
    }

    @Override
    public Optional<UUID> findUserIdByProviderAndProviderUserId(OAuthProvider provider, String providerUserId) {
        return repository
                .findByProviderAndProviderUserId(provider, providerUserId)
                .map(OAuthAccountJpaEntity::getUserId);
    }
}
