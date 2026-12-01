package com.glabbe2000.minioauth.authserver.dto;

import java.util.List;
import lombok.Value;

@Value
public class KeyRotationResponseDTO {

    String activeKeyId;
    List<String> publishedKeyIds;
}
