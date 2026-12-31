package com.sudokode.user.adapter.in.web;

import com.sudokode.shared.config.CookieOAuth2AuthorizationRequestRepository;
import com.sudokode.shared.config.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

@Component("oauth2LoginFailureHandler")
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginFailureHandler.class);

    private final CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;
    private final RefreshCookieFactory refreshCookieFactory;
    private final String failureRedirectUrl;

    public OAuth2LoginFailureHandler(
            CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository,
            RefreshCookieFactory refreshCookieFactory,
            SecurityProperties securityProperties) {
        this.authorizationRequestRepository = Objects.requireNonNull(authorizationRequestRepository);
        this.refreshCookieFactory = Objects.requireNonNull(refreshCookieFactory);
        this.failureRedirectUrl =
                Objects.requireNonNull(securityProperties.redirect().failureUrl());
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        log.warn("OAuth2 login failed: {}", exception.getClass().getSimpleName());
        SecurityContextHolder.clearContext();
        authorizationRequestRepository.clearCookie(response);
        response.addHeader(
                HttpHeaders.SET_COOKIE, refreshCookieFactory.createClearCookie().toString());
        response.sendRedirect(failureRedirectUrl);
    }
}
