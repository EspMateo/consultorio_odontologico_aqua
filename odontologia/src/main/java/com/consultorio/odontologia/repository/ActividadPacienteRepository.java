package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.ActividadPaciente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ActividadPacienteRepository extends JpaRepository<ActividadPaciente, Long> {
    List<ActividadPaciente> findByPacienteId(Long pacienteId);

    boolean existsByPacienteIdAndFechaAndArea(Long pacienteId, LocalDate fecha, String area);
}
