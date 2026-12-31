package com.sudokode.user.adapter.out.persistence;

import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import com.sudokode.user.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class RefreshTokenPersistenceAdapter implements RefreshTokenRepositoryPort {

    private final SpringDataRefreshTokenRepository repository;
    private final UserPersistenceMapper mapper;

    RefreshTokenPersistenceAdapter(SpringDataRefreshTokenRepository repository, UserPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        RefreshTokenJpaEntity saved = repository.save(mapper.toEntity(refreshToken));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash) {
        return repository.findByTokenHashForUpdate(tokenHash).map(mapper::toDomain);
    }

    @Override
    public int revokeFamily(UUID familyId, Instant revokedAt) {
        return repository.revokeFamily(familyId, revokedAt);
    }
}
