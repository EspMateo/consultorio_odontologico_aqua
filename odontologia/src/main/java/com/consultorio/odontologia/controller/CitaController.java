package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.CitaDTO;
import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.service.CitaService;
import com.consultorio.odontologia.service.DisponibilidadService;
import com.consultorio.odontologia.service.ErrorNegocio;
import com.consultorio.odontologia.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private DisponibilidadService disponibilidadService;

    @PostMapping
    public ResponseEntity<Cita> crearCita(@Valid @RequestBody CitaDTO citaDTO) {
        try {
            Cita cita = citaService.crearCita(citaDTO);
            return ResponseEntity.ok(cita);
        } catch (ErrorNegocio e) {
            throw e; // lo responde GlobalExceptionHandler con su mensaje
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<CitaDTO>> obtenerTodasLasCitas() {
        try {
            List<CitaDTO> citas = citaService.obtenerTodasLasCitas();
            return ResponseEntity.ok(citas);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/fecha/{fecha}")
    public ResponseEntity<List<CitaDTO>> obtenerCitasPorFecha(@PathVariable String fecha) {
        try {
            List<CitaDTO> citas = citaService.obtenerCitasPorFecha(fecha);
            return ResponseEntity.ok(citas);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // Turnos libres de un doctor en una fecha (yyyy-MM-dd), según sus horarios de atención
    @GetMapping("/disponibles")
    // usuarioId opcional: por defecto el usuario logueado. excluirCitaId: la cita que se edita.
    public ResponseEntity<List<String>> obtenerTurnosDisponibles(@RequestParam(required = false) Long usuarioId,
                                                                 @RequestParam LocalDate fecha,
                                                                 @RequestParam(required = false) Long excluirCitaId) {
        Long doctor = usuarioId != null ? usuarioId : SecurityUtils.getUsuarioIdActual();
        List<String> turnos = disponibilidadService.turnosLibres(doctor, fecha, 0, excluirCitaId).stream()
                .map(LocalTime::toString)
                .toList();
        return ResponseEntity.ok(turnos);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Cita> actualizarCita(@PathVariable Long id, @Valid @RequestBody CitaDTO citaDTO) {
        try {
            Cita cita = citaService.actualizarCita(id, citaDTO);
            return ResponseEntity.ok(cita);
        } catch (ErrorNegocio e) {
            throw e; // lo responde GlobalExceptionHandler con su mensaje
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> eliminarCita(@PathVariable Long id) {
        try {
            citaService.eliminarCita(id);
            return ResponseEntity.ok("Cita eliminada exitosamente");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
} 