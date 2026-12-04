package com.microservice.Login.security;

import com.microservice.Login.model.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Crea y firma los tokens JWT (HS256).
 *
 * El payload (claims) incluye:
 *   iss  -> login-service (quien emitio el token)
 *   sub  -> nombre de usuario
 *   role -> rol del usuario
 *   iat  -> fecha de emision
 *   exp  -> fecha de expiracion
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final String issuer;
    private final long expirationMinutes;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {

        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);

        // HS256 exige una clave de al menos 256 bits (32 bytes).
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException(
                    "app.jwt.secret debe tener al menos 32 caracteres para firmar con HS256");
        }

        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.issuer = issuer;
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();

        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getUsername())
                .claim("role", user.getRole())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }
}
