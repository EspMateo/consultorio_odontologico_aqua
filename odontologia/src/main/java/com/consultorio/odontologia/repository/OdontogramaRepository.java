package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.Odontograma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OdontogramaRepository extends JpaRepository<Odontograma, Long> {

    // Buscar todos los odontogramas de un paciente ordenados por fecha de creación (más reciente primero)
    List<Odontograma> findByPacienteIdOrderByFechaCreacionDesc(Long pacienteId);

    // Buscar el odontograma vigente de un paciente (por fecha de modificación, o creación si nunca se modificó)
    @Query("SELECT o FROM Odontograma o WHERE o.paciente.id = :pacienteId ORDER BY COALESCE(o.fechaModificacion, o.fechaCreacion) DESC")
    Optional<Odontograma> findMostRecentByPacienteId(@Param("pacienteId") Long pacienteId);

    // Buscar odontogramas por tipo de dentición
    List<Odontograma> findByPacienteIdAndTipoDenticion(Long pacienteId, String tipoDenticion);

    // Contar odontogramas de un paciente
    long countByPacienteId(Long pacienteId);
}
