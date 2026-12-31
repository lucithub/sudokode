package com.sudokode.shared.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;

class NoOpOAuth2AuthorizedClientServiceTest {

    private final NoOpOAuth2AuthorizedClientService service = new NoOpOAuth2AuthorizedClientService();

    @Test
    void doesNotRetainAuthorizedClientAfterSave() {
        OAuth2AuthorizedClient client = mock(OAuth2AuthorizedClient.class);
        when(client.getClientRegistration()).thenThrow(new AssertionError("must not be touched"));
        Authentication principal = mock(Authentication.class);
        when(principal.getName()).thenReturn("user");

        service.saveAuthorizedClient(client, principal);

        OAuth2AuthorizedClient loaded = service.loadAuthorizedClient("google", "user");
        assertThat(loaded).isNull();
        service.removeAuthorizedClient("google", "user");
    }
}
