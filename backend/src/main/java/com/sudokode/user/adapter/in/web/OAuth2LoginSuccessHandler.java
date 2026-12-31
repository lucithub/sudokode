package com.sudokode.user.adapter.in.web;

import com.sudokode.shared.config.CookieOAuth2AuthorizationRequestRepository;
import com.sudokode.shared.config.SecurityProperties;
import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.application.port.in.ProvisionOAuthUserUseCase;
import com.sudokode.user.application.port.in.ProvisionedSession;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component("oauth2LoginSuccessHandler")
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);

    private final ProvisionOAuthUserUseCase provisionOAuthUserUseCase;
    private final OAuth2UserProfileExtractor profileExtractor;
    private final RefreshCookieFactory refreshCookieFactory;
    private final CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;
    private final AuthenticationFailureHandler failureHandler;
    private final String successRedirectUrl;

    public OAuth2LoginSuccessHandler(
            ProvisionOAuthUserUseCase provisionOAuthUserUseCase,
            OAuth2UserProfileExtractor profileExtractor,
            RefreshCookieFactory refreshCookieFactory,
            CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository,
            @Qualifier("oauth2LoginFailureHandler") AuthenticationFailureHandler failureHandler,
            SecurityProperties securityProperties) {
        this.provisionOAuthUserUseCase = Objects.requireNonNull(provisionOAuthUserUseCase);
        this.profileExtractor = Objects.requireNonNull(profileExtractor);
        this.refreshCookieFactory = Objects.requireNonNull(refreshCookieFactory);
        this.authorizationRequestRepository = Objects.requireNonNull(authorizationRequestRepository);
        this.failureHandler = Objects.requireNonNull(failureHandler);
        this.successRedirectUrl =
                Objects.requireNonNull(securityProperties.redirect().successUrl());
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
            failureHandler.onAuthenticationFailure(
                    request, response, new BadCredentialsException("Unsupported authentication token"));
            return;
        }

        ProvisionedSession session;
        try {
            ProvisionOAuthUserCommand command =
                    profileExtractor.extract(oauthToken.getAuthorizedClientRegistrationId(), oauthToken.getPrincipal());
            session = provisionOAuthUserUseCase.execute(command);
        } catch (IllegalArgumentException ex) {
            log.warn(
                    "Invalid OAuth2 profile payload from provider: {}", oauthToken.getAuthorizedClientRegistrationId());
            failureHandler.onAuthenticationFailure(
                    request, response, new BadCredentialsException("Invalid OAuth2 profile"));
            return;
        }

        SecurityContextHolder.clearContext();
        authorizationRequestRepository.clearCookie(response);
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                refreshCookieFactory.createRefreshCookie(session.refreshToken()).toString());
        response.sendRedirect(successRedirectUrl);
    }
}
