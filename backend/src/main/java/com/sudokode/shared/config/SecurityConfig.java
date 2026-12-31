package com.sudokode.shared.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudokode.shared.web.ApiAccessDeniedHandler;
import com.sudokode.shared.web.ApiAuthenticationEntryPoint;
import com.sudokode.shared.web.UserRateLimitFilter;
import io.github.bucket4j.TimeMeter;
import java.time.Clock;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

    private static final String[] PERMIT_ALL_PATHS = {
        "/actuator/health/**",
        "/api/v1/system/ping",
        "/api/v1/auth/refresh",
        "/api/v1/auth/logout",
        "/oauth2/**",
        "/login/oauth2/**",
        "/api/v1/docs/**",
        "/api/v1/swagger-ui/**",
        "/api/v1/swagger-ui.html"
    };

    @Bean
    public OAuth2AuthorizedClientService oauth2AuthorizedClientService() {
        return new NoOpOAuth2AuthorizedClientService();
    }

    @Bean
    public JwtDecoder jwtDecoder(SecurityProperties securityProperties, Environment environment) {
        SecretKey secretKey = resolveSecretKey(securityProperties, environment);
        return NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public CookieOAuth2AuthorizationRequestRepository oauth2AuthorizationRequestRepository(
            SecurityProperties securityProperties, Environment environment, ObjectMapper objectMapper, Clock clock) {
        boolean prod = environment.acceptsProfiles(Profiles.of("prod"));
        byte[] keyBytes =
                JwtSecretResolver.resolveKeyBytes(securityProperties.jwt().secret(), prod);
        return new CookieOAuth2AuthorizationRequestRepository(
                keyBytes, securityProperties.cookie().secure(), objectMapper, clock);
    }

    @Bean
    public ApiAuthenticationEntryPoint apiAuthenticationEntryPoint(ObjectMapper objectMapper, Clock clock) {
        return new ApiAuthenticationEntryPoint(objectMapper, clock);
    }

    @Bean
    public ApiAccessDeniedHandler apiAccessDeniedHandler(ObjectMapper objectMapper, Clock clock) {
        return new ApiAccessDeniedHandler(objectMapper, clock);
    }

    @Bean
    public TimeMeter rateLimitTimeMeter() {
        return TimeMeter.SYSTEM_MILLISECONDS;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityProperties securityProperties,
            ObjectMapper objectMapper,
            Clock clock,
            TimeMeter rateLimitTimeMeter,
            JwtDecoder jwtDecoder,
            OAuth2AuthorizedClientService oauth2AuthorizedClientService,
            CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository,
            ApiAuthenticationEntryPoint apiAuthenticationEntryPoint,
            ApiAccessDeniedHandler apiAccessDeniedHandler,
            @Qualifier("oauth2LoginSuccessHandler") AuthenticationSuccessHandler oauth2LoginSuccessHandler,
            @Qualifier("oauth2LoginFailureHandler") AuthenticationFailureHandler oauth2LoginFailureHandler)
            throws Exception {
        // Instantiate filter directly (not as a Spring @Bean) to prevent duplicate servlet-container registration.
        UserRateLimitFilter userRateLimitFilter = new UserRateLimitFilter(
                securityProperties.rateLimit().userRequestsPerMinute(), objectMapper, clock, rateLimitTimeMeter);

        http.sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.requestMatchers(PERMIT_ALL_PATHS)
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(apiAuthenticationEntryPoint)
                        .accessDeniedHandler(apiAccessDeniedHandler))
                .oauth2Login(oauth2 -> oauth2.authorizationEndpoint(
                                authz -> authz.authorizationRequestRepository(authorizationRequestRepository))
                        .authorizedClientService(oauth2AuthorizedClientService)
                        .successHandler(oauth2LoginSuccessHandler)
                        .failureHandler(oauth2LoginFailureHandler))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.decoder(jwtDecoder))
                        .authenticationEntryPoint(apiAuthenticationEntryPoint)
                        .accessDeniedHandler(apiAccessDeniedHandler))
                .addFilterAfter(userRateLimitFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    private SecretKey resolveSecretKey(SecurityProperties securityProperties, Environment environment) {
        boolean prod = environment.acceptsProfiles(Profiles.of("prod"));
        return JwtSecretResolver.resolveSecretKey(securityProperties.jwt().secret(), prod);
    }
}
