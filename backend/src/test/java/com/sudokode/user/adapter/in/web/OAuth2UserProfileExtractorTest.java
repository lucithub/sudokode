package com.sudokode.user.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.domain.OAuthProvider;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

class OAuth2UserProfileExtractorTest {

    private final OAuth2UserProfileExtractor extractor = new OAuth2UserProfileExtractor();

    @Test
    void extractsGoogleProfileFromSubAndNameWithoutReadingEmail() {
        OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("sub", "google-sub-12345", "name", "Ada Lovelace", "email", "ada@example.com"),
                "sub");

        ProvisionOAuthUserCommand command = extractor.extract("google", principal);

        assertThat(command.provider()).isEqualTo(OAuthProvider.GOOGLE);
        assertThat(command.providerUserId()).isEqualTo("google-sub-12345");
        assertThat(command.preferredUsername()).isEqualTo("Ada Lovelace");
        assertThat(command.displayName()).isEqualTo("Ada Lovelace");
    }

    @Test
    void extractsGithubProfileWithNumericIdAndFallsBackDisplayNameToLogin() {
        OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("id", 987654321L, "login", "octo_coder", "name", "   ", "email", "octo@example.com"),
                "id");

        ProvisionOAuthUserCommand command = extractor.extract("github", principal);

        assertThat(command.provider()).isEqualTo(OAuthProvider.GITHUB);
        assertThat(command.providerUserId()).isEqualTo("987654321");
        assertThat(command.preferredUsername()).isEqualTo("octo_coder");
        assertThat(command.displayName()).isEqualTo("octo_coder");
    }

    @Test
    void rejectsMissingSubjectOrUnsupportedProvider() {
        OAuth2User missingSub = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")), Map.of("name", "No Sub"), "name");
        OAuth2User blankGithubId = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")), Map.of("id", "   ", "login", "octo"), "login");

        assertThatThrownBy(() -> extractor.extract("google", missingSub)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> extractor.extract("github", missingSub)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> extractor.extract("github", blankGithubId))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> extractor.extract("gitlab", missingSub)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> extractor.extract("google", null)).isInstanceOf(IllegalArgumentException.class);
    }
}
