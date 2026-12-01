package com.glabbe2000.minioauth.authserver.model;

import java.util.List;
import lombok.Value;

@Value
public class KeyRotationModel {

    String activeKeyId;
    List<String> publishedKeyIds;
}
