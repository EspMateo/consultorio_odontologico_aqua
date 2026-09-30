package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.usuarioId = :usuarioId")
    void borrarDeUsuario(Long usuarioId);

    @Modifying
    @Query("DELETE FROM RefreshToken t WHERE t.expira < :ahora")
    int borrarVencidos(LocalDateTime ahora);
}
