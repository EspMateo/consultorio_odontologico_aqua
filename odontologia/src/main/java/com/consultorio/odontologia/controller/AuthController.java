package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.security.LoginRateLimiter;
import com.consultorio.odontologia.security.RateLimiter;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.ErrorNegocio;
import com.consultorio.odontologia.service.RecuperacionPasswordService;
import com.consultorio.odontologia.service.RegistroService;
import com.consultorio.odontologia.service.SesionService;
import com.consultorio.odontologia.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // Solicitudes de registro / reenvíos de código por IP y por hora
    private static final int MAX_ENVIOS_POR_IP = 5;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private SesionService sesionService;

    @Autowired
    private RegistroService registroService;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private RecuperacionPasswordService recuperacionPasswordService;

    @Autowired
    private RateLimiter rateLimiter;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String email = body.get("email");
        String password = body.get("password");
        String ip = request.getRemoteAddr();

        long segundos = loginRateLimiter.segundosDeBloqueo(email, ip);
        if (segundos > 0) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                "Demasiados intentos fallidos. Probá de nuevo en " + segundos + " segundo(s)."
            );
        }

        Optional<Usuario> userOpt = usuarioService.login(email, password);
        if (userOpt.isPresent()) {
            loginRateLimiter.registrarLoginExitoso(email);
            if (!userOpt.get().isActivoEfectivo()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Tu cuenta está dada de baja. Consultá con el administrador.");
            }
            usuarioService.registrarLogin(userOpt.get());
            return ResponseEntity.ok(sesionService.emitir(userOpt.get()));
        }

        Optional<String> motivo = registroService.motivoRegistroIncompleto(email, password);
        if (motivo.isPresent()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(motivo.get());
        }

        loginRateLimiter.registrarIntentoFallido(email, ip);
        return ResponseEntity.badRequest().body("Credenciales incorrectas");
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(sesionService.refrescar(body.get("refreshToken")));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody(required = false) Map<String, String> body) {
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId != null) {
            sesionService.cerrarSesion(usuarioId);
        } else if (body != null) {
            sesionService.cerrarSesionPorRefreshToken(body.get("refreshToken"));
        }
        return ResponseEntity.noContent().build();
    }

    /** Cambio de contraseña del usuario logueado: { actual, nueva }. Devuelve una sesión nueva. */
    @PostMapping("/cambiar-password")
    public ResponseEntity<?> cambiarPassword(@RequestBody Map<String, String> body) {
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sesión vencida");
        }
        Usuario usuario = usuarioService.cambiarPassword(usuarioId, body.get("actual"), body.get("nueva"));
        sesionService.cerrarSesion(usuarioId);
        // cerrarSesion incrementó tokenVersion: se recarga para emitir con la versión nueva
        return ResponseEntity.ok(sesionService.emitir(usuarioService.findById(usuario.getId()).orElseThrow()));
    }

    /** Olvidé mi contraseña, paso 1: { email }. Responde igual exista o no la cuenta. */
    @PostMapping("/recuperar")
    public ResponseEntity<?> solicitarRecuperacion(@RequestBody Map<String, String> body, HttpServletRequest request) {
        limitarEnviosPorIp(request);
        recuperacionPasswordService.solicitar(body.get("email"));
        return ResponseEntity.ok(Map.of("mensaje",
                "Si el email tiene una cuenta activa, te enviamos un código de 6 dígitos."));
    }

    /** Olvidé mi contraseña, paso 2: { email, codigo, nueva } */
    @PostMapping("/recuperar/confirmar")
    public ResponseEntity<?> confirmarRecuperacion(@RequestBody Map<String, String> body) {
        recuperacionPasswordService.confirmar(body.get("email"), body.get("codigo"), body.get("nueva"));
        return ResponseEntity.ok(Map.of("mensaje", "Listo. Ya podés iniciar sesión con tu contraseña nueva."));
    }

    @PostMapping("/registro")
    public ResponseEntity<?> solicitarRegistro(@RequestBody Map<String, String> body, HttpServletRequest request) {
        limitarEnviosPorIp(request);
        registroService.solicitar(body.get("name"), body.get("email"), body.get("password"));
        return ResponseEntity.ok(Map.of("mensaje", "Te enviamos un código de 6 dígitos a tu email."));
    }

    @PostMapping("/registro/reenviar")
    public ResponseEntity<?> reenviarCodigo(@RequestBody Map<String, String> body, HttpServletRequest request) {
        limitarEnviosPorIp(request);
        registroService.reenviarCodigo(body.get("email"));
        return ResponseEntity.ok(Map.of("mensaje", "Te enviamos un código nuevo."));
    }

    @PostMapping("/registro/verificar")
    public ResponseEntity<?> verificarCodigo(@RequestBody Map<String, String> body) {
        boolean cuentaCreada = registroService.verificar(body.get("email"), body.get("codigo"));
        return ResponseEntity.ok(Map.of("estado", cuentaCreada ? "APROBADO" : "PENDIENTE_APROBACION"));
    }

    private void limitarEnviosPorIp(HttpServletRequest request) {
        if (!rateLimiter.permitir("registro:" + request.getRemoteAddr(), MAX_ENVIOS_POR_IP, Duration.ofHours(1))) {
            throw new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiadas solicitudes desde esta conexión. Probá de nuevo más tarde.");
        }
    }
}
