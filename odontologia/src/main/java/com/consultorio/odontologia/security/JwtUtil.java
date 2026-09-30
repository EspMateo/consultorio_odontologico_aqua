package com.consultorio.odontologia.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Date;

/**
 * Genera y valida los tokens JWT (de corta duración) usados para autenticar a
 * los usuarios logueados. La sesión se extiende con un refresh token.
 *
 * La clave se toma de jwt.secret (variable de entorno JWT_SECRET en dev/prod,
 * string random en Base64). Si está vacía y hay jwt.secret-file configurado
 * (app de escritorio), se lee de ese archivo o se genera una clave random la
 * primera vez, así cada instalación tiene su propia clave.
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret:}")
    private String secret;

    @Value("${jwt.secret-file:}")
    private String secretFile;

    // 30 minutos por defecto; el refresh token renueva la sesión
    @Value("${jwt.expiration-ms:1800000}")
    private long expirationMs;

    private SecretKey signingKey;

    @PostConstruct
    private void init() throws IOException {
        if ((secret == null || secret.isBlank()) && secretFile != null && !secretFile.isBlank()) {
            secret = leerOGenerarSecreto(Path.of(secretFile));
        }
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "Falta configurar la variable de entorno JWT_SECRET. " +
                "Generá una con: openssl rand -base64 32"
            );
        }
        byte[] keyBytes = Decoders.BASE64.decode(secret.trim());
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    private String leerOGenerarSecreto(Path archivo) throws IOException {
        if (Files.exists(archivo)) {
            return Files.readString(archivo, StandardCharsets.UTF_8).trim();
        }
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String nuevo = Encoders.BASE64.encode(bytes);
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, nuevo, StandardCharsets.UTF_8);
        return nuevo;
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
