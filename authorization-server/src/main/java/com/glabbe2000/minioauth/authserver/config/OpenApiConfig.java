package com.glabbe2000.minioauth.authserver.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info = @Info(
                title = "Mini OAuth - Authorization Server",
                version = "v1",
                description = "Admin API only. The OAuth endpoints (/oauth2/token, /oauth2/jwks, "
                        + "/.well-known/oauth-authorization-server) are servlet filters provided by Spring Authorization "
                        + "Server, so they are not listed here: see README and httpRequest/."),
        security = @SecurityRequirement(name = OpenApiConfig.ADMIN_SCHEME))
@SecurityScheme(name = OpenApiConfig.ADMIN_SCHEME, type = SecuritySchemeType.HTTP, scheme = "basic")
class OpenApiConfig {

    static final String ADMIN_SCHEME = "admin";
}
