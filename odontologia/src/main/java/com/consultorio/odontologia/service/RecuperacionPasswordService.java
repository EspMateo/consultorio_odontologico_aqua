package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.RecuperacionPassword;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.RecuperacionPasswordRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * "Olvidé mi contraseña": se manda un código de 6 dígitos al mail y, con ese
 * código, el usuario elige una contraseña nueva sin depender de un admin.
 *
 * Para no revelar qué mails tienen cuenta, pedir el código siempre responde
 * lo mismo, exista o no el usuario.
 */
@Service
public class RecuperacionPasswordService {

    private static final Duration VALIDEZ_CODIGO = Duration.ofMinutes(15);
    private static final Duration ESPERA_REENVIO = Duration.ofSeconds(60);
    private static final int MAX_INTENTOS = 5;
    public static final int MINIMO_PASSWORD = 8;

    @Autowired
    private RecuperacionPasswordRepository recuperacionRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private SesionService sesionService;

    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void solicitar(String email) {
        Optional<Usuario> usuarioOpt = buscarUsuario(email).filter(Usuario::isActivoEfectivo);
        if (usuarioOpt.isEmpty()) {
            return; // misma respuesta que si existiera
        }
        Usuario usuario = usuarioOpt.get();
        RecuperacionPassword recuperacion = recuperacionRepository.findByUsuarioId(usuario.getId())
                .orElseGet(RecuperacionPassword::new);
        if (recuperacion.getUltimoEnvio() != null
                && recuperacion.getUltimoEnvio().plus(ESPERA_REENVIO).isAfter(LocalDateTime.now())) {
            return; // ya se mandó uno hace menos de un minuto; misma respuesta para no revelar la cuenta
        }
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        recuperacion.setUsuarioId(usuario.getId());
        recuperacion.setCodigoHash(passwordEncoder.encode(codigo));
        recuperacion.setCodigoExpira(LocalDateTime.now().plus(VALIDEZ_CODIGO));
        recuperacion.setIntentos(0);
        recuperacion.setUltimoEnvio(LocalDateTime.now());
        recuperacionRepository.save(recuperacion);

        emailService.enviar(usuario.getEmail(), "AQUA: código para recuperar tu contraseña: " + codigo,
                "Hola " + usuario.getName() + ",\n\nTu código para elegir una contraseña nueva en el sistema del "
                        + "consultorio AQUA es:\n\n    " + codigo + "\n\nVence en 15 minutos. Si no lo pediste, "
                        + "ignorá este mail: tu contraseña actual sigue funcionando.");
    }

    @Transactional(noRollbackFor = ErrorNegocio.class)
    public void confirmar(String email, String codigo, String nueva) {
        ErrorNegocio invalido = new ErrorNegocio(HttpStatus.BAD_REQUEST, "El código no es válido o ya venció. Pedí uno nuevo.");
        Usuario usuario = buscarUsuario(email).filter(Usuario::isActivoEfectivo).orElseThrow(() -> invalido);
        RecuperacionPassword recuperacion = recuperacionRepository.findByUsuarioId(usuario.getId())
                .orElseThrow(() -> invalido);

        if (recuperacion.getCodigoExpira().isBefore(LocalDateTime.now())) {
            recuperacionRepository.delete(recuperacion);
            throw invalido;
        }
        if (recuperacion.getIntentos() >= MAX_INTENTOS) {
            throw new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos. Pedí un código nuevo.");
        }
        if (codigo == null || !passwordEncoder.matches(codigo.trim(), recuperacion.getCodigoHash())) {
            recuperacion.setIntentos(recuperacion.getIntentos() + 1);
            recuperacionRepository.save(recuperacion);
            int restantes = MAX_INTENTOS - recuperacion.getIntentos();
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, restantes > 0
                    ? "Código incorrecto. Te quedan " + restantes + " intento(s)."
                    : "Código incorrecto. Pedí un código nuevo.");
        }
        if (nueva == null || nueva.length() < MINIMO_PASSWORD) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST,
                    "La contraseña nueva debe tener al menos " + MINIMO_PASSWORD + " caracteres.");
        }

        usuario.setPassword(passwordEncoder.encode(nueva));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
        recuperacionRepository.delete(recuperacion);
        // Cierra todas las sesiones abiertas con la contraseña anterior
        sesionService.cerrarSesion(usuario.getId());
    }

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void limpiarVencidas() {
        recuperacionRepository.borrarVencidas(LocalDateTime.now());
    }

    private Optional<Usuario> buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email == null ? "" : email.trim());
    }
}
