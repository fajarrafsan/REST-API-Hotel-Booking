package com.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Roomly API Gateway")
                        .description("""
                                Unified Swagger entrypoint for all Roomly microservices.
                                Use the definition dropdown (top-right) to switch between services.
                                For protected APIs, click Authorize and paste a JWT from auth-service login.
                                """)
                        .version("v1"));
    }
}
