package com.consultorio.odontologia.service;

import org.springframework.http.HttpStatus;

/**
 * Error esperable de una regla de negocio, con el status HTTP y un mensaje
 * pensado para mostrarse tal cual al usuario. GlobalExceptionHandler lo
 * convierte en la respuesta.
 */
public class ErrorNegocio extends RuntimeException {

    private final HttpStatus status;

    public ErrorNegocio(HttpStatus status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
