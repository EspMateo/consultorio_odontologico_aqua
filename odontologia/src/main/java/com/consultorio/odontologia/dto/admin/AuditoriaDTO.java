package com.consultorio.odontologia.dto.admin;

public record AuditoriaDTO(
        Long id,
        Long adminId,
        String adminEmail,
        String fechaHora,
        String tipoDato,
        Long recursoId) {
}
