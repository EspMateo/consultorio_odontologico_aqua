package com.consultorio.odontologia.dto.admin;

public record ActividadUsuarioDTO(
        Long usuarioId,
        String name,
        String email,
        String rol,
        String estado,
        long pacientes,
        long citas,
        long historias,
        String ultimoLogin) {
}
