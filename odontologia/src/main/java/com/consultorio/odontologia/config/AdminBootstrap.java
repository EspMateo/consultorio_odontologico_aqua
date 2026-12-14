package com.consultorio.odontologia.config;

import com.consultorio.odontologia.entity.Rol;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.service.AdminUsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, cada mail de administrador (app.admin-email, varios separados por coma)
 * queda con una cuenta ADMIN: si ya existe se le asegura el rol, y si no existe se crea
 * con una contraseña temporal que se manda por mail. El registro público es para los doctores.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UsuarioRepository usuarioRepository;
    private final AdminUsuarioService adminUsuarioService;

    @Value("${app.admin-email:}")
    private String adminEmail;

    public AdminBootstrap(UsuarioRepository usuarioRepository, AdminUsuarioService adminUsuarioService) {
        this.usuarioRepository = usuarioRepository;
        this.adminUsuarioService = adminUsuarioService;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String mail : adminEmail.split(",")) {
            if (mail.isBlank()) continue;
            String email = mail.trim();
            usuarioRepository.findByEmailIgnoreCase(email).ifPresentOrElse(usuario -> {
                if (usuario.getRol() != Rol.ADMIN) {
                    usuario.setRol(Rol.ADMIN);
                    usuarioRepository.save(usuario);
                    log.info("Usuario {} marcado como ADMIN", usuario.getEmail());
                }
            }, () -> crearAdmin(email));
        }
    }

    private void crearAdmin(String email) {
        try {
            adminUsuarioService.alta(email.substring(0, email.indexOf('@')), email, "ADMIN");
            log.info("Cuenta ADMIN creada para {} (contraseña temporal enviada por mail)", email);
        } catch (RuntimeException e) {
            // si falla el mail la alta se deshace y se reintenta en el próximo arranque
            log.error("No se pudo crear la cuenta ADMIN de {}: {}", email, e.getMessage());
        }
    }
}
