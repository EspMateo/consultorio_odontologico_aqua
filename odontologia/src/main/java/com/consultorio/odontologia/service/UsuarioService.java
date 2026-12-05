package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public Optional<Usuario> login(String email, String password) {
        Optional<Usuario> userOpt = usuarioRepository.findByEmailIgnoreCase(email == null ? "" : email.trim());
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        Usuario usuario = userOpt.get();
        String storedPassword = usuario.getPassword();

        if (storedPassword == null) {
            return Optional.empty();
        }

        // Las contraseñas hasheadas con BCrypt siempre empiezan con $2a$/$2b$/$2y$
        boolean isBcryptHash = storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$");

        if (isBcryptHash) {
            return passwordEncoder.matches(password, storedPassword)
                    ? Optional.of(usuario)
                    : Optional.empty();
        }

        // Migración transparente: si la contraseña todavía está en texto plano
        // (usuarios creados antes de este cambio) y coincide, se re-hashea y
        // se guarda en BCrypt para que a partir de ahora quede segura.
        if (storedPassword.equals(password)) {
            usuario.setPassword(passwordEncoder.encode(password));
            usuarioRepository.save(usuario);
            return Optional.of(usuario);
        }

        return Optional.empty();
    }

    /** Al loguearse: guarda la fecha del último login. */
    @org.springframework.transaction.annotation.Transactional
    public void registrarLogin(Usuario usuario) {
        usuario.setUltimoLogin(java.time.LocalDateTime.now());
        usuarioRepository.save(usuario);
    }

    /**
     * Cambio de contraseña del usuario logueado (obligatorio después de un alta
     * manual o un reseteo). Cierra el resto de sus sesiones.
     */
    @org.springframework.transaction.annotation.Transactional
    public Usuario cambiarPassword(Long usuarioId, String actual, String nueva) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ErrorNegocio(org.springframework.http.HttpStatus.UNAUTHORIZED, "Sesión vencida"));
        if (actual == null || !passwordEncoder.matches(actual, usuario.getPassword())) {
            throw new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta.");
        }
        if (nueva == null || nueva.length() < 8) {
            throw new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "La contraseña nueva debe tener al menos 8 caracteres.");
        }
        if (passwordEncoder.matches(nueva, usuario.getPassword())) {
            throw new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "La contraseña nueva tiene que ser distinta de la actual.");
        }
        usuario.setPassword(passwordEncoder.encode(nueva));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
        return usuario;
    }

    /** El usuario logueado cambia su nombre visible desde "Mi perfil". */
    @org.springframework.transaction.annotation.Transactional
    public Usuario actualizarNombre(Long usuarioId, String nombre) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ErrorNegocio(org.springframework.http.HttpStatus.UNAUTHORIZED, "Sesión vencida"));
        String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            throw new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST, "El nombre es obligatorio.");
        }
        if (limpio.length() > 100) {
            throw new ErrorNegocio(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "El nombre no puede tener más de 100 caracteres.");
        }
        usuario.setName(limpio);
        return usuarioRepository.save(usuario);
    }

    public Optional<Usuario> findById(Long id) {
        return usuarioRepository.findById(id);
    }
}
