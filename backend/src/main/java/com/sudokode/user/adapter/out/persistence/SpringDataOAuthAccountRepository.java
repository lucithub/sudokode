package com.sudokode.user.adapter.out.persistence;

import com.sudokode.user.domain.OAuthProvider;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataOAuthAccountRepository extends JpaRepository<OAuthAccountJpaEntity, UUID> {

    Optional<OAuthAccountJpaEntity> findByProviderAndProviderUserId(OAuthProvider provider, String providerUserId);
}
