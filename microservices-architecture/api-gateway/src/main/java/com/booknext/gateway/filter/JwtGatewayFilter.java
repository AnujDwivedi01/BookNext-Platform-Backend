package com.booknext.gateway.filter;

import com.booknext.gateway.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.*;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtGatewayFilter implements GlobalFilter {

    private final JwtUtil jwtUtil;

    public JwtGatewayFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();

        System.out.println("➡️ REQUEST PATH: " + path);

        // Always allow preflight OPTIONS requests (CORS)
        if (method == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        // Allow all /auth/** without token
        if (path.startsWith("/auth")) {
            return chain.filter(exchange);
        }

        // ── Public read-only routes (no token required) ──────────────────────
        // Guests can browse the catalog and read reviews
        if (method == HttpMethod.GET && path.startsWith("/books")) {
            return chain.filter(exchange);
        }
        if (method == HttpMethod.GET && path.startsWith("/reviews/book/")) {
            return chain.filter(exchange);
        }

        // ── All other routes require a valid JWT ─────────────────────────────
        String header = exchange.getRequest().getHeaders().getFirst("Authorization");

        System.out.println("➡️ HEADER: " + header);

        if (header == null || !header.startsWith("Bearer ")) {
            System.out.println("❌ No token found");
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        String token = header.substring(7);

        System.out.println("➡️ TOKEN: " + token);

        if (!jwtUtil.isTokenValid(token)) {
            System.out.println("❌ Invalid token");
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        System.out.println("✅ Token valid");

        return chain.filter(exchange);
    }
}