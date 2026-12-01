package com.glabbe2000.minioauth.authserver.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.Test;

class RsaKeyFactoryTest {

    private final RsaKeyFactory factory = new RsaKeyFactory();

    @Test
    void givenKeyFactory_whenGeneratingKey_thenRs256SigningKeyWithPrivatePartIsReturned() {
        RSAKey key = factory.generate();

        assertThat(key.size()).isEqualTo(RsaKeyFactory.KEY_SIZE);
        assertThat(key.isPrivate()).isTrue();
        assertThat(key.getKeyUse()).isEqualTo(KeyUse.SIGNATURE);
        assertThat(key.getAlgorithm()).isEqualTo(JWSAlgorithm.RS256);
    }

    @Test
    void givenKeyFactory_whenGeneratingTwoKeys_thenKeyIdsAreUnique() {
        assertThat(factory.generate().getKeyID()).isNotEqualTo(factory.generate().getKeyID());
    }
}
