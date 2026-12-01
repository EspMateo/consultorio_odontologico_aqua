package com.consultorio.odontologia.dto.admin;

public record PacienteSupervisionDTO(
        Long id,
        Long ci,
        String nombre,
        String apellido,
        String email,
        Integer telefono,
        String whatsapp,
        Integer edad) {
}
