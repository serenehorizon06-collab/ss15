package com.rikkei.ss15.security;

import com.rikkei.ss15.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long accessExpiration;
    private final long refreshExpiration;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-expiration}") long accessExpiration,
            @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiration = accessExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    public String generateAccessToken(User user) {
        return generateToken(user, TokenType.ACCESS, accessExpiration);
    }

    public String generateRefreshToken(User user) {
        return generateToken(user, TokenType.REFRESH, refreshExpiration);
    }

    public boolean isValidAccessToken(String token, UserDetails userDetails) {
        return isValidToken(token, userDetails, TokenType.ACCESS);
    }

    public boolean isValidRefreshToken(String token, UserDetails userDetails) {
        return isValidToken(token, userDetails, TokenType.REFRESH);
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public TokenType extractTokenType(String token) {
        return TokenType.valueOf(extractAllClaims(token).get("type", String.class));
    }

    private String generateToken(User user, TokenType tokenType, long expirationMs) {
        Date now = new Date();
        Date expiresAt = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getRole().name())
                .claim("type", tokenType.name())
                .issuedAt(now)
                .expiration(expiresAt)
                .signWith(secretKey)
                .compact();
    }

    private boolean isValidToken(String token, UserDetails userDetails, TokenType expectedType) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.getSubject().equals(userDetails.getUsername())
                    && expectedType.name().equals(claims.get("type", String.class))
                    && claims.getExpiration().after(new Date());
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
