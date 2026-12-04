package com.consultorio.odontologia.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Datos de un anexo sin el contenido del archivo. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnexoPacienteDTO {
    private Long id;
    private Long pacienteId;
    private String nombreArchivo;
    private String tipoContenido;
    private Long tamanioBytes;
    private String descripcion;
    private LocalDateTime fechaSubida;
    private String subidoPor;
}
