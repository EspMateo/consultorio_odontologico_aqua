package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.FichaEndodonciaDTO;
import com.consultorio.odontologia.service.FichaEndodonciaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Fichas de endodoncia (por diente) de un paciente. */
@RestController
@RequestMapping("/api/endodoncia")
public class FichaEndodonciaController {

    @Autowired
    private FichaEndodonciaService fichaService;

    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<FichaEndodonciaDTO>> listar(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(fichaService.listar(pacienteId));
    }

    @PostMapping("/paciente/{pacienteId}")
    public ResponseEntity<FichaEndodonciaDTO> crear(@PathVariable Long pacienteId,
                                                    @RequestBody FichaEndodonciaDTO datos) {
        return ResponseEntity.ok(fichaService.crear(pacienteId, datos));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FichaEndodonciaDTO> actualizar(@PathVariable Long id,
                                                         @RequestBody FichaEndodonciaDTO datos) {
        return ResponseEntity.ok(fichaService.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        fichaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
