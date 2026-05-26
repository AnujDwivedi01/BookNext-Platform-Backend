package com.booknext.review.util;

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
    void roundTripAndVerified() {
        Key key = Keys.hmacShaKeyFor(SECRET.getBytes());
        String token = Jwts.builder()
                .setSubject("e@mail.com")
                .claim("role", "USER")
                .claim("userId", 8L)
                .claim("verified", true)
                .signWith(key)
                .compact();
        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals("e@mail.com", jwtUtil.extractEmail(token));
        assertEquals("USER", jwtUtil.extractRole(token));
        assertEquals(8L, jwtUtil.extractUserId(token));
        assertTrue(jwtUtil.extractVerified(token));
    }

    @Test
    void verifiedDefaultsFalse() {
        Key key = Keys.hmacShaKeyFor(SECRET.getBytes());
        String token = Jwts.builder()
                .setSubject("e@mail.com")
                .claim("role", "USER")
                .claim("userId", 1L)
                .signWith(key)
                .compact();
        assertFalse(jwtUtil.extractVerified(token));
    }

    @Test
    void invalidToken() {
        assertFalse(jwtUtil.isTokenValid("z"));
    }
}
