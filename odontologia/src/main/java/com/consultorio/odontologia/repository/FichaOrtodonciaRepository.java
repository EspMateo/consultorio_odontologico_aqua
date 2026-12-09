package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.FichaOrtodoncia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FichaOrtodonciaRepository extends JpaRepository<FichaOrtodoncia, Long> {
    Optional<FichaOrtodoncia> findByPacienteId(Long pacienteId);
}
