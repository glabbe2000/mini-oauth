package com.glabbe2000.minioauth.resourceserver;

import static com.glabbe2000.minioauth.resourceserver.TestTokens.SUBJECT;
import static com.glabbe2000.minioauth.resourceserver.TestTokens.newKey;
import static com.glabbe2000.minioauth.resourceserver.TestTokens.sign;
import static com.glabbe2000.minioauth.resourceserver.TestTokens.validClaims;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ResourceServerIT {

    private static final JwksServer JWKS_SERVER = new JwksServer();

    private final RSAKey publishedKey = newKey();

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", JWKS_SERVER::jwksUri);
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> TestTokens.ISSUER);
    }

    @AfterAll
    static void stopJwksServer() {
        JWKS_SERVER.close();
    }

    @BeforeEach
    void publishKey() {
        JWKS_SERVER.publish(publishedKey);
    }

    @Test
    void givenValidTokenWithScope_whenCallingHello_thenSubjectIsGreeted() throws Exception {
        callHello(sign(publishedKey, validClaims().build()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Hello, " + SUBJECT + "!"));
    }

    @Test
    void givenNoToken_whenCallingHello_thenUnauthorizedIsReturned() throws Exception {
        mockMvc.perform(get("/api/hello"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")));
    }

    @Test
    void givenMalformedToken_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        assertInvalidToken(callHello("not-a-jwt"));
    }

    @Test
    void givenExpiredToken_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        Instant past = Instant.now().minusSeconds(600);
        JWTClaimsSet claims = validClaims()
                .issueTime(Date.from(past)).notBeforeTime(Date.from(past)).expirationTime(Date.from(past.plusSeconds(60)))
                .build();

        assertInvalidToken(callHello(sign(publishedKey, claims)));
    }

    @Test
    void givenTokenFromAnotherIssuer_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        assertInvalidToken(callHello(sign(publishedKey, validClaims().issuer("https://evil.test").build())));
    }

    @Test
    void givenTokenForAnotherAudience_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        assertInvalidToken(callHello(sign(publishedKey, validClaims().audience("another-api").build())));
    }

    @Test
    void givenTokenSignedWithUnpublishedKey_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        assertInvalidToken(callHello(sign(newKey(), validClaims().build())));
    }

    @Test
    void givenTokenSignedWithForgedKeyReusingPublishedKid_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        RSAKey forgedKey = new RSAKey.Builder(newKey()).keyID(publishedKey.getKeyID()).build();

        assertInvalidToken(callHello(sign(forgedKey, validClaims().build())));
    }

    @Test
    void givenUnsignedToken_whenCallingHello_thenInvalidTokenIsReturned() throws Exception {
        assertInvalidToken(callHello(new PlainJWT(validClaims().build()).serialize()));
    }

    @Test
    void givenValidTokenWithoutScope_whenCallingHello_thenInsufficientScopeIsReturned() throws Exception {
        callHello(sign(publishedKey, validClaims().claim("scope", null).build()))
                .andExpect(status().isForbidden())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("insufficient_scope")));
    }

    @Test
    void givenKeyPublishedAfterFirstJwksFetch_whenCallingHelloWithTokenSignedByIt_thenJwksIsFetchedOnceMoreAndTokenIsAccepted() throws Exception {
        callHello(sign(publishedKey, validClaims().build())).andExpect(status().isOk());
        int fetchesBeforeRotation = JWKS_SERVER.requestCount();

        RSAKey rotatedKey = newKey();
        JWKS_SERVER.publish(rotatedKey, publishedKey);

        callHello(sign(rotatedKey, validClaims().build())).andExpect(status().isOk());
        callHello(sign(publishedKey, validClaims().build())).andExpect(status().isOk());
        assertThat(JWKS_SERVER.requestCount()).isEqualTo(fetchesBeforeRotation + 1);
    }

    private ResultActions callHello(String token) throws Exception {
        return mockMvc.perform(get("/api/hello").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private static void assertInvalidToken(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")));
    }
}
