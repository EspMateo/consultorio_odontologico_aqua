package com.consultorio.odontologia.dto;

/**
 * Una consulta del paciente para elegir en la historia clínica.
 * citaId es null en historias viejas sin cita; historiaId es null si la cita
 * todavía no tiene historia cargada.
 */
public record ConsultaHistoriaDTO(Long citaId, String fecha, String hora, String motivo, Long historiaId) {
}
