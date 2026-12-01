package com.glabbe2000.minioauth.authserver.admin;

import static org.assertj.core.api.Assertions.assertThat;

import com.glabbe2000.minioauth.authserver.key.RsaKeyFactory;
import com.glabbe2000.minioauth.authserver.key.SigningKeyStore;
import org.junit.jupiter.api.Test;

class KeyRotationServiceTest {

    private final SigningKeyStore keyStore = new SigningKeyStore(new RsaKeyFactory());
    private final KeyRotationService service = new KeyRotationService(keyStore);

    @Test
    void returnsNewActiveKeyAndAllPublishedKeys() {
        String previousKeyId = keyStore.current().getActiveKey().getKeyID();

        KeyRotationModel result = service.rotate();

        assertThat(result.getActiveKeyId())
                .isNotEqualTo(previousKeyId)
                .isEqualTo(keyStore.current().getActiveKey().getKeyID());
        assertThat(result.getPublishedKeyIds()).containsExactly(result.getActiveKeyId(), previousKeyId);
    }
}
