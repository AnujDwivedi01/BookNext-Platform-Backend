package com.booknext.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsWebFilter;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class SecurityConfigTest {

    @Test
    void createsSecurityWebFilterChain() {
        SecurityConfig config = new SecurityConfig();
        ServerHttpSecurity http = ServerHttpSecurity.http();

        SecurityWebFilterChain chain = config.securityWebFilterChain(http);

        assertNotNull(chain);
    }

    @Test
    void createsCorsWebFilter() {
        SecurityConfig config = new SecurityConfig();

        CorsWebFilter filter = config.corsWebFilter();

        assertNotNull(filter);
    }
}
