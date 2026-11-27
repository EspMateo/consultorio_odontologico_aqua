package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.HorarioAtencion;
import com.consultorio.odontologia.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.DayOfWeek;
import java.util.List;

public interface HorarioAtencionRepository extends JpaRepository<HorarioAtencion, Long> {
    List<HorarioAtencion> findByUsuarioId(Long usuarioId);

    List<HorarioAtencion> findByUsuarioIdAndDiaSemana(Long usuarioId, DayOfWeek diaSemana);

    @Query("SELECT u FROM Usuario u WHERE EXISTS (SELECT 1 FROM HorarioAtencion h WHERE h.usuario = u) ORDER BY u.name")
    List<Usuario> findDoctoresConHorario();
}
