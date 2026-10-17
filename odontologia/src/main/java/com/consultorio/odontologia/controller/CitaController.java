package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.CitaDTO;
import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.service.CitaService;
import com.consultorio.odontologia.service.util.DTOConverter;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @PostMapping
    public ResponseEntity<CitaDTO> crearCita(@Valid @RequestBody CitaDTO citaDTO) {
        try {
            Cita cita = citaService.crearCita(citaDTO);
            // DTO y no la entidad: la entidad incluye al usuario completo
            return ResponseEntity.ok(DTOConverter.convertirCitaADTO(cita));
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<CitaDTO>> obtenerTodasLasCitas() {
        try {
            List<CitaDTO> citas = citaService.obtenerTodasLasCitas();
            return ResponseEntity.ok(citas);
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/fecha/{fecha}")
    public ResponseEntity<List<CitaDTO>> obtenerCitasPorFecha(@PathVariable String fecha) {
        try {
            List<CitaDTO> citas = citaService.obtenerCitasPorFecha(fecha);
            return ResponseEntity.ok(citas);
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<CitaDTO> actualizarCita(@PathVariable Long id, @Valid @RequestBody CitaDTO citaDTO) {
        try {
            Cita cita = citaService.actualizarCita(id, citaDTO);
            return ResponseEntity.ok(DTOConverter.convertirCitaADTO(cita));
        } catch (RuntimeException e) {
            Errores.registrar(e);
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> eliminarCita(@PathVariable Long id) {
        try {
            citaService.eliminarCita(id);
            return ResponseEntity.ok("Cita eliminada exitosamente");
        } catch (RuntimeException e) {
            Errores.registrar(e);
            return ResponseEntity.badRequest().body(Errores.mensajeSeguro(e));
        }
    }
} 