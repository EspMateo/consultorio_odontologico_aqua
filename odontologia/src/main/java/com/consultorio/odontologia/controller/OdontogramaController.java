package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.OdontogramaDTO;
import com.consultorio.odontologia.service.OdontogramaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/odontogramas")
public class OdontogramaController {

    @Autowired
    private OdontogramaService odontogramaService;

    /**
     * Guardar el odontograma de un paciente (crea uno nuevo o actualiza el vigente)
     */
    @PostMapping
    public ResponseEntity<?> guardarOdontograma(@RequestBody OdontogramaDTO dto) {
        try {
            OdontogramaDTO guardado = odontogramaService.guardarOdontograma(dto);
            return ResponseEntity.ok(guardado);
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.badRequest().body("Error al guardar odontograma: " + Errores.mensajeSeguro(e));
        }
    }

    /**
     * Obtener todos los odontogramas de un paciente
     */
    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<OdontogramaDTO>> obtenerOdontogramasPaciente(@PathVariable Long pacienteId) {
        try {
            List<OdontogramaDTO> odontogramas = odontogramaService.obtenerOdontogramasPaciente(pacienteId);
            return ResponseEntity.ok(odontogramas);
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Obtener un odontograma específico por ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerOdontograma(@PathVariable Long id) {
        try {
            OdontogramaDTO odontograma = odontogramaService.obtenerOdontogramaPorId(id);
            return ResponseEntity.ok(odontograma);
        } catch (RuntimeException e) {
            Errores.registrar(e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Obtener el odontograma vigente de un paciente
     */
    @GetMapping("/paciente/{pacienteId}/reciente")
    public ResponseEntity<?> obtenerOdontogramaMasReciente(@PathVariable Long pacienteId) {
        try {
            Optional<OdontogramaDTO> odontograma = odontogramaService.obtenerOdontogramaMasReciente(pacienteId);
            if (odontograma.isPresent()) {
                return ResponseEntity.ok(odontograma.get());
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Actualizar un odontograma existente por ID
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarOdontograma(@PathVariable Long id, @RequestBody OdontogramaDTO dto) {
        try {
            OdontogramaDTO odontograma = odontogramaService.actualizarOdontograma(id, dto);
            return ResponseEntity.ok(odontograma);
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.badRequest().body("Error al actualizar odontograma: " + Errores.mensajeSeguro(e));
        }
    }

    /**
     * Eliminar un odontograma
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarOdontograma(@PathVariable Long id) {
        try {
            odontogramaService.eliminarOdontograma(id);
            return ResponseEntity.ok("Odontograma eliminado exitosamente");
        } catch (RuntimeException e) {
            Errores.registrar(e);
            return ResponseEntity.badRequest().body("Error al eliminar odontograma: " + Errores.mensajeSeguro(e));
        }
    }

    /**
     * Contar odontogramas de un paciente
     */
    @GetMapping("/paciente/{pacienteId}/contar")
    public ResponseEntity<?> contarOdontogramasPaciente(@PathVariable Long pacienteId) {
        try {
            long cantidad = odontogramaService.contarOdontogramasPaciente(pacienteId);
            return ResponseEntity.ok(Map.of("cantidad", cantidad));
        } catch (Exception e) {
            Errores.registrar(e);
            return ResponseEntity.internalServerError().body("Error al contar odontogramas");
        }
    }
}
