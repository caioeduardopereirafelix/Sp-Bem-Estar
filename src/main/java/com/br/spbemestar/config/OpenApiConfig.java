package com.br.spbemestar.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String REPORTER = "reporter";

    static {
        SpringDocUtils.getConfig().addAnnotationsToIgnore(ReporterId.class);
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().components(new Components()
                .addSecuritySchemes(REPORTER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Token do cidadão (POST /api/v1/auth/verify)")));
    }
}
