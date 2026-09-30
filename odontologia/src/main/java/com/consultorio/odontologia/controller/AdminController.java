package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.service.RegistroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Aprobación de cuentas nuevas. Solo accesible con rol ADMIN (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private RegistroService registroService;

    @GetMapping("/registros")
    public List<Map<String, Object>> listarSolicitudes() {
        return registroService.listarParaAprobar().stream()
                .map(r -> Map.<String, Object>of(
                        "id", r.getId(),
                        "name", r.getName(),
                        "email", r.getEmail(),
                        "creado", r.getCreado().toString()))
                .toList();
    }

    @PostMapping("/registros/{id}/aprobar")
    public ResponseEntity<?> aprobar(@PathVariable Long id) {
        registroService.aprobar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/registros/{id}/rechazar")
    public ResponseEntity<?> rechazar(@PathVariable Long id) {
        registroService.rechazar(id);
        return ResponseEntity.noContent().build();
    }
}
