package com.roomly.housekeeping.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import java.util.List;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_JWT = "bearer-jwt";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Roomly Housekeeping Service")
                        .description("Housekeeping tasks and room-ready workflow APIs")
                        .version("v1"))
                .servers(List.of(
                        new Server().url("/").description("Direct service port"),
                        new Server().url("/housekeeping-service").description("Via API Gateway (port 8080)")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_JWT))
                .components(new Components().addSecuritySchemes(BEARER_JWT, bearerJwt()));
    }

    private SecurityScheme bearerJwt() {
        return new SecurityScheme()
                .name(BEARER_JWT)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");
    }
}
