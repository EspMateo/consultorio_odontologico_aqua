package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.HorarioAtencionDTO;
import com.consultorio.odontologia.service.DisponibilidadService;
import com.consultorio.odontologia.service.HorarioAtencionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/horarios")
public class HorarioAtencionController {

    @Autowired
    private HorarioAtencionService horarioService;

    @Autowired
    private DisponibilidadService disponibilidadService;

    // Sin usuarioId devuelve los del usuario autenticado
    @GetMapping
    public ResponseEntity<List<HorarioAtencionDTO>> listar(@RequestParam(required = false) Long usuarioId) {
        return ResponseEntity.ok(horarioService.listar(usuarioId));
    }

    @PostMapping
    public ResponseEntity<HorarioAtencionDTO> crear(@Valid @RequestBody HorarioAtencionDTO dto) {
        return ResponseEntity.ok(horarioService.crear(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HorarioAtencionDTO> actualizar(@PathVariable Long id, @Valid @RequestBody HorarioAtencionDTO dto) {
        return ResponseEntity.ok(horarioService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        horarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    // Doctores que tienen horarios cargados (los que ofrece el bot de WhatsApp)
    @GetMapping("/doctores")
    public ResponseEntity<List<Map<String, Object>>> doctores() {
        List<Map<String, Object>> doctores = disponibilidadService.doctoresConAgenda().stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "name", u.getName()))
                .toList();
        return ResponseEntity.ok(doctores);
    }
}
