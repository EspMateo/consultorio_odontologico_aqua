package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.RegistroPendiente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RegistroPendienteRepository extends JpaRepository<RegistroPendiente, Long> {
    Optional<RegistroPendiente> findByEmail(String email);

    List<RegistroPendiente> findByEmailVerificadoTrueOrderByCreadoAsc();

    @Modifying
    @Query("DELETE FROM RegistroPendiente r WHERE r.emailVerificado = false AND r.creado < :limite")
    int borrarNoVerificadosAnterioresA(LocalDateTime limite);
}
