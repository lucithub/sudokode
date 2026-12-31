package com.sudokode.user.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudokode.shared.config.CookieOAuth2AuthorizationRequestRepository;
import com.sudokode.shared.web.RequestIdFilter;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class AuthFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("oauth2LoginSuccessHandler")
    private AuthenticationSuccessHandler successHandler;

    @Autowired
    @Qualifier("oauth2LoginFailureHandler")
    private AuthenticationFailureHandler failureHandler;

    @Test
    void oauth2InitiationSetsSignedCookieWithoutCreatingHttpSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().isFound())
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).startsWith("https://accounts.google.com/o/oauth2/v2/auth");
        assertThat(result.getRequest().getSession(false)).isNull();

        List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).noneMatch(cookie -> cookie.startsWith("JSESSIONID="));
        assertThat(setCookies)
                .anyMatch(cookie -> cookie.startsWith(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                        && cookie.contains("HttpOnly")
                        && cookie.contains("SameSite=Lax")
                        && cookie.contains("Max-Age=180"));
    }

    @Test
    void tamperedAuthRequestCookieRedirectsToFailureWithoutRefreshCookieOrSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/login/oauth2/code/google")
                        .param("code", "fake-code")
                        .param("state", "fake-state")
                        .cookie(new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, "tampered.cookie")))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "/auth/callback?error=oauth_failed"))
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
        List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).noneMatch(cookie -> cookie.startsWith("JSESSIONID="));
        assertThat(setCookies).noneMatch(cookie -> cookie.startsWith("sk_refresh=") && !cookie.contains("Max-Age=0"));
        assertThat(setCookies)
                .anyMatch(cookie -> cookie.startsWith(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                        && cookie.contains("Max-Age=0"));
    }

    @Test
    void callbackWithoutAuthRequestCookieRedirectsToFailureWithoutRefreshCookieOrSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/login/oauth2/code/google")
                        .param("code", "fake-code")
                        .param("state", "fake-state"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "/auth/callback?error=oauth_failed"))
                .andReturn();

        assertNoSessionNorRefreshCookie(result);
    }

    @Test
    void callbackWithValidCookieButMismatchedOrMissingStateRedirectsToFailure() throws Exception {
        MvcResult init = mockMvc.perform(get("/oauth2/authorization/google")).andReturn();
        String cookieValue = init.getResponse()
                .getCookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME)
                .getValue();
        Cookie authCookie = new Cookie(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME, cookieValue);

        MvcResult mismatched = mockMvc.perform(get("/login/oauth2/code/google")
                        .param("code", "fake-code")
                        .param("state", "attacker-state")
                        .cookie(authCookie))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "/auth/callback?error=oauth_failed"))
                .andReturn();
        assertNoSessionNorRefreshCookie(mismatched);

        MvcResult missing = mockMvc.perform(get("/login/oauth2/code/google")
                        .param("code", "fake-code")
                        .cookie(authCookie))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "/auth/callback?error=oauth_failed"))
                .andReturn();
        assertNoSessionNorRefreshCookie(missing);
    }

    private void assertNoSessionNorRefreshCookie(MvcResult result) {
        assertThat(result.getRequest().getSession(false)).isNull();
        List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).noneMatch(cookie -> cookie.startsWith("JSESSIONID="));
        assertThat(setCookies).noneMatch(cookie -> cookie.startsWith("sk_refresh=") && !cookie.contains("Max-Age=0"));
    }

    @Test
    void oauth2FailureHandlerRedirectsAndClearsCookies() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        failureHandler.onAuthenticationFailure(request, response, new BadCredentialsException("oauth failed"));

        assertThat(response.getStatus()).isEqualTo(302);
        assertThat(response.getRedirectedUrl()).isEqualTo("/auth/callback?error=oauth_failed");
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE))
                .anyMatch(cookie -> cookie.startsWith(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                        && cookie.contains("Max-Age=0"))
                .anyMatch(cookie -> cookie.startsWith("sk_refresh=") && cookie.contains("Max-Age=0"));
    }

    @Test
    void fullOAuthSuccessRefreshRotationReplayRevocationMeAndLogoutFlow() throws Exception {
        String providerUserId = "google-" + UUID.randomUUID();
        String firstRefresh = performOAuthSuccess("google", providerUserId, "Grace Hopper");

        // Rotate firstRefresh -> secondRefresh + accessToken
        MvcResult refreshResult = mockMvc.perform(
                        post("/api/v1/auth/refresh").cookie(new Cookie("sk_refresh", firstRefresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.id").isString())
                .andExpect(jsonPath("$.user.username").value("grace_hopper"))
                .andExpect(jsonPath("$.user.displayName").value("Grace Hopper"))
                .andReturn();

        JsonNode refreshBody = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        String accessToken = refreshBody.get("accessToken").asText();
        String userId = refreshBody.get("user").get("id").asText();
        String secondRefresh = extractRefreshCookie(refreshResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE));
        assertThat(secondRefresh).isNotBlank().isNotEqualTo(firstRefresh);
        assertThat(refreshResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .noneMatch(cookie -> cookie.startsWith("JSESSIONID="));

        // GET /api/v1/auth/me with valid Bearer JWT
        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.username").value("grace_hopper"))
                .andExpect(jsonPath("$.displayName").value("Grace Hopper"));

        // GET /api/v1/auth/me without token -> 401 ApiErrorResponse
        mockMvc.perform(get("/api/v1/auth/me").header(RequestIdFilter.HEADER_NAME, "req-me-401"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").value("req-me-401"));

        // Replay rotated firstRefresh -> 401 INVALID_REFRESH_TOKEN + clear cookie + revoke ENTIRE family in Postgres
        MvcResult replayResult = mockMvc.perform(
                        post("/api/v1/auth/refresh").cookie(new Cookie("sk_refresh", firstRefresh)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"))
                .andReturn();

        assertThat(replayResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .anyMatch(cookie -> cookie.startsWith("sk_refresh=") && cookie.contains("Max-Age=0"));

        Integer unrevokedCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refresh_tokens WHERE user_id = ?::uuid AND revoked_at IS NULL",
                Integer.class,
                userId);
        assertThat(unrevokedCount).isZero();

        // Successor token in same family must also fail 401
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("sk_refresh", secondRefresh)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));

        // Fresh login -> logout -> 204 + cookie cleared + subsequent refresh 401
        String freshRefresh = performOAuthSuccess("google", providerUserId, "Grace Hopper");
        MvcResult logoutResult = mockMvc.perform(
                        post("/api/v1/auth/logout").cookie(new Cookie("sk_refresh", freshRefresh)))
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(logoutResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .anyMatch(cookie -> cookie.startsWith("sk_refresh=") && cookie.contains("Max-Age=0"));

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("sk_refresh", freshRefresh)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void invalidBearerTokenReturns401ApiErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-valid-jwt")
                        .header(RequestIdFilter.HEADER_NAME, "req-bad-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").value("req-bad-jwt"));
    }

    private String performOAuthSuccess(String registrationId, String providerUserId, String name) throws Exception {
        DefaultOAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("sub", providerUserId, "name", name, "email", "ignored@example.com"),
                "sub");
        OAuth2AuthenticationToken authToken =
                new OAuth2AuthenticationToken(principal, principal.getAuthorities(), registrationId);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        successHandler.onAuthenticationSuccess(request, response, authToken);

        assertThat(response.getStatus()).isEqualTo(302);
        assertThat(response.getRedirectedUrl()).isEqualTo("/auth/callback");
        List<String> setCookies = response.getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).noneMatch(cookie -> cookie.startsWith("JSESSIONID="));
        assertThat(setCookies)
                .anyMatch(cookie -> cookie.startsWith("sk_refresh=")
                        && cookie.contains("HttpOnly")
                        && cookie.contains("SameSite=Lax")
                        && cookie.contains("Path=/api/v1/auth")
                        && cookie.contains("Max-Age=604800"));
        assertThat(setCookies)
                .anyMatch(cookie -> cookie.startsWith(CookieOAuth2AuthorizationRequestRepository.COOKIE_NAME + "=")
                        && cookie.contains("Max-Age=0"));
        return extractRefreshCookie(setCookies);
    }

    private String extractRefreshCookie(List<String> setCookieHeaders) {
        String header = setCookieHeaders.stream()
                .filter(c -> c.startsWith("sk_refresh="))
                .findFirst()
                .orElseThrow();
        int start = "sk_refresh=".length();
        int end = header.indexOf(';', start);
        return end == -1 ? header.substring(start) : header.substring(start, end);
    }
}
