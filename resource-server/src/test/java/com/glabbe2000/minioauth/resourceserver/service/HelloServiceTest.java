package com.glabbe2000.minioauth.resourceserver.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HelloServiceTest {

    private final HelloService service = new HelloService();

    @Test
    void givenSubject_whenGreeting_thenMessageGreetsSubject() {
        assertThat(service.greet("3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b").getMessage())
                .isEqualTo("Hello, 3f2b8c1e-9d4a-4e7b-a6c5-1b2d3e4f5a6b!");
    }
}
