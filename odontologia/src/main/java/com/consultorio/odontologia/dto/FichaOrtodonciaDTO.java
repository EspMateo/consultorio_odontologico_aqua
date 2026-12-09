package com.consultorio.odontologia.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Ficha de ortodoncia del paciente; sin id si todavía no se guardó. */
@Data
@NoArgsConstructor
public class FichaOrtodonciaDTO {
    private Long id;
    private Long pacienteId;
    private String preparacion;
    private String tipoBrackets;
    private String arcos;
    private String alineacionArco;
    private String alineacionObservaciones;
    private String cierreEspaciosArco;
    private String asentamientoArco;
    private String contenciones;
    private LocalDateTime fechaActualizacion;
    private String guardadoPor;
}
