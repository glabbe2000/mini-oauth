package com.glabbe2000.minioauth.authserver.config;

import com.glabbe2000.minioauth.authserver.repository.SigningKeyStore;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Two deliberately separate key sources:
 * <ul>
 *   <li>{@link JWKSource}: what Spring Authorization Server publishes at {@code /oauth2/jwks}, public keys only
 *       (active + retired).</li>
 *   <li>{@link JwtEncoder}: what tokens are signed with, the active private key only, so the encoder never has to
 *       choose between several keys.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
class JwkConfig {

    @Bean
    JWKSource<SecurityContext> jwkSource(SigningKeyStore keyStore) {
        return (selector, _) -> selector.select(keyStore.current().publishedKeySet());
    }

    @Bean
    JwtEncoder jwtEncoder(SigningKeyStore keyStore) {
        return new NimbusJwtEncoder((selector, _) -> selector.select(new JWKSet(keyStore.current().getActiveKey())));
    }
}
