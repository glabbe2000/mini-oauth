package com.glabbe2000.minioauth.authserver.config;

import java.util.List;
import java.util.function.Consumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationContext;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientCredentialsAuthenticationValidator;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security filter chain of the Spring Authorization Server endpoints ({@code /oauth2/token}, {@code /oauth2/jwks},
 * metadata). The registered client itself comes from {@code spring.security.oauth2.authorizationserver.client.*}.
 */
@Configuration(proxyBeanMethods = false)
public class AuthorizationServerSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain authorizationServerSecurityFilterChain(
            HttpSecurity http, Consumer<OAuth2ClientCredentialsAuthenticationContext> subjectValidator) {
        http.oauth2AuthorizationServer(authorizationServer -> {
            http.securityMatcher(authorizationServer.getEndpointsMatcher());
            authorizationServer.tokenEndpoint(tokenEndpoint -> tokenEndpoint.authenticationProviders(
                    providers -> addSubjectValidation(providers, subjectValidator)));
        });
        http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated());
        return http.build();
    }

    private static void addSubjectValidation(List<AuthenticationProvider> providers,
            Consumer<OAuth2ClientCredentialsAuthenticationContext> subjectValidator) {
        providers.stream()
                .filter(OAuth2ClientCredentialsAuthenticationProvider.class::isInstance)
                .map(OAuth2ClientCredentialsAuthenticationProvider.class::cast)
                .forEach(provider -> provider.setAuthenticationValidator(
                        OAuth2ClientCredentialsAuthenticationValidator.DEFAULT_SCOPE_VALIDATOR.andThen(subjectValidator)));
    }
}
