package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Paciente> {
    boolean existsByCI(Long CI);

    Optional<Paciente> findByCI(Long CI);

    Optional<Paciente> findFirstByWhatsapp(String whatsapp);
} 