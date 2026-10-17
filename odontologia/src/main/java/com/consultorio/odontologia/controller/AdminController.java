package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.entity.RegistroAuditoria;
import com.consultorio.odontologia.repository.RegistroAuditoriaRepository;
import com.consultorio.odontologia.service.RegistroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Aprobación de cuentas nuevas y consulta del registro de auditoría.
 * Solo accesible con rol ADMIN (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final int REGISTROS_POR_PAGINA = 50;

    @Autowired
    private RegistroService registroService;

    @Autowired
    private RegistroAuditoriaRepository auditoriaRepository;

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

    /**
     * Registro de accesos a datos clínicos, del más nuevo al más viejo, de a 50.
     * Filtros opcionales: ?pacienteId=5, ?usuarioId=2, ?pagina=0
     */
    @GetMapping("/auditoria")
    public Map<String, Object> auditoria(@RequestParam(required = false) Long pacienteId,
                                         @RequestParam(required = false) Long usuarioId,
                                         @RequestParam(defaultValue = "0") int pagina) {
        Pageable pageable = PageRequest.of(Math.max(pagina, 0), REGISTROS_POR_PAGINA);
        Page<RegistroAuditoria> resultado;
        if (pacienteId != null && usuarioId != null) {
            resultado = auditoriaRepository.findByPacienteIdAndUsuarioIdOrderByFechaDesc(pacienteId, usuarioId, pageable);
        } else if (pacienteId != null) {
            resultado = auditoriaRepository.findByPacienteIdOrderByFechaDesc(pacienteId, pageable);
        } else if (usuarioId != null) {
            resultado = auditoriaRepository.findByUsuarioIdOrderByFechaDesc(usuarioId, pageable);
        } else {
            resultado = auditoriaRepository.findAllByOrderByFechaDesc(pageable);
        }
        return Map.of(
                "registros", resultado.getContent(),
                "pagina", resultado.getNumber(),
                "totalPaginas", resultado.getTotalPages(),
                "total", resultado.getTotalElements());
    }
}
