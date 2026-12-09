package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.FichaOrtodonciaDTO;
import com.consultorio.odontologia.service.FichaOrtodonciaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Ficha de ortodoncia de un paciente (una por paciente). */
@RestController
@RequestMapping("/api/ortodoncia")
public class FichaOrtodonciaController {

    @Autowired
    private FichaOrtodonciaService fichaService;

    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<FichaOrtodonciaDTO> obtener(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(fichaService.obtener(pacienteId));
    }

    @PutMapping("/paciente/{pacienteId}")
    public ResponseEntity<FichaOrtodonciaDTO> guardar(@PathVariable Long pacienteId,
                                                      @RequestBody FichaOrtodonciaDTO datos) {
        return ResponseEntity.ok(fichaService.guardar(pacienteId, datos));
    }
}
