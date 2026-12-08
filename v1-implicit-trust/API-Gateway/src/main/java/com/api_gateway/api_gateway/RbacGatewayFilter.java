package com.api_gateway.api_gateway;

import io.jsonwebtoken.Claims;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Locale;

@Component
public class RbacGatewayFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;

    public RbacGatewayFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public int getOrder() {
        return -1;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        if (path.startsWith("/auth/")) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        String token = authorization.substring(7);
        Claims claims;
        try {
            claims = jwtService.parseToken(token);
        } catch (Exception ex) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        String role = claims.get("role", String.class);
        String userId = claims.getSubject();
        String email = claims.get("email", String.class);
        HttpMethod method = exchange.getRequest().getMethod();

        if (role == null || userId == null) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        if (!isAuthorized(method, path, role)) {
            return reject(exchange, HttpStatus.FORBIDDEN);
        }

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header("X-User-Role", role)
                .header("X-User-Id", userId)
                .header("X-User-Email", email == null ? "" : email)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private boolean isAuthorized(HttpMethod method, String path, String role) {
        String normalizedRole = role.toUpperCase(Locale.ROOT);

        if (HttpMethod.POST.equals(method) && "/user/add".equals(path)) {
            return "ADMIN".equals(normalizedRole);
        }

        if (HttpMethod.GET.equals(method) && "/user/all".equals(path)) {
            return "ADMIN".equals(normalizedRole);
        }

        if (HttpMethod.GET.equals(method) && path.startsWith("/user/")) {
            return "ADMIN".equals(normalizedRole) || "USER".equals(normalizedRole);
        }

        if (HttpMethod.GET.equals(method) && "/location/all".equals(path)) {
            return "ADMIN".equals(normalizedRole);
        }

        if (HttpMethod.GET.equals(method) && path.startsWith("/location/user/")) {
            return "ADMIN".equals(normalizedRole) || "USER".equals(normalizedRole);
        }

        if (HttpMethod.POST.equals(method) && "/location/add".equals(path)) {
            return "ADMIN".equals(normalizedRole) || "USER".equals(normalizedRole);
        }

        return "ADMIN".equals(normalizedRole) || "USER".equals(normalizedRole);
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }
}
