package com.sudokode.user.adapter.out.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.sudokode.shared.config.JwtSecretResolver;
import com.sudokode.shared.config.SecurityProperties;
import com.sudokode.user.application.port.out.AccessTokenIssuerPort;
import com.sudokode.user.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import javax.crypto.SecretKey;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

@Component
public class NimbusAccessTokenAdapter implements AccessTokenIssuerPort {

    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final long accessTokenTtlSeconds;

    public NimbusAccessTokenAdapter(SecurityProperties securityProperties, Environment environment, Clock clock) {
        Objects.requireNonNull(securityProperties, "securityProperties must not be null");
        Objects.requireNonNull(environment, "environment must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");

        SecurityProperties.Jwt jwtConfig = securityProperties.jwt();
        if (jwtConfig.accessTokenTtlSeconds() <= 0) {
            throw new IllegalArgumentException("accessTokenTtlSeconds must be > 0");
        }
        boolean prod = environment.acceptsProfiles(Profiles.of("prod"));
        SecretKey secretKey = JwtSecretResolver.resolveSecretKey(jwtConfig.secret(), prod);

        this.jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        this.accessTokenTtlSeconds = jwtConfig.accessTokenTtlSeconds();
    }

    @Override
    public IssuedAccessToken issue(User user) {
        Objects.requireNonNull(user, "user must not be null");
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.id().toString())
                .claim("username", user.username().value())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(accessTokenTtlSeconds))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String tokenValue =
                jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedAccessToken(tokenValue, accessTokenTtlSeconds);
    }
}
