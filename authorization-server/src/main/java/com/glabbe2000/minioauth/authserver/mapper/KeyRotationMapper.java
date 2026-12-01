package com.glabbe2000.minioauth.authserver.mapper;

import com.glabbe2000.minioauth.authserver.dto.KeyRotationResponseDTO;
import com.glabbe2000.minioauth.authserver.model.KeyRotationModel;
import org.mapstruct.Mapper;

@Mapper
public interface KeyRotationMapper {

    KeyRotationResponseDTO toDto(KeyRotationModel model);
}
