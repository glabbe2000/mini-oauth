package com.glabbe2000.minioauth.authserver.admin;

import org.mapstruct.Mapper;

@Mapper
public interface KeyRotationMapper {

    KeyRotationResponseDTO toDto(KeyRotationModel model);
}
