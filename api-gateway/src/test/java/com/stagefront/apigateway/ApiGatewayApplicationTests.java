package com.stagefront.apigateway;

import com.stagefront.apigateway.filter.JwtAuthenticationFilter;
import com.stagefront.apigateway.security.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private WebTestClient webTestClient;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private String generateToken(String email, String role, long offsetMs) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + offsetMs))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    void routesAndHealthEndpointAreConfigured() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(route -> route.getId())
                .collectList()
                .block();

        assertThat(routeIds).contains("auth-service-direct", "auth-service-api", "event-service", "booking-service");

        webTestClient.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();

        webTestClient.get().uri("/fallback/event-service")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody()
                .jsonPath("$.success").isEqualTo(false);
    }

    @Test
    void jwtFilterProtectsEndpointsEnforcesRolesAndForwardsHeaders() {
        GatewayFilterChain passThrough = exchange -> Mono.empty();

        // Missing token on protected endpoint -> 401
        MockServerWebExchange unauthExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/bookings/my").build()
        );
        jwtAuthenticationFilter.filter(unauthExchange, passThrough).block();
        assertThat(unauthExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // Expired token -> 401
        String expiredToken = generateToken("user@stagefront.com", "USER", -60_000);
        assertThat(jwtUtil.validateToken(expiredToken)).isFalse();
        MockServerWebExchange expiredExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/bookings/my")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                        .build()
        );
        jwtAuthenticationFilter.filter(expiredExchange, passThrough).block();
        assertThat(expiredExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // USER role attempting POST /api/events -> 403
        String userToken = generateToken("user@stagefront.com", "USER", 3600_000);
        MockServerWebExchange forbiddenExchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .build()
        );
        jwtAuthenticationFilter.filter(forbiddenExchange, passThrough).block();
        assertThat(forbiddenExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ADMIN role attempting POST /api/events -> forwarded with X-User-Email & X-User-Role
        String adminToken = generateToken("admin@stagefront.com", "ADMIN", 3600_000);
        MockServerWebExchange adminExchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .build()
        );
        AtomicReference<HttpHeaders> forwardedHeaders = new AtomicReference<>();
        jwtAuthenticationFilter.filter(adminExchange, exchange -> {
            forwardedHeaders.set(exchange.getRequest().getHeaders());
            return Mono.empty();
        }).block();

        assertThat(adminExchange.getResponse().getStatusCode()).isNull();
        assertThat(forwardedHeaders.get().getFirst("X-User-Email")).isEqualTo("admin@stagefront.com");
        assertThat(forwardedHeaders.get().getFirst("X-User-Role")).isEqualTo("ADMIN");
    }
}
