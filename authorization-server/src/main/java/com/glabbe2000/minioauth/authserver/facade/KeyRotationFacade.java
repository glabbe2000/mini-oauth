package com.glabbe2000.minioauth.authserver.facade;

import com.glabbe2000.minioauth.authserver.dto.KeyRotationResponseDTO;
import com.glabbe2000.minioauth.authserver.mapper.KeyRotationMapper;
import com.glabbe2000.minioauth.authserver.service.KeyRotationService;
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
