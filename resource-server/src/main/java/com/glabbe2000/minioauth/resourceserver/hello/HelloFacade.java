package com.glabbe2000.minioauth.resourceserver.hello;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HelloFacade {

    private final HelloService helloService;
    private final HelloMapper helloMapper;

    public HelloResponseDTO greet(String subject) {
        return helloMapper.toDto(helloService.greet(subject));
    }
}
