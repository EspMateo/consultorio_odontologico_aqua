package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.Rol;
import com.consultorio.odontologia.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailIgnoreCase(String email);
    List<Usuario> findByRol(Rol rol);
}
