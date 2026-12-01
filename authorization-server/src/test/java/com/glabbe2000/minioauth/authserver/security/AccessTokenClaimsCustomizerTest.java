package com.glabbe2000.minioauth.authserver.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.glabbe2000.minioauth.authserver.config.TokenProperties;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;

class AccessTokenClaimsCustomizerTest {

    private static final String SUBJECT = "3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b";

    private final RegisteredClient client = RegisteredClient.withId("id")
            .clientId("demo-client")
            .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .build();

    private final AccessTokenClaimsCustomizer customizer =
            new AccessTokenClaimsCustomizer(new SubjectParameterResolver(), new TokenProperties("hello-api"));

    @Test
    void givenClientCredentialsGrantWithValidSubject_whenCustomizing_thenSubjectAudienceAndClientIdAreSet() {
        JwtEncodingContext context = accessTokenContext(Map.of("subject", SUBJECT));

        customizer.customize(context);

        JwtClaimsSet claims = context.getClaims().build();
        assertThat(claims.getSubject()).isEqualTo(SUBJECT);
        assertThat(claims.getAudience()).containsExactly("hello-api");
        assertThat(claims.<String>getClaim("client_id")).isEqualTo("demo-client");
    }

    @Test
    void givenClientCredentialsGrantWithInvalidSubject_whenCustomizing_thenOAuth2AuthenticationExceptionIsThrown() {
        JwtEncodingContext context = accessTokenContext(Map.of("subject", "alice"));

        assertThatThrownBy(() -> customizer.customize(context)).isInstanceOf(OAuth2AuthenticationException.class);
    }

    private JwtEncodingContext accessTokenContext(Map<String, Object> requestParameters) {
        var clientPrincipal = new OAuth2ClientAuthenticationToken(client, ClientAuthenticationMethod.CLIENT_SECRET_BASIC, null);
        var grant = new OAuth2ClientCredentialsAuthenticationToken(clientPrincipal, Set.of(), requestParameters);
        return JwtEncodingContext.with(JwsHeader.with(SignatureAlgorithm.RS256), JwtClaimsSet.builder().subject("demo-client"))
                .registeredClient(client)
                .principal(clientPrincipal)
                .tokenType(OAuth2TokenType.ACCESS_TOKEN)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .authorizationGrant(grant)
                .build();
    }
}
