package com.ecoloop.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/** Test utility: builds tokens with controlled validity. */
public final class JwtServiceTestHelper {

    private JwtServiceTestHelper() {
    }

    /** A token signed with the test secret but already expired. */
    public static String expiredTokenFor(String email) {
        String secret = "dev-only-ecoloop-jwt-secret-change-me-0123456789abcdef";
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .issuedAt(Date.from(now.minusSeconds(7200)))
                .expiration(Date.from(now.minusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
