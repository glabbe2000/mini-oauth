package com.glabbe2000.minioauth.authserver.repository;

import com.glabbe2000.minioauth.authserver.model.SigningKeys;
import com.glabbe2000.minioauth.authserver.service.RsaKeyFactory;
import com.nimbusds.jose.jwk.RSAKey;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

@Component
public class SigningKeyStore {

    private final RsaKeyFactory keyFactory;
    private final AtomicReference<SigningKeys> keys;

    public SigningKeyStore(RsaKeyFactory keyFactory) {
        this.keyFactory = keyFactory;
        this.keys = new AtomicReference<>(SigningKeys.initial(keyFactory.generate()));
    }

    public SigningKeys current() {
        return keys.get();
    }

    public SigningKeys rotate() {
        // Generated outside updateAndGet: the update function may be retried under contention, so it must stay cheap.
        RSAKey newKey = keyFactory.generate();
        return keys.updateAndGet(current -> current.rotateTo(newKey));
    }
}
