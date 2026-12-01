package com.glabbe2000.minioauth.authserver.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KeyRotationFacade {

    private final KeyRotationService keyRotationService;
    private final KeyRotationMapper keyRotationMapper;

    public KeyRotationResponseDTO rotate() {
        return keyRotationMapper.toDto(keyRotationService.rotate());
    }
}
