package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.ConversacionWhatsapp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConversacionWhatsappRepository extends JpaRepository<ConversacionWhatsapp, Long> {
    Optional<ConversacionWhatsapp> findByTelefono(String telefono);
}
