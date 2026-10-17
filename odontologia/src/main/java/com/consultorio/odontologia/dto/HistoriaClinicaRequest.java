package com.consultorio.odontologia.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Datos que el cliente puede mandar al crear o modificar una historia clínica.
 *
 * Antes se recibía la entidad HistoriaClinica completa, así que el cliente podía
 * mandar también "id" (y pisar otra historia al "crear"), "usuario" o las fechas.
 * Este DTO solo tiene los campos clínicos: id, doctor y fechas los pone el backend,
 * y cualquier otro campo del JSON se ignora.
 *
 * Los textos se limitan a 255 caracteres, que es el largo de esas columnas en la base.
 */
@Getter
@Setter
public class HistoriaClinicaRequest {

    private static final String MAX_255 = "no puede tener más de 255 caracteres";

    /** El frontend manda el paciente como { "paciente": { "id": 5 } }. */
    @Getter
    @Setter
    public static class PacienteRef {
        @NotNull(message = "El paciente es requerido")
        private Long id;
    }

    @Valid
    @NotNull(message = "El paciente es requerido")
    private PacienteRef paciente;

    @Size(max = 255, message = "El motivo de consulta " + MAX_255)
    private String motivoConsulta;
    @Size(max = 255, message = "El cepillado dental " + MAX_255)
    private String cepilladoDental;
    @Size(max = 255, message = "El cepillado de encías " + MAX_255)
    private String cepilladoEncias;
    @Size(max = 255, message = "El cepillado lingual " + MAX_255)
    private String cepilladoLingual;
    @Size(max = 255, message = "Las observaciones higiénicas " + MAX_255)
    private String observacionesHigienicas;

    private Boolean usaHiloDental;
    private Boolean higieneProtesica;
    private Boolean fumador;
    private Boolean consumeCafe;
    private Boolean consumeTe;
    private Boolean consumeMate;
    private Boolean consumeAlcohol;
    private Boolean consumeDrogas;

    @Size(max = 255, message = "Las enfermedades actuales " + MAX_255)
    private String enfermedadesActuales;
    @Size(max = 255, message = "Los medicamentos " + MAX_255)
    private String medicamentos;
    @Size(max = 255, message = "Las alergias " + MAX_255)
    private String alergias;
    @Size(max = 255, message = "La posología " + MAX_255)
    private String posologia;
    @Size(max = 255, message = "Los antecedentes familiares " + MAX_255)
    private String antecedentesFamiliares;

    private Boolean enTratamiento;
    private Boolean tomaBifosfonatos;

    @Size(max = 255, message = "La apreciación general " + MAX_255)
    private String apreciacionGeneral;
    @Size(max = 255, message = "El detalle de apreciación general " + MAX_255)
    private String apreciacionGeneralDetalle;
    @Size(max = 255, message = "El examen regional " + MAX_255)
    private String examenRegional;
    @Size(max = 255, message = "El detalle del examen regional " + MAX_255)
    private String examenRegionalDetalle;
    @Size(max = 255, message = "Los detalles del examen regional " + MAX_255)
    private String examenRegionalDetalles;
    @Size(max = 255, message = "El examen local " + MAX_255)
    private String examenLocal;
    @Size(max = 255, message = "El detalle del examen local " + MAX_255)
    private String examenLocalDetalle;
    @Size(max = 255, message = "Los detalles del continente " + MAX_255)
    private String continenteDetalles;
}
