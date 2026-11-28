package com.medicare.gateway.filter;

import com.medicare.gateway.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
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

/**
 * Runs for every request that goes through the gateway.
 * - /auth/** is public
 * - everything else needs a valid "Authorization: Bearer <jwt>" header
 * - some write operations are limited to the ADMIN and DOCTOR roles
 * The username and role from the token are passed on to the services as X-User-Name / X-User-Role.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // CORS pre-flight requests and login/register do not carry a token
        if (HttpMethod.OPTIONS.equals(method) || path.startsWith("/auth/")) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(authHeader.substring(7));
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }

        String username = claims.getSubject();
        String role = claims.get("role", String.class);
        if (role == null) {
            role = "PATIENT";
        }

        if (requiresStaffRole(path, method) && !("ADMIN".equals(role) || "DOCTOR".equals(role))) {
            return reject(exchange, HttpStatus.FORBIDDEN, "This operation needs the ADMIN or DOCTOR role");
        }

        ServerHttpRequest mutated = request.mutate()
                .header("X-User-Name", username)
                .header("X-User-Role", role)
                .build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private boolean requiresStaffRole(String path, HttpMethod method) {
        if (path.startsWith("/doctors") && !HttpMethod.GET.equals(method)) {
            return true;
        }
        if (path.startsWith("/billing") && HttpMethod.POST.equals(method)) {
            return true;
        }
        return path.matches("/appointments/\\d+/complete");
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"status\":" + status.value() + ",\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
