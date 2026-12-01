package com.consultorio.odontologia.config;

import com.consultorio.odontologia.entity.Rol;
import com.consultorio.odontologia.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, si ya existe un usuario con el mail de administrador
 * (app.admin-email, varios separados por coma), se asegura de que tenga rol ADMIN.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UsuarioRepository usuarioRepository;

    @Value("${app.admin-email:}")
    private String adminEmail;

    public AdminBootstrap(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String mail : adminEmail.split(",")) {
            if (mail.isBlank()) continue;
            usuarioRepository.findByEmailIgnoreCase(mail.trim()).ifPresent(usuario -> {
                if (usuario.getRol() != Rol.ADMIN) {
                    usuario.setRol(Rol.ADMIN);
                    usuarioRepository.save(usuario);
                    log.info("Usuario {} marcado como ADMIN", usuario.getEmail());
                }
            });
        }
    }
}
