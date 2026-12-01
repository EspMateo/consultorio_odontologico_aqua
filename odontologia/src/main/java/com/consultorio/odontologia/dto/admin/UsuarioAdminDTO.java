package com.consultorio.odontologia.dto.admin;

/**
 * Fila de la gestión de usuarios del ADMIN. tipo = USUARIO (cuenta creada) o
 * REGISTRO (solicitud con mail validado, esperando aprobación: estado PENDIENTE).
 */
public record UsuarioAdminDTO(
        Long id,
        String tipo,
        String name,
        String email,
        String rol,
        String estado,
        String fechaAlta,
        String ultimoLogin,
        boolean debeCambiarPassword) {
}
