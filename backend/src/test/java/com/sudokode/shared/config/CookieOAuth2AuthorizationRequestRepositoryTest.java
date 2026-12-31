package com.sudokode.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;

class CookieOAuth2AuthorizationRequestRepositoryTest {

    private static final String TEST_SECRET = "test-cookie-hmac-secret-at-least-32-bytes-long";

    private final AtomicReference<Instant> currentInstant =
            new AtomicReference<>(Instant.parse("2026-12-29T12:00:00Z"));
    private final Clock mutableClock = new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return currentInstant.get();
        }
    };

    private CookieOAuth2AuthorizationRequestRepository createRepository(boolean secure) {
        return new CookieOAuth2AuthorizationRequestRepository(
                JwtSecretResolver.resolveKeyBytes(TEST_SECRET, false), secure, new ObjectMapper(), mutableClock);
    }

    private OAuth2AuthorizationRequest sampleAuthRequest() {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .clientId("test-google-client-id")
                .redirectUri("http://localhost:8081/login/oauth2/code/google")
                .scopes(Set.of("openid", "profile"))
                .state("state-token-123")
                .additionalParameters(Map.of("access_type", "offline"))
                .attributes(Map.of(OAuth2ParameterNames.REGISTRATION_ID, "google", "nonce", "nonce-456"))
                .authorizationRequestUri(
                        "https://accounts.google.com/o/oauth2/v2/auth?client_id=test-google-client-id&state=state-token-123")
                .build();
    }

    @Test
    void saveAndLoadRoundTripsSignedAuthorizationRequest() {
        CookieOAuth2AuthorizationRequestRepository repo = createRepository(true);
        OAuth2AuthorizationRequest original = sampleAuthRequest();

        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repo.saveAuthorizationRequest(original, new MockHttpServletRequest(), saveResponse);

        String setCookie = saveResponse.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie)
                .isNotNull()
                .contains(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .contains("Secure")
                .contains("Path=/")
                .contains("Max-Age=180");

        String cookieValue = extractCookieValue(setCookie);
        MockHttpServletRequest loadRequest = new MockHttpServletRequest();
        loadRequest.setCookies(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, cookieValue));

        OAuth2AuthorizationRequest loaded = repo.loadAuthorizationRequest(loadRequest);
        assertThat(loaded).isNotNull();
        assertThat(loaded.getAuthorizationUri()).isEqualTo(original.getAuthorizationUri());
        assertThat(loaded.getClientId()).isEqualTo(original.getClientId());
        assertThat(loaded.getRedirectUri()).isEqualTo(original.getRedirectUri());
        assertThat(loaded.getScopes()).containsExactlyInAnyOrderElementsOf(original.getScopes());
        assertThat(loaded.getState()).isEqualTo(original.getState());
        assertThat(loaded.getAttributes()).containsEntry(OAuth2ParameterNames.REGISTRATION_ID, "google");
        assertThat(loaded.getAttributes()).containsEntry("nonce", "nonce-456");
        assertThat(loaded.getAdditionalParameters()).containsEntry("access_type", "offline");
        assertThat(loaded.getAuthorizationRequestUri()).isEqualTo(original.getAuthorizationRequestUri());
    }

    @Test
    void removeAuthorizationRequestReturnsRequestAndClearsCookie() {
        CookieOAuth2AuthorizationRequestRepository repo = createRepository(false);
        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repo.saveAuthorizationRequest(sampleAuthRequest(), new MockHttpServletRequest(), saveResponse);
        String cookieValue = extractCookieValue(saveResponse.getHeader(HttpHeaders.SET_COOKIE));

        MockHttpServletRequest removeRequest = new MockHttpServletRequest();
        removeRequest.setCookies(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, cookieValue));
        MockHttpServletResponse removeResponse = new MockHttpServletResponse();

        OAuth2AuthorizationRequest removed = repo.removeAuthorizationRequest(removeRequest, removeResponse);
        assertThat(removed).isNotNull();
        assertThat(removed.getState()).isEqualTo("state-token-123");

        String clearHeader = removeResponse.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(clearHeader)
                .isNotNull()
                .contains(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                .contains("Max-Age=0")
                .doesNotContain("; Secure");
    }

    @Test
    void tamperedSignatureOrPayloadIsRejected() {
        CookieOAuth2AuthorizationRequestRepository repo = createRepository(false);
        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repo.saveAuthorizationRequest(sampleAuthRequest(), new MockHttpServletRequest(), saveResponse);
        String valid = extractCookieValue(saveResponse.getHeader(HttpHeaders.SET_COOKIE));
        String[] parts = valid.split("\\.");

        String tamperedPayload = parts[0].substring(0, parts[0].length() - 2) + "AA." + parts[1];
        MockHttpServletRequest payloadReq = new MockHttpServletRequest();
        payloadReq.setCookies(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, tamperedPayload));
        assertThat(repo.loadAuthorizationRequest(payloadReq)).isNull();

        String tamperedSig = parts[0] + "." + parts[1].substring(0, parts[1].length() - 2) + "AA";
        MockHttpServletRequest sigReq = new MockHttpServletRequest();
        sigReq.setCookies(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, tamperedSig));
        assertThat(repo.loadAuthorizationRequest(sigReq)).isNull();

        MockHttpServletRequest garbageReq = new MockHttpServletRequest();
        garbageReq.setCookies(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, "not-valid-cookie"));
        assertThat(repo.loadAuthorizationRequest(garbageReq)).isNull();
    }

    @Test
    void expiredAuthorizationRequestCookieIsRejected() {
        CookieOAuth2AuthorizationRequestRepository repo = createRepository(false);
        MockHttpServletResponse saveResponse = new MockHttpServletResponse();
        repo.saveAuthorizationRequest(sampleAuthRequest(), new MockHttpServletRequest(), saveResponse);
        String cookieValue = extractCookieValue(saveResponse.getHeader(HttpHeaders.SET_COOKIE));

        currentInstant.set(Instant.parse("2026-12-29T12:03:01Z"));
        MockHttpServletRequest loadRequest = new MockHttpServletRequest();
        loadRequest.setCookies(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, cookieValue));

        assertThat(repo.loadAuthorizationRequest(loadRequest)).isNull();
    }

    @Test
    void savingNullClearsCookie() {
        CookieOAuth2AuthorizationRequestRepository repo = createRepository(false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        repo.saveAuthorizationRequest(null, new MockHttpServletRequest(), response);

        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
                .contains(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                .contains("Max-Age=0");
    }

    private String extractCookieValue(String setCookieHeader) {
        String prefix = CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=";
        int start = setCookieHeader.indexOf(prefix) + prefix.length();
        int end = setCookieHeader.indexOf(';', start);
        return end == -1 ? setCookieHeader.substring(start) : setCookieHeader.substring(start, end);
    }
}
