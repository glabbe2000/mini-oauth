package com.glabbe2000.minioauth.authserver.security;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.stereotype.Component;

/**
 * Reads the non-standard {@code subject} token-request parameter and returns it as a lowercase canonical UUID.
 * Throws {@link OAuth2AuthenticationException} ({@code invalid_request}) if it is missing, repeated or not a UUID.
 */
@Component
public class SubjectParameterResolver {

    public static final String PARAMETER_NAME = "subject";

    private static final String ERROR_URI = "https://datatracker.ietf.org/doc/html/rfc6749#section-5.2";

    public String resolve(Map<String, Object> requestParameters) {
        // A repeated parameter arrives as String[], so this check also rejects it.
        if (!(requestParameters.get(PARAMETER_NAME) instanceof String subject)) {
            throw invalidSubject();
        }
        return toCanonicalUuid(subject).orElseThrow(SubjectParameterResolver::invalidSubject);
    }

    private static Optional<String> toCanonicalUuid(String value) {
        try {
            // UUID.fromString is lenient (e.g. "1-1-1-1-1" parses), so the round trip enforces the 8-4-4-4-12 form.
            String canonical = UUID.fromString(value).toString();
            return canonical.equalsIgnoreCase(value) ? Optional.of(canonical) : Optional.empty();
        } catch (IllegalArgumentException _) {
            return Optional.empty();
        }
    }

    private static OAuth2AuthenticationException invalidSubject() {
        return new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.INVALID_REQUEST,
                "The 'subject' parameter is required, must be sent once and must be a UUID", ERROR_URI));
    }
}
