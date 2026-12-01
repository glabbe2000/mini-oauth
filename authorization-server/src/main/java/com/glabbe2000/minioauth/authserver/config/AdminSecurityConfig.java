package com.glabbe2000.minioauth.authserver.config;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security filter chain for everything that is not a Spring Authorization Server endpoint. The admin user comes from
 * {@code spring.security.user.*} and is distinct from the OAuth client.
 */
@Configuration(proxyBeanMethods = false)
public class AdminSecurityConfig {

    public static final String ADMIN_ROLE = "ADMIN";

    @Bean
    @Order(2)
    SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/admin/**").hasRole(ADMIN_ROLE)
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .anyRequest().denyAll())
                .httpBasic(withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Admin API for non-browser clients (HTTP client, curl) without session cookies: CSRF protection not needed.
                .csrf(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
