package com.sudokode.user.adapter.in.web;

import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.domain.OAuthProvider;
import java.util.Map;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

@Component
public class OAuth2UserProfileExtractor {

    public ProvisionOAuthUserCommand extract(String registrationId, OAuth2User principal) {
        if (principal == null) {
            throw new IllegalArgumentException("OAuth2 principal must not be null");
        }
        OAuthProvider provider = OAuthProvider.fromRegistrationId(registrationId);
        Map<String, Object> attributes = principal.getAttributes();

        return switch (provider) {
            case GOOGLE -> extractGoogle(attributes);
            case GITHUB -> extractGithub(attributes);
        };
    }

    private ProvisionOAuthUserCommand extractGoogle(Map<String, Object> attributes) {
        String sub = requireNonBlank(stringAttribute(attributes, "sub"), "Google sub attribute is missing");
        String name = stringAttribute(attributes, "name");
        return new ProvisionOAuthUserCommand(OAuthProvider.GOOGLE, sub, name, name);
    }

    private ProvisionOAuthUserCommand extractGithub(Map<String, Object> attributes) {
        String id = requireNonBlank(idAttribute(attributes, "id"), "GitHub id attribute is missing");
        String login = stringAttribute(attributes, "login");
        String name = stringAttribute(attributes, "name");
        String displayName = name != null && !name.isBlank() ? name : login;
        return new ProvisionOAuthUserCommand(OAuthProvider.GITHUB, id, login, displayName);
    }

    private String stringAttribute(Map<String, Object> attributes, String key) {
        Object value = attributes.get(key);
        return value instanceof String str ? str : null;
    }

    private String idAttribute(Map<String, Object> attributes, String key) {
        Object value = attributes.get(key);
        if (value == null) {
            return null;
        }
        return String.valueOf(value);
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
