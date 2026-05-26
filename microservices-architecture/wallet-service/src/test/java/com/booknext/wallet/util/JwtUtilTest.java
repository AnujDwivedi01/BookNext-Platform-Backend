package com.booknext.wallet.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.Key;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private static final String SECRET = "12345678901234567890123456789012";

    private final JwtUtil jwtUtil = new JwtUtil();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
    }

    @Test
    void roundTrip() {
        Key key = Keys.hmacShaKeyFor(SECRET.getBytes());
        String token = Jwts.builder()
                .setSubject("w@w.com")
                .claim("role", "USER")
                .claim("userId", 11L)
                .signWith(key)
                .compact();
        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals("w@w.com", jwtUtil.extractEmail(token));
        assertEquals("USER", jwtUtil.extractRole(token));
        assertEquals(11L, jwtUtil.extractUserId(token));
    }

    @Test
    void invalid() {
        assertFalse(jwtUtil.isTokenValid("x"));
    }
}
