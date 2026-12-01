package com.consultorio.odontologia.dto.admin;

public record HistoriaResumenDTO(
        Long id,
        Long pacienteId,
        String pacienteNombre,
        Long citaId,
        String citaFecha,
        Long usuarioId,
        String usuarioNombre,
        String motivoConsulta,
        String fechaCreacion) {
}
