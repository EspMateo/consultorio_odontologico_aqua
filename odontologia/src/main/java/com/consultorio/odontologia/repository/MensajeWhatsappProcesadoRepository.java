package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.MensajeWhatsappProcesado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface MensajeWhatsappProcesadoRepository extends JpaRepository<MensajeWhatsappProcesado, Long> {
    boolean existsByWamid(String wamid);

    @Modifying
    @Transactional
    @Query("DELETE FROM MensajeWhatsappProcesado m WHERE m.recibido < :limite")
    int borrarAnterioresA(LocalDateTime limite);
}
