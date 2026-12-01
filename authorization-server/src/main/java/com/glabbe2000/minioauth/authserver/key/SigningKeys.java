package com.glabbe2000.minioauth.authserver.key;

import com.glabbe2000.minioauth.authserver.token.SubjectParameterResolver;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.util.List;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * Immutable snapshot of the key material: the active key (with its private part, used for signing) and the public
 * parts of the previous keys, kept only so that already-issued tokens can still be verified.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SigningKeys {

    RSAKey activeKey;
    List<RSAKey> retiredPublicKeys;

    static SigningKeys initial(RSAKey activeKey) {
        return new SigningKeys(activeKey, List.of());
    }

    SigningKeys rotateTo(RSAKey newActiveKey) {
        List<RSAKey> retired = Stream.concat(Stream.of(activeKey.toPublicJWK()), retiredPublicKeys.stream()).toList();
        return new SigningKeys(newActiveKey, retired);
    }

    public JWKSet publishedKeySet() {
        return new JWKSet(publishedKeys().toList());
    }

    public List<String> publishedKeyIds() {
        return publishedKeys().map(JWK::getKeyID).toList();
    }

    private Stream<JWK> publishedKeys() {
        return Stream.concat(Stream.of(activeKey.toPublicJWK()), retiredPublicKeys.stream());
    }
}