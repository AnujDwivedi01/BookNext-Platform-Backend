package com.booknext.gateway.util;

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
            Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token);

            System.out.println("✅ TOKEN VALID");
            return true;

        } catch (JwtException e) {
            System.out.println("❌ JWT ERROR: " + e.getMessage());
            return false;

        } catch (Exception e) {
            System.out.println("❌ GENERAL ERROR: " + e.getMessage());
            return false;
        }
    }
}