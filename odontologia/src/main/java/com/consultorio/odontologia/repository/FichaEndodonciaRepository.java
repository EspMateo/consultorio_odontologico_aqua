package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.FichaEndodoncia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FichaEndodonciaRepository extends JpaRepository<FichaEndodoncia, Long> {

    List<FichaEndodoncia> findByPacienteIdOrderByFechaCreacionDesc(Long pacienteId);
}
