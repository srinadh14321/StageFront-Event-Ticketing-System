package com.stagefront.apigateway.filter;

import com.stagefront.apigateway.security.JwtUtil;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth/register",
            "/auth/login",
            "/auth/validate",
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/validate",
            "/swagger-ui",
            "/webjars",
            "/v3/api-docs",
            "/auth-service/v3/api-docs",
            "/event-service/v3/api-docs",
            "/booking-service/v3/api-docs",
            "/actuator/health",
            "/actuator/info",
            "/fallback"
    );

    // Paths that are always public (exact prefix match done in isPublicEndpoint)
    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/swagger-ui",
            "/webjars",
            "/v3/api-docs",
            "/auth-service/v3",
            "/event-service/v3",
            "/booking-service/v3",
            "/user-service/v3",
            "/notification-service/v3"
    );

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        if (method == HttpMethod.OPTIONS || isPublicEndpoint(path, method)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "JWT token is invalid or expired");
        }

        String email = jwtUtil.extractUsername(token);
        String role = jwtUtil.extractRole(token);

        if (requiresOrganizerOrAdmin(path, method) && !"ADMIN".equals(role) && !"ORGANIZER".equals(role)) {
            return writeError(exchange, HttpStatus.FORBIDDEN, "ADMIN or ORGANIZER role required");
        }

        if (requiresAdminOnly(path, method) && !"ADMIN".equals(role)) {
            return writeError(exchange, HttpStatus.FORBIDDEN, "ADMIN role required");
        }

        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Email", email)
                .header("X-User-Role", role)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private boolean isPublicEndpoint(String path, HttpMethod method) {
        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            return true;
        }
        if (PUBLIC_PREFIXES.stream().anyMatch(path::startsWith)) {
            return true;
        }
        return method == HttpMethod.GET && path.startsWith("/api/events");
    }

    private boolean requiresOrganizerOrAdmin(String path, HttpMethod method) {
        if (!path.startsWith("/api/events")) {
            return false;
        }
        if (method == HttpMethod.POST && (path.endsWith("/reserve") || path.endsWith("/release"))) {
            return false;
        }
        return method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.DELETE;
    }

    private boolean requiresAdminOnly(String path, HttpMethod method) {
        if (path.startsWith("/auth/users") || path.startsWith("/api/auth/users")) {
            return true;
        }
        return method == HttpMethod.GET && "/api/bookings".equals(path);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String body = String.format(
                "{\"success\":false,\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                status.value(),
                status.getReasonPhrase(),
                message,
                exchange.getRequest().getURI().getPath()
        );
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
