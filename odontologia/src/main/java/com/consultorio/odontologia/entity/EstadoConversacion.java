package com.consultorio.odontologia.entity;

/**
 * Paso en el que está cada conversación del bot de WhatsApp.
 */
public enum EstadoConversacion {
    MENU,
    ELIGIENDO_DOCTOR,
    ELIGIENDO_FECHA,
    ELIGIENDO_HORA,
    PIDIENDO_NOMBRE,
    PIDIENDO_CI,
    PIDIENDO_MOTIVO,
    CONFIRMANDO
}
