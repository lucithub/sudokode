package com.sudokode.shared.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;

/**
 * Discards provider tokens: the API only needs the provider identity at login time, so access and refresh tokens
 * issued by the identity provider must never be retained in memory.
 */
public class NoOpOAuth2AuthorizedClientService implements OAuth2AuthorizedClientService {

    @Override
    @SuppressWarnings("unchecked")
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(
            String clientRegistrationId, String principalName) {
        return null;
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient authorizedClient, Authentication principal) {
        // intentionally discarded
    }

    @Override
    public void removeAuthorizedClient(String clientRegistrationId, String principalName) {
        // nothing stored
    }
}
