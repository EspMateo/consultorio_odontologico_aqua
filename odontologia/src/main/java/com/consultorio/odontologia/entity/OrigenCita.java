package com.consultorio.odontologia.entity;

/**
 * Por dónde se agendó la cita. null en citas creadas antes de existir el bot: se tratan como APP.
 */
public enum OrigenCita {
    APP,
    WHATSAPP
}
