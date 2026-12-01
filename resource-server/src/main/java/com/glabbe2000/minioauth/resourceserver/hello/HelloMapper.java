package com.glabbe2000.minioauth.resourceserver.hello;

import org.mapstruct.Mapper;

@Mapper
public interface HelloMapper {

    HelloResponseDTO toDto(HelloModel model);
}
