package com.glabbe2000.minioauth.resourceserver.controller;

import com.glabbe2000.minioauth.resourceserver.dto.HelloResponseDTO;
import com.glabbe2000.minioauth.resourceserver.facade.HelloFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HelloController {

    private final HelloFacade helloFacade;

    @GetMapping("/hello")
    public HelloResponseDTO hello(@AuthenticationPrincipal Jwt jwt) {
        return helloFacade.greet(jwt.getSubject());
    }
}
