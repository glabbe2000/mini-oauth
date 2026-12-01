package com.glabbe2000.minioauth.e2e;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Plays the roles of the OAuth client (token requests), the API caller (HelloWorld) and the operator (key rotation).
 */
final class DemoClient {

    static final String CLIENT_ID = "demo-client";
    static final String CLIENT_SECRET = "changemeplease";
    static final String ADMIN_USER = "admin";
    static final String ADMIN_PASSWORD = "changemeplease-admin";

    private final RestClient authServer;
    private final RestClient resourceServer;

    DemoClient(String authServerUrl, String resourceServerUrl) {
        this.authServer = RestClient.create(authServerUrl);
        this.resourceServer = RestClient.create(resourceServerUrl);
    }

    String requestToken(String subject, String scope) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("subject", subject);
        if (scope != null) {
            form.add("scope", scope);
        }
        String response = authServer.post().uri("/oauth2/token")
                .headers(headers -> headers.setBasicAuth(CLIENT_ID, CLIENT_SECRET))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class);
        return JsonPath.read(response, "$.access_token");
    }

    String rotateKeys() {
        String response = authServer.post().uri("/admin/keys/rotate")
                .headers(headers -> headers.setBasicAuth(ADMIN_USER, ADMIN_PASSWORD))
                .retrieve()
                .body(String.class);
        return JsonPath.read(response, "$.activeKeyId");
    }

    /** Calls HelloWorld without throwing on 4xx, so tests can assert on rejected calls too. */
    ResponseEntity<String> callHello(String accessToken) {
        return resourceServer.get().uri("/api/hello")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (_, _) -> { })
                .toEntity(String.class);
    }
}
