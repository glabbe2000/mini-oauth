package com.glabbe2000.minioauth.resourceserver.mapper;

import com.glabbe2000.minioauth.resourceserver.dto.HelloResponseDTO;
import com.glabbe2000.minioauth.resourceserver.model.HelloModel;
import org.mapstruct.Mapper;

@Mapper
public interface HelloMapper {

    HelloResponseDTO toDto(HelloModel model);
}
