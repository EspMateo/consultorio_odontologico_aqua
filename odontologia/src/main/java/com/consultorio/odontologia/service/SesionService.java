package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.RefreshToken;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.RefreshTokenRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Emisión de sesiones: un JWT corto para cada request y un refresh token largo
 * (rotativo: cada uso lo reemplaza por uno nuevo) para renovar el JWT sin
 * volver a pedir la contraseña. Cerrar sesión invalida ambos.
 */
@Service
public class SesionService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Value("${jwt.refresh-expiration-days:7}")
    private long refreshExpirationDays;

    private final SecureRandom random = new SecureRandom();

    @Transactional
    public Map<String, Object> emitir(Usuario usuario) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken rt = new RefreshToken();
        rt.setTokenHash(sha256(refreshToken));
        rt.setUsuarioId(usuario.getId());
        rt.setExpira(LocalDateTime.now().plusDays(refreshExpirationDays));
        refreshTokenRepository.save(rt);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("token", jwtUtil.generateToken(usuario.getId(), usuario.getEmail(), usuario.getTokenVersionEfectiva()));
        response.put("refreshToken", refreshToken);
        response.put("id", usuario.getId());
        response.put("name", usuario.getName());
        response.put("email", usuario.getEmail());
        response.put("rol", usuario.getRolEfectivo().name());
        response.put("debeCambiarPassword", usuario.isDebeCambiarPasswordEfectivo());
        return response;
    }

    @Transactional
    public Map<String, Object> refrescar(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión vencida");
        }
        RefreshToken rt = refreshTokenRepository.findByTokenHash(sha256(refreshToken))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión vencida"));
        refreshTokenRepository.delete(rt);

        if (rt.getExpira().isBefore(LocalDateTime.now())) {
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión vencida");
        }
        Usuario usuario = usuarioRepository.findById(rt.getUsuarioId())
                .filter(Usuario::isActivoEfectivo)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Sesión vencida"));
        return emitir(usuario);
    }

    /**
     * Invalida todos los JWT y refresh tokens del usuario (en todas sus sesiones).
     */
    @Transactional
    public void cerrarSesion(Long usuarioId) {
        usuarioRepository.findById(usuarioId).ifPresent(usuario -> {
            usuario.setTokenVersion(usuario.getTokenVersionEfectiva() + 1);
            usuarioRepository.save(usuario);
        });
        refreshTokenRepository.borrarDeUsuario(usuarioId);
    }

    /**
     * Cierre de sesión cuando el JWT ya venció: se identifica por el refresh token.
     */
    @Transactional
    public void cerrarSesionPorRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(sha256(refreshToken))
                .ifPresent(rt -> cerrarSesion(rt.getUsuarioId()));
    }

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void limpiarVencidos() {
        refreshTokenRepository.borrarVencidos(LocalDateTime.now());
    }

    private static String sha256(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
