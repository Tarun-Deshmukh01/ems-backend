package com.ems.backend.config;

import com.ems.backend.auth.TokenService;
import com.ems.backend.common.response.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class BearerConfiguration {
    @Bean
    @Order(1)
    SecurityFilterChain bearerChain(HttpSecurity http, TokenService tokens, ObjectMapper mapper,
            CorsConfigurationSource corsConfigurationSource) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, error) -> {
            response.setStatus(401);
            response.setHeader("WWW-Authenticate", "Bearer");
            response.setContentType("application/json");
            mapper.writeValue(response.getOutputStream(),
                    ApiResponse.failure("Authentication required.", request.getRequestURI()));
        };
        return http.securityMatcher(request -> {
                    String path = request.getRequestURI().substring(request.getContextPath().length());
                    return path.startsWith("/api/v1/auth/")
                            || (path.startsWith("/api/v1/") && request.getHeader("Authorization") != null);
                })
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(c -> c.disable())
                .cors(c -> c.configurationSource(corsConfigurationSource))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized))
                .oauth2ResourceServer(o -> o.authenticationEntryPoint(unauthorized)
                        .authenticationManagerResolver(request -> authentication -> {
                            var bearer = (BearerTokenAuthenticationToken) authentication;
                            var user = tokens.verify(bearer.getToken());
                            return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
                        }))
                .build();
    }
}
