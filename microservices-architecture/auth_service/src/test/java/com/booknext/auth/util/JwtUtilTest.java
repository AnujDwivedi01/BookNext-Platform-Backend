package com.booknext.auth.util;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "8f3a9c7b2d1e4f6a9b8c3d5e7f1a2b4c9d6e8f0a1b3c5d7e9f2a4b6c8d0e1f3");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3_600_000L);
    }

    @Test
    void generateTokenSupportsExtractingEmailAndRole() {
        String token = jwtUtil.generateToken("auth@example.com", "ADMIN", 10L);

        assertEquals("auth@example.com", jwtUtil.extractEmail(token));
        assertEquals("ADMIN", jwtUtil.extractRole(token));
        assertTrue(jwtUtil.isTokenValid(token));
        assertFalse(jwtUtil.isTokenExpired(token));
    }

    @Test
    void isTokenValidReturnsFalseForMalformedToken() {
        assertFalse(jwtUtil.isTokenValid("not-a-valid-jwt"));
    }

    @Test
    void expiredTokenIsRejected() {
        ReflectionTestUtils.setField(jwtUtil, "expiration", -1L);
        String token = jwtUtil.generateToken("expired@example.com", "USER", 11L);

        assertFalse(jwtUtil.isTokenValid(token));
        assertThrows(ExpiredJwtException.class, () -> jwtUtil.isTokenExpired(token));
    }
}
