package com.glabbe2000.minioauth.resourceserver.service;

import com.glabbe2000.minioauth.resourceserver.model.HelloModel;
import org.springframework.stereotype.Service;

@Service
public class HelloService {

    public HelloModel greet(String subject) {
        return new HelloModel("Hello, " + subject + "!");
    }
}
