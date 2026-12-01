package com.glabbe2000.minioauth.authserver.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Value
@Validated
@ConfigurationProperties("minioauth.token")
public class TokenProperties {

    /** Identifier of the resource server the tokens are meant for ({@code aud} claim). */
    @NotBlank
    String audience;
}
