package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.service.ErrorNegocio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Convierte los errores de validación (@Valid) en una respuesta 400 legible,
 * con el detalle de qué campo falló y por qué, en vez del error genérico
 * que devolvería Spring por defecto.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errores.put(error.getField(), error.getDefaultMessage())
        );

        // El frontend muestra el campo "error": se incluye el primer motivo para
        // que la persona sepa qué corregir (p. ej. un texto demasiado largo)
        String primerMotivo = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse(null);

        Map<String, Object> body = new HashMap<>();
        body.put("error", primerMotivo == null ? "Datos inválidos" : "Datos inválidos: " + primerMotivo);
        body.put("detalles", errores);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // Errores de reglas de negocio: el mensaje se muestra tal cual en el frontend
    @ExceptionHandler(ErrorNegocio.class)
    public ResponseEntity<String> handleErrorNegocio(ErrorNegocio ex) {
        return ResponseEntity.status(ex.getStatus()).body(ex.getMessage());
    }
}
