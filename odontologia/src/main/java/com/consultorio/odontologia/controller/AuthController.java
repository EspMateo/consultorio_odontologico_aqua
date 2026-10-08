package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.security.LoginRateLimiter;
import com.consultorio.odontologia.security.RateLimiter;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.ErrorNegocio;
import com.consultorio.odontologia.service.RegistroService;
import com.consultorio.odontologia.service.SesionService;
import com.consultorio.odontologia.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    // Registro de eventos de seguridad (logins, bloqueos). Nunca se loguea la contraseña.
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    // Solicitudes de registro / reenvíos de código por IP y por hora
    private static final int MAX_ENVIOS_POR_IP = 5;
    // Tope total de mails de registro por hora, aunque vengan de IPs distintas:
    // evita que se use la cuenta de Gmail del consultorio para mandar spam
    // (y que Google la suspenda). Para un consultorio sobra.
    private static final int MAX_ENVIOS_TOTALES = 30;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private SesionService sesionService;

    @Autowired
    private RegistroService registroService;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    @Autowired
    private RateLimiter rateLimiter;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String email = body.get("email");
        String password = body.get("password");
        String ip = request.getRemoteAddr();

        long segundos = loginRateLimiter.segundosDeBloqueo(email, ip);
        if (segundos > 0) {
            log.warn("Login bloqueado por demasiados intentos: email={} ip={}", paraLog(email), ip);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                "Demasiados intentos fallidos. Probá de nuevo en " + segundos + " segundo(s)."
            );
        }

        Optional<Usuario> userOpt = usuarioService.login(email, password);
        if (userOpt.isPresent()) {
            loginRateLimiter.registrarLoginExitoso(email);
            log.info("Login exitoso: usuarioId={} ip={}", userOpt.get().getId(), ip);
            return ResponseEntity.ok(sesionService.emitir(userOpt.get()));
        }

        Optional<String> motivo = registroService.motivoRegistroIncompleto(email, password);
        if (motivo.isPresent()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(motivo.get());
        }

        loginRateLimiter.registrarIntentoFallido(email, ip);
        log.warn("Login fallido: email={} ip={}", paraLog(email), ip);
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

    // Saca saltos de línea de lo que manda el cliente antes de escribirlo en el log,
    // para que no se puedan inventar líneas falsas en el registro.
    private static String paraLog(String valor) {
        return valor == null ? null : valor.replaceAll("[\\r\\n\\t]", "_");
    }

    private void limitarEnviosPorIp(HttpServletRequest request) {
        if (!rateLimiter.permitir("registro:" + request.getRemoteAddr(), MAX_ENVIOS_POR_IP, Duration.ofHours(1))) {
            throw new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiadas solicitudes desde esta conexión. Probá de nuevo más tarde.");
        }
        if (!rateLimiter.permitir("registro:total", MAX_ENVIOS_TOTALES, Duration.ofHours(1))) {
            log.warn("Se alcanzó el tope total de mails de registro por hora ({})", MAX_ENVIOS_TOTALES);
            throw new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS,
                    "El registro está temporalmente limitado. Probá de nuevo más tarde.");
        }
    }
}
