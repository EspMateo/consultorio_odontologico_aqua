package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.RecuperacionPassword;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RecuperacionPasswordRepository extends JpaRepository<RecuperacionPassword, Long> {
    Optional<RecuperacionPassword> findByUsuarioId(Long usuarioId);

    @Modifying
    @Query("DELETE FROM RecuperacionPassword r WHERE r.codigoExpira < :ahora")
    int borrarVencidas(LocalDateTime ahora);
}
