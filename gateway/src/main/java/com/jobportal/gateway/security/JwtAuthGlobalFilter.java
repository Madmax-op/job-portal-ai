package com.jobportal.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Global JWT filter at the gateway.
 * - Allows public paths through without checks.
 * - For protected paths, calls auth-service /auth/introspect.
 * - On success, forwards X-User-Name and X-User-Role headers downstream.
 */
@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private final WebClient webClient;
    private final String introspectUrl;

    private static final List<String> PUBLIC_PATHS = List.of(
            "/actuator/health",
            "/actuator/info",
            "/auth/login",
            "/auth/register",
            "/api/users/register",
            "/api/users/login",
            "/api/users/test-password",
            "/api/jobs/all",
            // Allow viewing job details without auth
            "/api/jobs/post"
    );

    public JwtAuthGlobalFilter(
            WebClient.Builder webClientBuilder,
            @Value("${auth.service.introspect-url}") String introspectUrl
    ) {
        this.webClient = webClientBuilder.build();
        this.introspectUrl = introspectUrl;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();

        // Allow CORS preflight without auth
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        // Skip JWT validation for public paths
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);

        return webClient.post()
                .uri(introspectUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(Map.of("token", token)))
                .retrieve()
                .bodyToMono(IntrospectResponse.class)
                .flatMap(introspect -> {
                    if (introspect == null || !introspect.isActive() || introspect.getUsername() == null) {
                        return unauthorized(exchange, "Invalid or expired token");
                    }

                    // Forward username and role to downstream services (single trusted values)
                    String role = introspect.getRole() == null ? "USER" : introspect.getRole();
                    ServerWebExchange mutated = exchange.mutate()
                            .request(builder -> builder
                                    .headers(h -> {
                                        h.set("X-User-Name", introspect.getUsername());
                                        h.set("X-User-Role", role);
                                    })
                            )
                            .build();

                    return chain.filter(mutated);
                })
                .onErrorResume(ex -> unauthorized(exchange, "Token introspection error"));
    }

    private boolean isPublicPath(String path) {
        if (path == null) {
            return true;
        }
        for (String publicPath : PUBLIC_PATHS) {
            if (path.equals(publicPath) || path.startsWith(publicPath + "/")) {
                return true;
            }
        }
        return false;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"error\":\"unauthorized\",\"message\":\"" + message + "\"}";
        return exchange.getResponse()
                .writeWith(Mono.just(exchange.getResponse()
                        .bufferFactory()
                        .wrap(body.getBytes())));
    }

    @Override
    public int getOrder() {
        // Run after built-in filters but before routing
        return -1;
    }

    public static class IntrospectResponse {
        private boolean active;
        private String username;
        private String role;

        public boolean isActive() {
            return active;
        }

        public void setActive(boolean active) {
            this.active = active;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }
}

