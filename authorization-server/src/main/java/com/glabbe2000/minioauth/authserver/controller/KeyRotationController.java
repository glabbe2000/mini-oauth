package com.glabbe2000.minioauth.authserver.controller;

import com.glabbe2000.minioauth.authserver.dto.KeyRotationResponseDTO;
import com.glabbe2000.minioauth.authserver.facade.KeyRotationFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/keys")
@RequiredArgsConstructor
public class KeyRotationController {

    private final KeyRotationFacade keyRotationFacade;

    @PostMapping("/rotate")
    public KeyRotationResponseDTO rotate() {
        return keyRotationFacade.rotate();
    }
}
