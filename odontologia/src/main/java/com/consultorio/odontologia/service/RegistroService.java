package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.RegistroPendiente;
import com.consultorio.odontologia.entity.Rol;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.RegistroPendienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Registro de cuentas nuevas en tres pasos:
 * 1) solicitar: se guarda un RegistroPendiente y se manda un código de 6 dígitos al mail
 * 2) verificar: el usuario ingresa el código; el mail queda validado
 * 3) aprobar/rechazar: un admin decide; recién al aprobar se crea el Usuario
 *
 * El mail configurado como admin (app.admin-email) se aprueba solo al verificar,
 * porque no hay nadie más que pueda aprobarlo.
 */
@Service
public class RegistroService {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Duration VALIDEZ_CODIGO = Duration.ofMinutes(15);
    private static final Duration ESPERA_REENVIO = Duration.ofSeconds(60);
    private static final int MAX_INTENTOS_CODIGO = 5;

    @Autowired
    private RegistroPendienteRepository registroRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Value("${app.admin-email:}")
    private String adminEmail;

    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void solicitar(String name, String email, String password) {
        String emailNorm = normalizar(email);
        String nombre = name == null ? "" : name.trim();

        if (nombre.isEmpty() || nombre.length() > 100) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El nombre completo es obligatorio (máximo 100 caracteres)");
        }
        if (!EMAIL.matcher(emailNorm).matches()) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El email no tiene un formato válido");
        }
        if (password == null || password.length() < 5) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 5 caracteres");
        }
        if (usuarioRepository.findByEmailIgnoreCase(emailNorm).isPresent()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Ese email ya tiene una cuenta. Iniciá sesión.");
        }

        RegistroPendiente registro = registroRepository.findByEmail(emailNorm).orElse(null);
        if (registro != null && registro.isEmailVerificado()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT,
                    "Ese email ya fue validado y está esperando la aprobación del administrador.");
        }
        if (registro == null) {
            registro = new RegistroPendiente();
            registro.setEmail(emailNorm);
            registro.setCreado(LocalDateTime.now());
        } else {
            verificarEsperaReenvio(registro);
        }
        registro.setName(nombre);
        registro.setPasswordHash(passwordEncoder.encode(password));
        enviarCodigo(registro);
    }

    @Transactional
    public void reenviarCodigo(String email) {
        RegistroPendiente registro = registroRepository.findByEmail(normalizar(email))
                .filter(r -> !r.isEmailVerificado())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND,
                        "No hay un registro pendiente de validar para ese email."));
        verificarEsperaReenvio(registro);
        enviarCodigo(registro);
    }

    /**
     * @return true si la cuenta quedó creada (admin), false si queda esperando aprobación
     */
    @Transactional(noRollbackFor = ErrorNegocio.class)
    public boolean verificar(String email, String codigo) {
        String emailNorm = normalizar(email);
        RegistroPendiente registro = registroRepository.findByEmail(emailNorm)
                .filter(r -> !r.isEmailVerificado())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND,
                        "No hay un registro pendiente de validar para ese email."));

        if (registro.getCodigoHash() == null || registro.getCodigoExpira().isBefore(LocalDateTime.now())) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El código venció. Pedí uno nuevo.");
        }
        if (registro.getIntentosCodigo() >= MAX_INTENTOS_CODIGO) {
            throw new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos. Pedí un código nuevo.");
        }
        if (codigo == null || !passwordEncoder.matches(codigo.trim(), registro.getCodigoHash())) {
            registro.setIntentosCodigo(registro.getIntentosCodigo() + 1);
            registroRepository.save(registro);
            int restantes = MAX_INTENTOS_CODIGO - registro.getIntentosCodigo();
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, restantes > 0
                    ? "Código incorrecto. Te quedan " + restantes + " intento(s)."
                    : "Código incorrecto. Pedí un código nuevo.");
        }

        if (!emailNorm.isEmpty() && mailsAdminConfig().contains(emailNorm)) {
            crearUsuario(registro, Rol.ADMIN);
            return true;
        }

        registro.setEmailVerificado(true);
        registro.setCodigoHash(null);
        registroRepository.save(registro);
        // Se avisa a todos los administradores (y al mail de app.admin-email, si está)
        for (String destino : mailsAdministradores()) {
            emailService.enviarSinFallar(destino, "AQUA: nueva cuenta para aprobar",
                    registro.getName() + " (" + registro.getEmail() + ") validó su mail y está esperando "
                            + "tu aprobación.\n\nEntrá al sistema y abrí la sección \"Usuarios\" para aprobarla o rechazarla.");
        }
        return false;
    }

    public List<RegistroPendiente> listarParaAprobar() {
        return registroRepository.findByEmailVerificadoTrueOrderByCreadoAsc();
    }

    @Transactional
    public void aprobar(Long id) {
        RegistroPendiente registro = buscarVerificado(id);
        crearUsuario(registro, Rol.USER);
        emailService.enviarSinFallar(registro.getEmail(), "AQUA: tu cuenta fue aprobada",
                "Hola " + registro.getName() + ",\n\nEl administrador aprobó tu cuenta. Ya podés iniciar sesión "
                        + "con tu email y la contraseña que elegiste.");
    }

    @Transactional
    public void rechazar(Long id) {
        RegistroPendiente registro = buscarVerificado(id);
        registroRepository.delete(registro);
        emailService.enviarSinFallar(registro.getEmail(), "AQUA: solicitud de cuenta rechazada",
                "Hola " + registro.getName() + ",\n\nTu solicitud de cuenta en el sistema del consultorio no fue aprobada.");
    }

    /**
     * Para el login: describe por qué no puede entrar alguien cuyo registro
     * todavía no terminó (solo si la contraseña coincide).
     */
    public Optional<String> motivoRegistroIncompleto(String email, String password) {
        return registroRepository.findByEmail(normalizar(email))
                .filter(r -> password != null && passwordEncoder.matches(password, r.getPasswordHash()))
                .map(r -> r.isEmailVerificado()
                        ? "Tu cuenta está esperando la aprobación del administrador."
                        : "Todavía no validaste tu email. Terminá el registro con el código que te enviamos.");
    }

    // Registros que nunca validaron el mail se descartan a las 24 horas
    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void limpiarNoVerificados() {
        registroRepository.borrarNoVerificadosAnterioresA(LocalDateTime.now().minusHours(24));
    }

    private void crearUsuario(RegistroPendiente registro, Rol rol) {
        if (usuarioRepository.findByEmailIgnoreCase(registro.getEmail()).isPresent()) {
            registroRepository.delete(registro);
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Ese email ya tiene una cuenta.");
        }
        Usuario usuario = new Usuario();
        usuario.setEmail(registro.getEmail());
        usuario.setName(registro.getName());
        usuario.setPassword(registro.getPasswordHash());
        usuario.setRol(rol);
        usuario.setTokenVersion(0);
        usuario.setActivo(true);
        usuario.setCreadoEn(LocalDateTime.now());
        usuarioRepository.save(usuario);
        registroRepository.delete(registro);
    }

    private RegistroPendiente buscarVerificado(Long id) {
        return registroRepository.findById(id)
                .filter(RegistroPendiente::isEmailVerificado)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "La solicitud ya no existe."));
    }

    private void verificarEsperaReenvio(RegistroPendiente registro) {
        if (registro.getUltimoEnvio() != null
                && registro.getUltimoEnvio().plus(ESPERA_REENVIO).isAfter(LocalDateTime.now())) {
            throw new ErrorNegocio(HttpStatus.TOO_MANY_REQUESTS,
                    "Esperá un minuto antes de pedir otro código.");
        }
    }

    private void enviarCodigo(RegistroPendiente registro) {
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        registro.setCodigoHash(passwordEncoder.encode(codigo));
        registro.setCodigoExpira(LocalDateTime.now().plus(VALIDEZ_CODIGO));
        registro.setIntentosCodigo(0);
        registro.setUltimoEnvio(LocalDateTime.now());
        registroRepository.save(registro);

        emailService.enviar(registro.getEmail(), "AQUA: tu código de verificación es " + codigo,
                "Hola " + registro.getName() + ",\n\nTu código para validar el email en el sistema del "
                        + "consultorio AQUA es:\n\n    " + codigo + "\n\nVence en 15 minutos. Si no pediste "
                        + "crear una cuenta, ignorá este mail.");
    }

    private java.util.Set<String> mailsAdministradores() {
        java.util.Set<String> mails = new java.util.LinkedHashSet<>();
        mails.addAll(mailsAdminConfig());
        usuarioRepository.findByRol(Rol.ADMIN).stream()
                .map(Usuario::getEmail)
                .filter(m -> m != null && !m.isBlank() && !m.endsWith(".localhost"))
                .forEach(m -> mails.add(normalizar(m)));
        return mails;
    }

    /** app.admin-email admite varios mails separados por coma. */
    private java.util.Set<String> mailsAdminConfig() {
        java.util.Set<String> mails = new java.util.LinkedHashSet<>();
        if (adminEmail == null) return mails;
        for (String m : adminEmail.split(",")) {
            String n = normalizar(m);
            if (!n.isEmpty()) mails.add(n);
        }
        return mails;
    }

    private static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
