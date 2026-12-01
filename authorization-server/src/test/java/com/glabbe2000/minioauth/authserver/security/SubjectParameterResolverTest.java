package com.glabbe2000.minioauth.authserver.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;

class SubjectParameterResolverTest {

    private static final String UUID_LOWERCASE = "3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b";

    private final SubjectParameterResolver resolver = new SubjectParameterResolver();

    @Test
    void returnsCanonicalUuid() {
        assertThat(resolver.resolve(Map.of("subject", UUID_LOWERCASE))).isEqualTo(UUID_LOWERCASE);
    }

    @Test
    void normalizesUppercaseUuidToLowercase() {
        assertThat(resolver.resolve(Map.of("subject", UUID_LOWERCASE.toUpperCase()))).isEqualTo(UUID_LOWERCASE);
    }

    @Test
    void rejectsMissingSubject() {
        assertInvalidRequest(Map.of());
    }

    @Test
    void rejectsRepeatedSubject() {
        assertInvalidRequest(Map.of("subject", new String[] {UUID_LOWERCASE, UUID_LOWERCASE}));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "alice",
            "1-1-1-1-1",
            "3f2b8c1e9d4a4e7ba6c51b2d3e4f5a6b",
            "{3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b}",
            " 3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b",
            "3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6g"
    })
    void rejectsNonCanonicalUuid(String subject) {
        assertInvalidRequest(Map.of("subject", subject));
    }

    private void assertInvalidRequest(Map<String, Object> parameters) {
        assertThatThrownBy(() -> resolver.resolve(parameters))
                .isInstanceOfSatisfying(OAuth2AuthenticationException.class,
                        e -> assertThat(e.getError().getErrorCode()).isEqualTo(OAuth2ErrorCodes.INVALID_REQUEST));
    }
}
