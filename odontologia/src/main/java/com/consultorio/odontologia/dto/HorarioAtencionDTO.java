package com.consultorio.odontologia.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class HorarioAtencionDTO {
    private Long id;

    // Doctor dueño del horario. Si no viene, se usa el usuario autenticado.
    private Long usuarioId;
    private String usuarioName;

    // MONDAY ... SUNDAY
    @NotBlank(message = "El día es obligatorio")
    private String diaSemana;

    // HH:mm
    @NotBlank(message = "La hora de inicio es obligatoria")
    private String horaInicio;

    @NotBlank(message = "La hora de fin es obligatoria")
    private String horaFin;

    @NotNull(message = "La duración del turno es obligatoria")
    @Min(value = 10, message = "El turno debe durar al menos 10 minutos")
    @Max(value = 240, message = "El turno no puede durar más de 240 minutos")
    private Integer duracionMinutos;
}
