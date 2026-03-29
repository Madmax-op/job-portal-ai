package com.jobportal.gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Removes client-supplied identity headers so {@link JwtAuthGlobalFilter} can set trusted values.
 * Must run before JWT validation (lower order = earlier).
 */
@Component
public class StripClientIdentityHeadersFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request =
                exchange.getRequest().mutate()
                        .headers(headers -> {
                            headers.remove("X-User-Name");
                            headers.remove("X-User-Role");
                        })
                        .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
