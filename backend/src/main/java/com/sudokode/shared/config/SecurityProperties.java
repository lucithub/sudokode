package com.sudokode.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sudokode.security")
public record SecurityProperties(Jwt jwt, Cookie cookie, RateLimit rateLimit, Redirect redirect) {

    public SecurityProperties {
        jwt = jwt != null ? jwt : new Jwt("", 900L, 604800L);
        cookie = cookie != null ? cookie : new Cookie("sk_refresh", false, "Lax", "/api/v1/auth");
        rateLimit = rateLimit != null ? rateLimit : new RateLimit(60);
        redirect = redirect != null ? redirect : new Redirect("/auth/callback", "/auth/callback?error=oauth_failed");
    }

    public record Jwt(String secret, long accessTokenTtlSeconds, long refreshTokenTtlSeconds) {}

    public record Cookie(String name, boolean secure, String sameSite, String path) {}

    public record RateLimit(int userRequestsPerMinute) {}

    public record Redirect(String successUrl, String failureUrl) {}
}
