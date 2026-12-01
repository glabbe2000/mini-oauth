package com.glabbe2000.minioauth.authserver.repository;

import com.glabbe2000.minioauth.authserver.model.SigningKeys;
import com.glabbe2000.minioauth.authserver.service.RsaKeyFactory;
import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;

class SigningKeyStoreTest {

    private final SigningKeyStore keyStore = new SigningKeyStore(new RsaKeyFactory());

    @Test
    void givenNewKeyStore_whenReadingCurrentKeys_thenOneActivePrivateKeyIsPublishedAsPublicKeyOnly() {
        SigningKeys keys = keyStore.current();

        assertThat(keys.getActiveKey().isPrivate()).isTrue();
        assertThat(keys.publishedKeyIds()).containsExactly(keys.getActiveKey().getKeyID());
        assertThat(keys.publishedKeySet().getKeys()).noneMatch(JWK::isPrivate);
    }

    @Test
    void givenActiveKey_whenRotating_thenNewKeyIsActiveAndOnlyPublicPartOfOldKeyIsKept() {
        RSAKey oldKey = keyStore.current().getActiveKey();

        SigningKeys rotated = keyStore.rotate();

        assertThat(rotated.getActiveKey().getKeyID()).isNotEqualTo(oldKey.getKeyID());
        assertThat(rotated.getActiveKey().isPrivate()).isTrue();
        assertThat(rotated.getRetiredPublicKeys()).extracting(JWK::getKeyID).containsExactly(oldKey.getKeyID());
        assertThat(rotated.getRetiredPublicKeys()).noneMatch(JWK::isPrivate);
        assertThat(keyStore.current()).isSameAs(rotated);
    }

    @Test
    void givenSeveralRotations_whenReadingPublishedKeys_thenNewestKeyComesFirstAndAllArePublic() {
        String first = keyStore.current().getActiveKey().getKeyID();
        String second = keyStore.rotate().getActiveKey().getKeyID();
        String third = keyStore.rotate().getActiveKey().getKeyID();

        assertThat(keyStore.current().publishedKeyIds()).containsExactly(third, second, first);
        assertThat(keyStore.current().publishedKeySet().getKeys()).noneMatch(JWK::isPrivate);
    }
}
