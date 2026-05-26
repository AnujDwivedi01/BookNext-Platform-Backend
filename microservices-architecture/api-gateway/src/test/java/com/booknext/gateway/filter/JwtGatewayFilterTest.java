package com.booknext.gateway.filter;

import com.booknext.gateway.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtGatewayFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Test
    void allowsOptionsRequest() {
        JwtGatewayFilter filter = new JwtGatewayFilter(jwtUtil);
        MockServerHttpRequest request = MockServerHttpRequest.method(HttpMethod.OPTIONS, "/books").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean called = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            called.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(called.get());
    }

    @Test
    void allowsAuthPathWithoutToken() {
        JwtGatewayFilter filter = new JwtGatewayFilter(jwtUtil);
        MockServerHttpRequest request = MockServerHttpRequest.get("/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean called = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            called.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(called.get());
    }

    @Test
    void rejectsMissingBearerHeader() {
        JwtGatewayFilter filter = new JwtGatewayFilter(jwtUtil);
        MockServerHttpRequest request = MockServerHttpRequest.get("/book/list").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void rejectsInvalidToken() {
        JwtGatewayFilter filter = new JwtGatewayFilter(jwtUtil);
        MockServerHttpRequest request = MockServerHttpRequest.get("/book/list")
                .header("Authorization", "Bearer bad-token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilterChain chain = ex -> Mono.empty();
        when(jwtUtil.isTokenValid("bad-token")).thenReturn(false);

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void allowsValidToken() {
        JwtGatewayFilter filter = new JwtGatewayFilter(jwtUtil);
        MockServerHttpRequest request = MockServerHttpRequest.get("/book/list")
                .header("Authorization", "Bearer good-token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean called = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            called.set(true);
            return Mono.empty();
        };
        when(jwtUtil.isTokenValid("good-token")).thenReturn(true);

        filter.filter(exchange, chain).block();

        assertTrue(called.get());
    }
}
