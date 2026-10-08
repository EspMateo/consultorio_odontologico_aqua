package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.service.ErrorNegocio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manejo uniforme de excepciones en los controllers.
 *
 * - registrar(e): deja la excepción en el log del servidor (antes no quedaba
 *   ningún rastro, así que un error o un ataque en producción era invisible).
 * - mensajeSeguro(e): texto para devolverle al cliente. Solo se muestran los
 *   mensajes escritos a propósito en los servicios (validaciones, "no encontrado",
 *   etc.); cualquier otra excepción (SQL, Hibernate, Jackson, NullPointer...) se
 *   reemplaza por un mensaje genérico para no exponer detalles internos.
 */
public final class Errores {

    private static final Logger log = LoggerFactory.getLogger(Errores.class);

    static final String MENSAJE_GENERICO = "Ocurrió un error inesperado. Si sigue pasando, avisá al administrador.";

    private Errores() {
    }

    public static void registrar(Exception e) {
        if (esMensajeDeNegocio(e) && e.getCause() == null) {
            log.warn("Pedido rechazado: {}", e.getMessage());
        } else {
            log.error("Error al procesar el pedido", e);
        }
    }

    public static String mensajeSeguro(Exception e) {
        return esMensajeDeNegocio(e) && e.getMessage() != null ? e.getMessage() : MENSAJE_GENERICO;
    }

    // Excepciones que los servicios lanzan con un mensaje pensado para el usuario.
    // Se compara la clase exacta: las subclases (p. ej. NumberFormatException o las
    // excepciones de Spring/Hibernate) traen mensajes técnicos.
    private static boolean esMensajeDeNegocio(Exception e) {
        Class<?> clase = e.getClass();
        return e instanceof ErrorNegocio
                || clase == RuntimeException.class
                || clase == IllegalArgumentException.class
                || clase == IllegalStateException.class;
    }
}
