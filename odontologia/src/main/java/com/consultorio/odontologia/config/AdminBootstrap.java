package com.consultorio.odontologia.config;

import com.consultorio.odontologia.entity.Rol;
import com.consultorio.odontologia.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, si ya existe un usuario con el mail de administrador
 * (app.admin-email), se asegura de que tenga rol ADMIN.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UsuarioRepository usuarioRepository;

    @Value("${app.admin-email}")
    private String adminEmail;

    public AdminBootstrap(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    // Sin admin configurado nadie puede aprobar cuentas, y un valor por defecto
    // le daría el rol ADMIN a quien sea dueño de esa casilla: mejor no arrancar.
    @PostConstruct
    void validarConfiguracion() {
        if (adminEmail == null || adminEmail.isBlank()) {
            throw new IllegalStateException(
                "Falta configurar la variable de entorno ADMIN_EMAIL con el mail del administrador.");
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        usuarioRepository.findByEmailIgnoreCase(adminEmail.trim()).ifPresent(usuario -> {
            if (usuario.getRol() != Rol.ADMIN) {
                usuario.setRol(Rol.ADMIN);
                usuarioRepository.save(usuario);
                log.info("Usuario {} marcado como ADMIN", usuario.getEmail());
            }
        });
    }
}
