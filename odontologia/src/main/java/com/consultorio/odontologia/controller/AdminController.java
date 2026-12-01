package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.admin.UsuarioAdminDTO;
import com.consultorio.odontologia.service.AdminUsuarioService;
import com.consultorio.odontologia.service.RegistroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Gestión de cuentas. Solo accesible con rol ADMIN (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private RegistroService registroService;

    @Autowired
    private AdminUsuarioService adminUsuarioService;

    // ---------- Usuarios ----------

    /** estado: PENDIENTE, ACTIVO, INACTIVO (vacío = todos); q: busca en nombre o email */
    @GetMapping("/usuarios")
    public List<UsuarioAdminDTO> listar(@RequestParam(required = false) String estado,
                                        @RequestParam(required = false) String q) {
        return adminUsuarioService.listar(estado, q);
    }

    @GetMapping("/usuarios/{id}")
    public UsuarioAdminDTO detalle(@PathVariable Long id) {
        return adminUsuarioService.detalle(id);
    }

    /** Alta manual: { name, email, rol }. La contraseña temporal le llega por mail. */
    @PostMapping("/usuarios")
    public ResponseEntity<UsuarioAdminDTO> alta(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminUsuarioService.alta(body.get("name"), body.get("email"), body.get("rol")));
    }

    /** Edición de datos de cuenta: { name?, email?, rol? } */
    @PutMapping("/usuarios/{id}")
    public UsuarioAdminDTO editar(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return adminUsuarioService.editar(id, body.get("name"), body.get("email"), body.get("rol"));
    }

    @PostMapping("/usuarios/{id}/baja")
    public UsuarioAdminDTO baja(@PathVariable Long id) {
        return adminUsuarioService.baja(id);
    }

    @PostMapping("/usuarios/{id}/reactivar")
    public UsuarioAdminDTO reactivar(@PathVariable Long id) {
        return adminUsuarioService.reactivar(id);
    }

    @PostMapping("/usuarios/{id}/resetear-password")
    public UsuarioAdminDTO resetearPassword(@PathVariable Long id) {
        return adminUsuarioService.resetearPassword(id);
    }

    // ---------- Registros pendientes (flujo de RegistroService) ----------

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
