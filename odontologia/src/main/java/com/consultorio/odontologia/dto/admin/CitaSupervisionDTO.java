package com.consultorio.odontologia.dto.admin;

/** estado: PROXIMA (hoy o después) o PASADA. Las citas canceladas se borran, no quedan registradas. */
public record CitaSupervisionDTO(
        Long id,
        String fecha,
        String hora,
        String motivo,
        String origen,
        String estado,
        Long pacienteId,
        String pacienteNombre,
        Long usuarioId,
        String usuarioNombre,
        Boolean recordatorioEnviado,
        Long historiaId) {
}
