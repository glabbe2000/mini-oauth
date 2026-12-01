package com.glabbe2000.minioauth.resourceserver.facade;

import com.glabbe2000.minioauth.resourceserver.dto.HelloResponseDTO;
import com.glabbe2000.minioauth.resourceserver.mapper.HelloMapper;
import com.glabbe2000.minioauth.resourceserver.service.HelloService;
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
