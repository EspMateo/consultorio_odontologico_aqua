package com.consultorio.odontologia.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/** Ficha de endodoncia; las opciones múltiples van como listas de códigos. */
@Data
@NoArgsConstructor
public class FichaEndodonciaDTO {
    private Long id;
    private Long pacienteId;
    private Integer diente;
    private List<String> motivos;
    private String motivoOtro;
    private String dolorTipo;
    private String dolorZona;
    private String dolorProvocado;
    private String dolorEspontaneo;
    private List<String> sensibilidad;
    private List<String> tumefaccion;
    private List<String> examenClinico;
    private String examenClinicoOtro;
    private Boolean movilidad;
    private Integer movilidadGrado;
    private List<String> palpacionBolsa;
    private List<String> percusion;
    private String testFrio;
    private String testCalor;
    private List<String> testsPulpares;
    private List<String> camaraPulpar;
    private List<ItemRadiografico> radiograficoItems;
    private List<String> tejidosPerirradiculares;
    private String tejidosPerirradicularesOtro;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;
    private String cargadoPor;

    /** Un ítem del examen radiográfico con su descripción. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemRadiografico {
        private String nombre;
        private String descripcion;
    }
}
