package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Ids de mensajes de WhatsApp ya procesados. Meta reenvía el webhook si no
 * recibe respuesta a tiempo (ej: backend despertando); así no se responde dos veces.
 */
@Entity
@Table(name = "mensajes_whatsapp_procesados")
@Getter
@Setter
@NoArgsConstructor
public class MensajeWhatsappProcesado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String wamid;

    @Column(nullable = false)
    private LocalDateTime recibido;

    public MensajeWhatsappProcesado(String wamid, LocalDateTime recibido) {
        this.wamid = wamid;
        this.recibido = recibido;
    }
}
