package com.booknext.review.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public boolean isTokenValid(String token) {
        try {
            extractClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    public Long extractUserId(String token) {
        Object id = extractClaims(token).get("userId");
        if (id == null) return null;
        return Long.valueOf(id.toString());
    }

    /**
     * Extracts the "verified" claim — set to true by the order-service
     * when a purchase is confirmed, then embedded into the JWT by auth-service.
     * Falls back to false if the claim is absent.
     */
    public boolean extractVerified(String token) {
        Object verified = extractClaims(token).get("verified");
        if (verified == null) return false;
        return Boolean.parseBoolean(verified.toString());
    }

    private Claims extractClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}