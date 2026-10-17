package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.Periodontograma;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PeriodontogramaRepository extends JpaRepository<Periodontograma, Long> {
    
    // Buscar todos los periodontogramas de un paciente
    List<Periodontograma> findByPacienteIdOrderByFechaModificacionDesc(Long pacienteId);
    
    // Buscar periodontograma por paciente y fecha específica
    Optional<Periodontograma> findByPacienteIdAndFechaRegistro(Long pacienteId, String fechaRegistro);
    
    // Buscar el periodontograma más reciente de un paciente (por fecha de modificación)
    // Devuelve el primero aunque haya varios (con Optional + varias filas la consulta fallaba)
    default Optional<Periodontograma> findMostRecentByPacienteId(Long pacienteId) {
        return findVigentes(pacienteId, PageRequest.of(0, 1)).stream().findFirst();
    }

    @Query("SELECT p FROM Periodontograma p WHERE p.paciente.id = :pacienteId ORDER BY COALESCE(p.fechaModificacion, p.fechaCreacion) DESC, p.id DESC")
    List<Periodontograma> findVigentes(@Param("pacienteId") Long pacienteId, Pageable pageable);
    
    // Verificar si existe un periodontograma para un paciente en una fecha específica
    boolean existsByPacienteIdAndFechaRegistro(Long pacienteId, String fechaRegistro);
    
    // Obtener fechas disponibles para un paciente
    @Query("SELECT p.fechaRegistro FROM Periodontograma p WHERE p.paciente.id = :pacienteId ORDER BY COALESCE(p.fechaModificacion, p.fechaCreacion) DESC")
    List<String> findFechasByPacienteId(@Param("pacienteId") Long pacienteId);
} 