package com.jobportal.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // Browser uses same-origin nginx :3000; forwarded Origin + reactive CORS caused empty 403s on POST /auth/*
                .cors(ServerHttpSecurity.CorsSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/auth/**",
                                "/api/users/register",
                                "/api/users/login",
                                "/api/users/test-password",
                                "/api/jobs/all",
                                "/api/jobs/post/*"
                        ).permitAll()
                        // JwtAuthGlobalFilter performs token validation/authorization.
                        .anyExchange().permitAll()
                )
                .httpBasic(httpBasic -> httpBasic.disable());

        return http.build();
    }
}

