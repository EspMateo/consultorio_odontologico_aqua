package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * "Mi perfil": datos de la cuenta del usuario logueado (USER o ADMIN).
 * El mail no se cambia acá (es el usuario de login); la contraseña va por /api/auth/cambiar-password.
 */
@RestController
@RequestMapping("/api/perfil")
public class PerfilController {

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping
    public ResponseEntity<?> obtener() {
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sesión vencida");
        }
        return usuarioService.findById(usuarioId)
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(aMapa(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sesión vencida"));
    }

    /** { name } */
    @PutMapping
    public ResponseEntity<?> actualizar(@RequestBody Map<String, String> body) {
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sesión vencida");
        }
        return ResponseEntity.ok(aMapa(usuarioService.actualizarNombre(usuarioId, body.get("name"))));
    }

    private Map<String, Object> aMapa(Usuario u) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("id", u.getId());
        datos.put("email", u.getEmail());
        datos.put("name", u.getName());
        datos.put("rol", u.getRolEfectivo().name());
        datos.put("creadoEn", u.getCreadoEn());
        datos.put("ultimoLogin", u.getUltimoLogin());
        return datos;
    }
}
