package com.glabbe2000.minioauth.authserver.service;

import com.glabbe2000.minioauth.authserver.model.KeyRotationModel;
import com.glabbe2000.minioauth.authserver.model.SigningKeys;
import com.glabbe2000.minioauth.authserver.repository.SigningKeyStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeyRotationService {

    private final SigningKeyStore keyStore;

    public KeyRotationModel rotate() {
        SigningKeys keys = keyStore.rotate();
        String activeKeyId = keys.getActiveKey().getKeyID();
        //log.info("Signing key rotated, active kid={}, published kids={}", activeKeyId, keys.publishedKeyIds());
        return new KeyRotationModel(activeKeyId, keys.publishedKeyIds());
    }
}
