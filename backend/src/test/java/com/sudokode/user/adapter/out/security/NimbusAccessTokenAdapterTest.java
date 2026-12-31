package com.sudokode.user.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.shared.config.JwtSecretResolver;
import com.sudokode.shared.config.SecurityProperties;
import com.sudokode.user.application.port.out.AccessTokenIssuerPort.IssuedAccessToken;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class NimbusAccessTokenAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-29T10:00:00Z");
    private static final long FIFTEEN_MINUTES = 900L;
    private static final String BASE64_32B_SECRET =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));
    private static final String UTF8_NON_BASE64_SECRET = "local-dev-secret-not-base64-at-least-32-chars!";

    @Test
    void issuesAndVerifiesHs256AccessTokenWithExpectedClaimsUsingBase64Secret() {
        MockEnvironment env = new MockEnvironment().withProperty("dummy", "1");
        env.setActiveProfiles("prod");
        SecurityProperties properties = properties(BASE64_32B_SECRET, FIFTEEN_MINUTES);
        NimbusAccessTokenAdapter adapter =
                new NimbusAccessTokenAdapter(properties, env, Clock.fixed(NOW, ZoneOffset.UTC));
        User user = User.createNew(UUID.randomUUID(), Username.of("ada_lovelace"), "Ada Lovelace", NOW);

        IssuedAccessToken issued = adapter.issue(user);

        assertThat(issued.expiresInSeconds()).isEqualTo(FIFTEEN_MINUTES);
        SecretKey key = JwtSecretResolver.resolveSecretKey(BASE64_32B_SECRET, true);
        JwtDecoder decoder = fixedClockDecoder(key);
        Jwt jwt = decoder.decode(issued.token());

        assertThat(jwt.getHeaders().get("alg")).isEqualTo("HS256");
        assertThat(jwt.getSubject()).isEqualTo(user.id().toString());
        assertThat(jwt.getClaimAsString("username")).isEqualTo("ada_lovelace");
        assertThat(jwt.getIssuedAt()).isEqualTo(NOW);
        assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plusSeconds(FIFTEEN_MINUTES));
    }

    @Test
    void acceptsUtf8SecretAtLeast32BytesInNonProd() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        SecurityProperties properties = properties(UTF8_NON_BASE64_SECRET, FIFTEEN_MINUTES);
        NimbusAccessTokenAdapter adapter =
                new NimbusAccessTokenAdapter(properties, env, Clock.fixed(NOW, ZoneOffset.UTC));
        User user = User.createNew(UUID.randomUUID(), Username.of("grace_hopper"), "Grace", NOW);

        IssuedAccessToken issued = adapter.issue(user);
        SecretKey key = JwtSecretResolver.resolveSecretKey(UTF8_NON_BASE64_SECRET, false);
        JwtDecoder decoder = fixedClockDecoder(key);
        Jwt jwt = decoder.decode(issued.token());

        assertThat(jwt.getSubject()).isEqualTo(user.id().toString());
        assertThat(jwt.getClaimAsString("username")).isEqualTo("grace_hopper");
    }

    @Test
    void fallsBackToUtf8InNonProdWhen32CharBase64AlphabetDecodesUnder32Bytes() {
        String thirtyTwoAlphaChars = "12345678901234567890123456789012"; // Base64 decodes to 24 bytes
        assertThat(JwtSecretResolver.resolveKeyBytes(thirtyTwoAlphaChars, false))
                .hasSize(32);
        assertThatThrownBy(() -> JwtSecretResolver.resolveKeyBytes(thirtyTwoAlphaChars, true))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failsFastInNonProdOnBlankOrShortSecret() {
        MockEnvironment devEnv = new MockEnvironment();
        devEnv.setActiveProfiles("test");

        assertThatThrownBy(() -> new NimbusAccessTokenAdapter(
                        properties("   ", FIFTEEN_MINUTES), devEnv, Clock.fixed(NOW, ZoneOffset.UTC)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new NimbusAccessTokenAdapter(
                        properties("too-short-secret", FIFTEEN_MINUTES), devEnv, Clock.fixed(NOW, ZoneOffset.UTC)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failsFastInProdOnBlankShortPlaceholderOrNonBase64Secret() {
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");

        assertProdRejected(prodEnv, "");
        assertProdRejected(prodEnv, "short-secret");
        assertProdRejected(prodEnv, "replace_with_at_least_256_bit_base64_encoded_secret_key");
        assertProdRejected(prodEnv, "CHANGE_ME_12345678901234567890123456789012345");
        assertProdRejected(prodEnv, UTF8_NON_BASE64_SECRET);
    }

    private void assertProdRejected(MockEnvironment env, String secret) {
        assertThatThrownBy(() -> new NimbusAccessTokenAdapter(
                        properties(secret, FIFTEEN_MINUTES), env, Clock.fixed(NOW, ZoneOffset.UTC)))
                .isInstanceOf(IllegalStateException.class);
    }

    private JwtDecoder fixedClockDecoder(SecretKey key) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
        decoder.setJwtValidator(timestampValidator);
        return decoder;
    }

    private SecurityProperties properties(String secret, long accessTtlSeconds) {
        return new SecurityProperties(new SecurityProperties.Jwt(secret, accessTtlSeconds, 604800L), null, null, null);
    }
}
