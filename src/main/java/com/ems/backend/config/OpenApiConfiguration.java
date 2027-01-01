package com.ems.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "EMS Backend API",
        version = "v1",
        description = "Use Bearer JWT for /api/v1 or a session cookie and CSRF for existing clients. JSON errors include success, message, data, timestamp and path. "
                + "Field validation failures return HTTP 400 with matching field messages in data and errors."))
@SecurityScheme(
        name = "csrfToken",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = "X-CSRF-TOKEN",
        description = "Fetch from GET /api/auth/csrf. Fetch a fresh token after login.")
public class OpenApiConfiguration {
    @org.springframework.context.annotation.Bean
    org.springdoc.core.customizers.OpenApiCustomizer versionedSecurity() {
        return api -> api.getPaths().forEach((path, item) -> {
            if (!path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/")) return;
            item.readOperations().forEach(operation -> {
                operation.addSecurityItem(new io.swagger.v3.oas.models.security.SecurityRequirement().addList("bearer"));
                var responses = operation.getResponses();
                responses.putIfAbsent("401", new io.swagger.v3.oas.models.responses.ApiResponse()
                        .description("Authentication required."));
                responses.putIfAbsent("403", new io.swagger.v3.oas.models.responses.ApiResponse()
                        .description("This role or account does not have access."));
            });
        });
    }
}
