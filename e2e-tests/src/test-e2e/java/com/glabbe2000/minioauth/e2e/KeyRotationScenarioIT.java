package com.glabbe2000.minioauth.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.TestSocketUtils;

/**
 * Runs the key-rotation demo against the two real, packaged servers (SPEC §6.2).
 */
class KeyRotationScenarioIT {

    private static final String SUBJECT = "3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b";

    private static ServerProcess authServer;
    private static ServerProcess resourceServer;
    private static DemoClient client;

    @BeforeAll
    static void startServers() {
        String authUrl = "http://localhost:" + TestSocketUtils.findAvailableTcpPort();
        String resourceUrl = "http://localhost:" + TestSocketUtils.findAvailableTcpPort();

        authServer = ServerProcess.start("authorization-server", jar("e2e.authServerJar"), List.of(
                "--server.port=" + port(authUrl),
                "--spring.security.oauth2.authorizationserver.issuer=" + authUrl));
        resourceServer = ServerProcess.start("resource-server", jar("e2e.resourceServerJar"), List.of(
                "--server.port=" + port(resourceUrl),
                "--spring.security.oauth2.resourceserver.jwt.jwk-set-uri=" + authUrl + "/oauth2/jwks",
                "--spring.security.oauth2.resourceserver.jwt.issuer-uri=" + authUrl));

        authServer.awaitReady(authUrl + "/oauth2/jwks");
        resourceServer.awaitReady(resourceUrl + "/api/hello");
        client = new DemoClient(authUrl, resourceUrl);
    }

    @AfterAll
    static void stopServers() throws InterruptedException {
        if (resourceServer != null) {
            resourceServer.close();
        }
        if (authServer != null) {
            authServer.close();
        }
    }

    @Test
    void givenTokenIssuedBeforeKeyRotation_whenCallingHelloAfterRotation_thenOldAndNewTokensAreBothAccepted() {
        String tokenA = client.requestToken(SUBJECT, "hello.read");
        assertGreeted(client.callHello(tokenA));

        String newKeyId = client.rotateKeys();
        String tokenB = client.requestToken(SUBJECT, "hello.read");

        assertThat(keyId(tokenB)).isEqualTo(newKeyId).isNotEqualTo(keyId(tokenA));
        assertGreeted(client.callHello(tokenB));
        assertGreeted(client.callHello(tokenA));
    }

    @Test
    void givenTokenWithoutScope_whenCallingHello_thenForbiddenIsReturned() {
        String token = client.requestToken(SUBJECT, null);

        assertThat(client.callHello(token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void givenTamperedToken_whenCallingHello_thenUnauthorizedIsReturned() {
        String token = client.requestToken(SUBJECT, "hello.read");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThat(client.callHello(tampered).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private static void assertGreeted(ResponseEntity<String> response) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Hello, " + SUBJECT + "!");
    }

    private static String keyId(String token) {
        String header = new String(Base64.getUrlDecoder().decode(token.substring(0, token.indexOf('.'))), StandardCharsets.UTF_8);
        return JsonPath.read(header, "$.kid");
    }

    private static Path jar(String systemProperty) {
        return Path.of(System.getProperty(systemProperty));
    }

    private static int port(String url) {
        return Integer.parseInt(url.substring(url.lastIndexOf(':') + 1));
    }
}
