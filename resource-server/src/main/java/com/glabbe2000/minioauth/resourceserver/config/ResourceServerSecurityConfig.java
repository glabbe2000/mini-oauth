package com.glabbe2000.minioauth.resourceserver.config;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * JWT validation itself (signature via JWKS, {@code iss}, {@code aud}, {@code exp}/{@code nbf}) is configured by Spring
 * Boot from {@code spring.security.oauth2.resourceserver.jwt.*}. This chain only adds the authorization rules.
 */
@Configuration(proxyBeanMethods = false)
public class ResourceServerSecurityConfig {

    public static final String HELLO_READ_AUTHORITY = "SCOPE_hello.read";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/hello").hasAuthority(HELLO_READ_AUTHORITY)
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(withDefaults()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Bearer tokens are sent explicitly by the client, never automatically by a browser: no CSRF risk.
                .csrf(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
