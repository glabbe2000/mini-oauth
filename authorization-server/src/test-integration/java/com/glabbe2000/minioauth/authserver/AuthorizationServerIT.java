package com.glabbe2000.minioauth.authserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationServerIT {

    private static final String CLIENT_ID = "demo-client";
    private static final String CLIENT_SECRET = "changemeplease";
    private static final String SUBJECT = "3F2B8C1E-9D4A-4E7B-A6C5-1B2D3E4F5A6B";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void givenValidClientAndSubject_whenRequestingToken_thenSignedTokenWithExpectedClaimsIsIssued() throws Exception {
        String token = requestToken(SUBJECT, "hello.read");

        Jwt jwt = decodeWithPublishedKeys(token);

        assertThat(jwt.getSubject()).isEqualTo(SUBJECT.toLowerCase());
        assertThat(jwt.getAudience()).containsExactly("hello-api");
        assertThat(jwt.getIssuer()).hasToString("http://localhost:9000");
        assertThat(jwt.getClaimAsString("client_id")).isEqualTo(CLIENT_ID);
        assertThat(jwt.getClaimAsStringList("scope")).containsExactly("hello.read");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());
    }

    @Test
    void givenNoRequestedScope_whenRequestingToken_thenTokenHasNoScope() throws Exception {
        Jwt jwt = decodeWithPublishedKeys(requestToken(SUBJECT, null));

        assertThat(jwt.hasClaim("scope")).isFalse();
    }

    @Test
    void givenWrongClientSecret_whenRequestingToken_thenInvalidClientIsReturned() throws Exception {
        mockMvc.perform(tokenRequest("subject=" + SUBJECT).with(httpBasic(CLIENT_ID, "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_client"));
    }

    @Test
    void givenMissingSubject_whenRequestingToken_thenInvalidRequestIsReturned() throws Exception {
        mockMvc.perform(tokenRequest("").with(httpBasic(CLIENT_ID, CLIENT_SECRET)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
    }

    @Test
    void givenNonUuidSubject_whenRequestingToken_thenInvalidRequestIsReturned() throws Exception {
        mockMvc.perform(tokenRequest("subject=1-1-1-1-1").with(httpBasic(CLIENT_ID, CLIENT_SECRET)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
    }

    @Test
    void givenFreshServer_whenFetchingJwks_thenOnlyOnePublicKeyIsPublished() throws Exception {
        JWKSet jwks = publishedKeys();

        assertThat(jwks.getKeys()).hasSize(1).noneMatch(JWK::isPrivate);
    }

    @Test
    @DirtiesContext
    void givenTokenSignedWithOldKey_whenRotatingKeys_thenNewTokensUseNewKeyAndBothTokensStayVerifiable() throws Exception {
        String oldToken = requestToken(SUBJECT, "hello.read");
        String oldKid = SignedJWT.parse(oldToken).getHeader().getKeyID();

        String rotation = mockMvc.perform(post("/admin/keys/rotate").with(httpBasic("admin", "changemeplease-admin")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newKid = JsonPath.read(rotation, "$.activeKeyId");

        String newToken = requestToken(SUBJECT, "hello.read");
        assertThat(SignedJWT.parse(newToken).getHeader().getKeyID()).isEqualTo(newKid).isNotEqualTo(oldKid);
        assertThat(publishedKeys().getKeys()).extracting(JWK::getKeyID).containsExactly(newKid, oldKid);
        assertThat(decodeWithPublishedKeys(oldToken).getSubject()).isEqualTo(SUBJECT.toLowerCase());
        assertThat(decodeWithPublishedKeys(newToken).getSubject()).isEqualTo(SUBJECT.toLowerCase());
    }

    @Test
    void givenNoOrNonAdminCredentials_whenRotatingKeys_thenUnauthorizedIsReturned() throws Exception {
        mockMvc.perform(post("/admin/keys/rotate")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/keys/rotate").with(httpBasic(CLIENT_ID, CLIENT_SECRET)))
                .andExpect(status().isUnauthorized());
    }

    private String requestToken(String subject, String scope) throws Exception {
        String body = "subject=" + subject + (scope == null ? "" : "&scope=" + scope);
        String response = mockMvc.perform(tokenRequest(body).with(httpBasic(CLIENT_ID, CLIENT_SECRET)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.access_token");
    }

    private static MockHttpServletRequestBuilder tokenRequest(String extraParameters) {
        String body = "grant_type=client_credentials" + (extraParameters.isEmpty() ? "" : "&" + extraParameters);
        return post("/oauth2/token").contentType(MediaType.APPLICATION_FORM_URLENCODED).content(body);
    }

    private JWKSet publishedKeys() throws Exception {
        String json = mockMvc.perform(get("/oauth2/jwks"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JWKSet.parse(json);
    }

    private Jwt decodeWithPublishedKeys(String token) throws Exception {
        String kid = SignedJWT.parse(token).getHeader().getKeyID();
        JWK key = publishedKeys().getKeyByKeyId(kid);
        assertThat(key).as("published key for kid %s", kid).isNotNull();
        return NimbusJwtDecoder.withPublicKey(key.toRSAKey().toRSAPublicKey()).build().decode(token);
    }
}
