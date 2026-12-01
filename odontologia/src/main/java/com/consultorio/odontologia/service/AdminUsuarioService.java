package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.admin.UsuarioAdminDTO;
import com.consultorio.odontologia.entity.Rol;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.RegistroPendienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.util.DTOConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Gestión de cuentas por el ADMIN: listado, alta manual, edición, baja lógica,
 * reactivación y reseteo forzado de contraseña. Las solicitudes de registro
 * pendientes se aprueban/rechazan con RegistroService.
 *
 * Reglas: un admin no puede darse de baja ni quitarse el rol a sí mismo, y
 * siempre tiene que quedar al menos un ADMIN activo.
 */
@Service
public class AdminUsuarioService {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final String CARACTERES_TEMPORAL = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RegistroPendienteRepository registroRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private SesionService sesionService;

    private final SecureRandom random = new SecureRandom();

    /**
     * @param estado PENDIENTE, ACTIVO, INACTIVO o null (todos)
     * @param busqueda texto contenido en el nombre o el email
     */
    public List<UsuarioAdminDTO> listar(String estado, String busqueda) {
        String filtro = estado == null || estado.isBlank() ? null : estado.trim().toUpperCase(Locale.ROOT);
        List<UsuarioAdminDTO> filas = new ArrayList<>();
        if (filtro == null || DTOConverter.ESTADO_PENDIENTE.equals(filtro)) {
            registroRepository.findByEmailVerificadoTrueOrderByCreadoAsc().stream()
                    .map(DTOConverter::convertirRegistroPendienteADTO)
                    .forEach(filas::add);
        }
        if (filtro == null || !DTOConverter.ESTADO_PENDIENTE.equals(filtro)) {
            usuarioRepository.findAll().stream()
                    .map(DTOConverter::convertirUsuarioAdminADTO)
                    .filter(u -> filtro == null || filtro.equals(u.estado()))
                    .forEach(filas::add);
        }
        String texto = busqueda == null ? "" : busqueda.trim().toLowerCase(Locale.ROOT);
        return filas.stream()
                .filter(u -> texto.isEmpty() || contiene(u.name(), texto) || contiene(u.email(), texto))
                .sorted(Comparator.comparing(UsuarioAdminDTO::estado).reversed()
                        .thenComparing(u -> u.name() == null ? "" : u.name().toLowerCase(Locale.ROOT)))
                .toList();
    }

    public UsuarioAdminDTO detalle(Long id) {
        return DTOConverter.convertirUsuarioAdminADTO(buscar(id));
    }

    /** Alta manual: la cuenta queda activa con una contraseña temporal que se manda por mail. */
    @Transactional
    public UsuarioAdminDTO alta(String name, String email, String rol) {
        String nombre = validarNombre(name);
        String emailNorm = validarEmail(email);
        if (usuarioRepository.findByEmailIgnoreCase(emailNorm).isPresent()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Ese email ya tiene una cuenta.");
        }
        registroRepository.findByEmail(emailNorm).ifPresent(registroRepository::delete);

        Usuario usuario = new Usuario();
        usuario.setName(nombre);
        usuario.setEmail(emailNorm);
        usuario.setRol(parsearRol(rol));
        usuario.setTokenVersion(0);
        usuario.setActivo(true);
        usuario.setCreadoEn(LocalDateTime.now());
        String temporal = asignarPasswordTemporal(usuario);
        usuarioRepository.save(usuario);

        emailService.enviar(emailNorm, "AQUA: se creó tu cuenta",
                "Hola " + nombre + ",\n\nEl administrador te creó una cuenta en el sistema del consultorio AQUA.\n\n"
                        + "Email: " + emailNorm + "\nContraseña temporal: " + temporal + "\n\n"
                        + "Al iniciar sesión vas a tener que elegir una contraseña nueva.");
        return DTOConverter.convertirUsuarioAdminADTO(usuario);
    }

