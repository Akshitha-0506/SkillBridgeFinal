package com.portal.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms}") long expirationMs) {
        if (secret.length() < 32) throw new IllegalArgumentException("JWT_SECRET must be at least 32 characters");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String issue(Long userId, String email, String role) {
        long now = System.currentTimeMillis();
        return Jwts.builder().subject(email).claim("userId", userId).claim("role", role)
                .issuedAt(new Date(now)).expiration(new Date(now + expirationMs)).signWith(key).compact();
    }

    public Identity parse(String token) {
        var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new Identity(claims.get("userId", Long.class), claims.getSubject(), claims.get("role", String.class));
    }

    public record Identity(Long userId, String email, String role) {}
}
