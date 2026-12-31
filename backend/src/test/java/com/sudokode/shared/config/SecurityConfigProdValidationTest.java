package com.sudokode.shared.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class SecurityConfigProdValidationTest {

    @Test
    void jwtDecoderRejectsPlaceholderAndWeakSecretsInProdProfile() {
        SecurityConfig config = new SecurityConfig();
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");

        SecurityProperties placeholderProps = new SecurityProperties(
                new SecurityProperties.Jwt("replace_with_real_secret_value_long_enough", 900L, 604800L),
                new SecurityProperties.Cookie("sk_refresh", true, "Lax", "/api/v1/auth"),
                new SecurityProperties.RateLimit(60),
                new SecurityProperties.Redirect("/auth/callback", "/auth/callback?error=oauth_failed"));

        assertThatThrownBy(() -> config.jwtDecoder(placeholderProps, prodEnv))
                .isInstanceOf(IllegalStateException.class);

        SecurityProperties weakProps = new SecurityProperties(
                new SecurityProperties.Jwt("short", 900L, 604800L),
                new SecurityProperties.Cookie("sk_refresh", true, "Lax", "/api/v1/auth"),
                new SecurityProperties.RateLimit(60),
                new SecurityProperties.Redirect("/auth/callback", "/auth/callback?error=oauth_failed"));

        assertThatThrownBy(() -> config.jwtDecoder(weakProps, prodEnv)).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> config.oauth2AuthorizationRequestRepository(
                        placeholderProps, prodEnv, new ObjectMapper(), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }
}
