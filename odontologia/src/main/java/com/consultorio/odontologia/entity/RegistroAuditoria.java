package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de quién consultó o modificó datos clínicos, cuándo y desde dónde.
 * Son datos de salud (datos sensibles según la Ley 18.331): este registro permite
 * investigar un acceso indebido. Solo se agregan filas; la aplicación nunca las
 * modifica ni las borra.
 */
@Entity
@Table(name = "auditoria", indexes = {
        @Index(name = "idx_auditoria_fecha", columnList = "fecha"),
        @Index(name = "idx_auditoria_paciente", columnList = "paciente_id"),
        @Index(name = "idx_auditoria_usuario", columnList = "usuario_id")
})
@Getter
@Setter
@NoArgsConstructor
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // Se guarda el id y el mail (y no una relación con Usuario) para que el
    // registro siga legible aunque el usuario cambie o se elimine
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "usuario_email")
    private String usuarioEmail;

    // CONSULTA, ALTA, MODIFICACION o BAJA
    @Column(nullable = false, length = 20)
    private String accion;

    // Sección de la API: pacientes, historia-clinica, diagnosticos, ...
    @Column(nullable = false, length = 50)
    private String recurso;

    // Paciente afectado, cuando la ruta lo identifica
    @Column(name = "paciente_id")
    private Long pacienteId;

    @Column(nullable = false, length = 10)
    private String metodo;

    @Column(nullable = false)
    private String ruta;

    // Código HTTP de la respuesta (200, 400, 404...)
    @Column(nullable = false)
    private Integer estado;

    @Column(length = 45)
    private String ip;
}
