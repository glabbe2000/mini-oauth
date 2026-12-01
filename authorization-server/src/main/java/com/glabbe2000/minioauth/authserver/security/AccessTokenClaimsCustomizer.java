package com.glabbe2000.minioauth.authserver.security;

import com.glabbe2000.minioauth.authserver.config.TokenProperties;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.stereotype.Component;

/**
 * Turns the default {@code client_credentials} token (a token "about the client itself") into a token about the
 * requested subject, issued for the resource server's audience. The calling client stays visible in {@code client_id}.
 */
@Component
@RequiredArgsConstructor
public class AccessTokenClaimsCustomizer implements OAuth2TokenCustomizer<JwtEncodingContext> {

    private final SubjectParameterResolver subjectResolver;
    private final TokenProperties tokenProperties;

    @Override
    public void customize(JwtEncodingContext context) {
        if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())
                && context.getAuthorizationGrant() instanceof OAuth2ClientCredentialsAuthenticationToken grant) {
            context.getClaims()
                    .subject(subjectResolver.resolve(grant.getAdditionalParameters()))
                    .audience(List.of(tokenProperties.getAudience()))
                    .claim(OAuth2ParameterNames.CLIENT_ID, context.getRegisteredClient().getClientId());
        }
    }
}
