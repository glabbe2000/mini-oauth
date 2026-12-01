package com.glabbe2000.minioauth.authserver.security;

import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationContext;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Rejects a {@code client_credentials} token request with an invalid {@code subject} before any token is generated.
 */
@Component
@RequiredArgsConstructor
public class SubjectAuthenticationValidator implements Consumer<OAuth2ClientCredentialsAuthenticationContext> {

    private final SubjectParameterResolver subjectResolver;

    @Override
    public void accept(OAuth2ClientCredentialsAuthenticationContext context) {
        OAuth2ClientCredentialsAuthenticationToken authentication = context.getAuthentication();
        subjectResolver.resolve(authentication.getAdditionalParameters());
    }
}
