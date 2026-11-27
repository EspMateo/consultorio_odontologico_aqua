package com.consultorio.odontologia.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Genera y valida los tokens JWT (de corta duración) usados para autenticar a
 * los usuarios logueados. La sesión se extiende con un refresh token.
 *
 * La clave se toma de jwt.secret (variable de entorno JWT_SECRET, string
 * random en Base64).
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret:}")
    private String secret;

    // 30 minutos por defecto; el refresh token renueva la sesión
    @Value("${jwt.expiration-ms:1800000}")
    private long expirationMs;

    private SecretKey signingKey;

    @PostConstruct
    private void init() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "Falta configurar la variable de entorno JWT_SECRET. " +
                "Generá una con: openssl rand -base64 32"
            );
        }
        byte[] keyBytes = Decoders.BASE64.decode(secret.trim());
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(Long userId, String email, int tokenVersion) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("ver", tokenVersion)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Devuelve los claims si el token tiene firma válida y no venció; null si no.
     */
    public Claims validarYExtraer(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getExpiration().after(new Date()) ? claims : null;
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
