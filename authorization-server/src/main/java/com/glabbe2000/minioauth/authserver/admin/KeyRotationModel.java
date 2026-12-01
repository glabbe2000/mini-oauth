package com.glabbe2000.minioauth.authserver.admin;

import java.util.List;
import lombok.Value;

@Value
public class KeyRotationModel {

    String activeKeyId;
    List<String> publishedKeyIds;
}