    @Transactional
    public UsuarioAdminDTO editar(Long id, String name, String email, String rol) {
        Usuario usuario = buscar(id);
        if (name != null) {
            usuario.setName(validarNombre(name));
        }
        if (email != null) {
            String emailNorm = validarEmail(email);
            usuarioRepository.findByEmailIgnoreCase(emailNorm)
                    .filter(otro -> !otro.getId().equals(id))
                    .ifPresent(otro -> {
                        throw new ErrorNegocio(HttpStatus.CONFLICT, "Ese email ya lo usa otra cuenta.");
                    });
            usuario.setEmail(emailNorm);
        }
        if (rol != null) {
            Rol nuevo = parsearRol(rol);
            if (usuario.getRolEfectivo() == Rol.ADMIN && nuevo != Rol.ADMIN) {
                if (esUnoMismo(id)) {
                    throw new ErrorNegocio(HttpStatus.CONFLICT, "No podés quitarte el rol de administrador.");
                }
                verificarQueQuedeOtroAdmin(usuario);
            }
            if (nuevo != usuario.getRolEfectivo()) {
                usuario.setRol(nuevo);
                // Se cierran sus sesiones para que al volver a entrar vaya a la vista de su nuevo rol
                usuario.setTokenVersion(usuario.getTokenVersionEfectiva() + 1);
            }
        }
        usuarioRepository.save(usuario);
        return DTOConverter.convertirUsuarioAdminADTO(usuario);
    }

    /** Baja lógica: no se borra nada, pero no puede loguearse y sus tokens dejan de servir. */
    @Transactional
    public UsuarioAdminDTO baja(Long id) {
        Usuario usuario = buscar(id);
        if (esUnoMismo(id)) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "No podés darte de baja a vos mismo.");
        }
        if (!usuario.isActivoEfectivo()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "El usuario ya está dado de baja.");
        }
        if (usuario.getRolEfectivo() == Rol.ADMIN) {
            verificarQueQuedeOtroAdmin(usuario);
        }
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
        sesionService.cerrarSesion(id);
        return DTOConverter.convertirUsuarioAdminADTO(usuario);
    }

    @Transactional
    public UsuarioAdminDTO reactivar(Long id) {
        Usuario usuario = buscar(id);
        if (usuario.isActivoEfectivo()) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "El usuario ya está activo.");
        }
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
        return DTOConverter.convertirUsuarioAdminADTO(usuario);
    }

    /** Genera una contraseña temporal, la manda por mail y cierra todas sus sesiones. */
    @Transactional
    public UsuarioAdminDTO resetearPassword(Long id) {
        Usuario usuario = buscar(id);
        String temporal = asignarPasswordTemporal(usuario);
        usuarioRepository.save(usuario);
        sesionService.cerrarSesion(id);
        emailService.enviar(usuario.getEmail(), "AQUA: tu contraseña fue reseteada",
                "Hola " + usuario.getName() + ",\n\nEl administrador reseteó tu contraseña del sistema del "
                        + "consultorio AQUA.\n\nContraseña temporal: " + temporal + "\n\n"
                        + "Al iniciar sesión vas a tener que elegir una contraseña nueva.");
        return DTOConverter.convertirUsuarioAdminADTO(usuario);
    }

    private String asignarPasswordTemporal(Usuario usuario) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            sb.append(CARACTERES_TEMPORAL.charAt(random.nextInt(CARACTERES_TEMPORAL.length())));
        }
        usuario.setPassword(passwordEncoder.encode(sb.toString()));
        usuario.setDebeCambiarPassword(true);
        return sb.toString();
    }

    /** El usuario deja de ser admin activo: tiene que quedar al menos otro. */
    private void verificarQueQuedeOtroAdmin(Usuario usuario) {
        long activos = usuarioRepository.contarAdminsActivos();
        long resta = usuario.isActivoEfectivo() ? 1 : 0;
        if (activos - resta < 1) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Tiene que quedar al menos un administrador activo.");
        }
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "El usuario no existe."));
    }

    private static boolean esUnoMismo(Long id) {
        return id.equals(SecurityUtils.getUsuarioIdActual());
    }

    private static boolean contiene(String valor, String texto) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(texto);
    }

    private static String validarNombre(String name) {
        String nombre = name == null ? "" : name.trim();
        if (nombre.isEmpty() || nombre.length() > 100) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El nombre es obligatorio (máximo 100 caracteres).");
        }
        return nombre;
    }

    private static String validarEmail(String email) {
        String emailNorm = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(emailNorm).matches()) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El email no tiene un formato válido.");
        }
        return emailNorm;
    }

    private static Rol parsearRol(String rol) {
        if (rol == null || rol.isBlank()) {
            return Rol.USER;
        }
        try {
            return Rol.valueOf(rol.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Rol inválido: usar ADMIN o USER.");
        }
    }
}
