package com.medicare.gateway;

import com.medicare.gateway.filter.JwtAuthenticationFilter;
import com.medicare.gateway.security.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "medicare-health-alliances-super-secret-key-for-jwt-signing-2024";

    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(new JwtUtil(SECRET));

    private String tokenFor(String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    void requestWithoutTokenIsRejectedWith401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/doctors").build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
        assertNull(forwarded.get());
    }

    @Test
    void invalidTokenIsRejectedWith401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/doctors").header("Authorization", "Bearer not-a-real-token").build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void validTokenIsForwardedWithUserHeaders() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/appointments")
                        .header("Authorization", "Bearer " + tokenFor("john", "PATIENT")).build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        assertNotNull(forwarded.get());
        assertEquals("john", forwarded.get().getRequest().getHeaders().getFirst("X-User-Name"));
        assertEquals("PATIENT", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void patientCannotCreateDoctors() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/doctors")
                        .header("Authorization", "Bearer " + tokenFor("john", "PATIENT")).build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(403, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void adminCanCreateDoctors() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/doctors")
                        .header("Authorization", "Bearer " + tokenFor("admin", "ADMIN")).build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        assertNotNull(forwarded.get());
    }

    @Test
    void loginEndpointIsPublic() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/auth/login").build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        assertNotNull(forwarded.get());
    }
}
