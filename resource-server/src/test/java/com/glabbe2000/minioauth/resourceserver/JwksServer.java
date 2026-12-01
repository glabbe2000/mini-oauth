package com.glabbe2000.minioauth.resourceserver;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;

/**
 * Stand-in for the Authorization Server's {@code /oauth2/jwks} endpoint, serving whatever keys the test publishes.
 */
public final class JwksServer implements AutoCloseable {

    private final MockWebServer server = new MockWebServer();
    private final AtomicReference<JWKSet> publishedKeys = new AtomicReference<>(new JWKSet());

    public JwksServer() {
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return new MockResponse.Builder()
                        .addHeader("Content-Type", "application/json")
                        .body(publishedKeys.get().toString())
                        .build();
            }
        });
        try {
            server.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Replaces the published key set; only the public parts of the keys are served. */
    public void publish(JWK... keys) {
        publishedKeys.set(new JWKSet(Arrays.asList(keys)).toPublicJWKSet());
    }

    public String jwksUri() {
        return server.url("/oauth2/jwks").toString();
    }

    public int requestCount() {
        return server.getRequestCount();
    }

    @Override
    public void close() {
        server.close();
    }
}
