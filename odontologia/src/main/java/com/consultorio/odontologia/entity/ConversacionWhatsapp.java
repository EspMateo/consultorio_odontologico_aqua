package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Estado de la conversación del bot con un número de WhatsApp: en qué paso
 * está y los datos que la persona ya fue eligiendo para el turno.
 */
@Entity
@Table(name = "conversaciones_whatsapp")
@Getter
@Setter
@NoArgsConstructor
public class ConversacionWhatsapp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Número en formato internacional sin "+", tal como lo manda Meta (ej: 59899123456)
    @Column(nullable = false, unique = true, length = 20)
    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoConversacion estado;

    @Column(name = "doctor_id")
    private Long doctorId;

    private LocalDate fecha;

    private LocalTime hora;

    // Cuántos horarios ya se mostraron (la lista de WhatsApp admite 10 filas)
    @Column(name = "offset_horas")
    private Integer offsetHoras;

    @Column(length = 100)
    private String nombre;

    @Column(length = 100)
    private String apellido;

    private Long ci;

    @Column(length = 200)
    private String motivo;

    @Column(name = "paciente_id")
    private Long pacienteId;

    @Column(nullable = false)
    private LocalDateTime actualizado;
}
