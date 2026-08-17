package com.consultorio.odontologia.dto;

import com.consultorio.odontologia.entity.Odontograma;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OdontogramaDTO {

    private Long id;
    private Long pacienteId;
    private String pacienteNombre;
    private String tipoDenticion;
    private Map<String, Object> datosDientes;
    private String observaciones;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime fechaCreacion;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime fechaModificacion;

    // Constructors
    public OdontogramaDTO() {}

    public OdontogramaDTO(Long pacienteId, String tipoDenticion, Map<String, Object> datosDientes, String observaciones) {
        this.pacienteId = pacienteId;
        this.tipoDenticion = tipoDenticion;
        this.datosDientes = datosDientes;
        this.observaciones = observaciones;
    }

    public OdontogramaDTO(Odontograma odontograma) {
        this.id = odontograma.getId();
        this.pacienteId = odontograma.getPaciente().getId();
        this.pacienteNombre = odontograma.getPaciente().getName() + " " + odontograma.getPaciente().getLastname();
        this.tipoDenticion = odontograma.getTipoDenticion();
        this.observaciones = odontograma.getObservaciones();
        this.fechaCreacion = odontograma.getFechaCreacion();
        this.fechaModificacion = odontograma.getFechaModificacion();

        // Parsear datosDientes desde JSON string
        if (odontograma.getDatosDientes() != null) {
            try {
                ObjectMapper objectMapper = new ObjectMapper();
                this.datosDientes = objectMapper.readValue(odontograma.getDatosDientes(), Map.class);
            } catch (JsonProcessingException e) {
                // Si hay error al parsear, mantener como null
                this.datosDientes = null;
            }
        }
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(Long pacienteId) {
        this.pacienteId = pacienteId;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = pacienteNombre;
    }

    public String getTipoDenticion() {
        return tipoDenticion;
    }

    public void setTipoDenticion(String tipoDenticion) {
        this.tipoDenticion = tipoDenticion;
    }

    public Map<String, Object> getDatosDientes() {
        return datosDientes;
    }

    public void setDatosDientes(Map<String, Object> datosDientes) {
        this.datosDientes = datosDientes;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    public void setFechaModificacion(LocalDateTime fechaModificacion) {
        this.fechaModificacion = fechaModificacion;
    }
}
