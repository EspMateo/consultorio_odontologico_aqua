package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de cada consulta del ADMIN a datos sensibles desde Supervisión
 * (detalle de un paciente o de una historia clínica).
 */
@Entity
@Table(name = "auditoria_admin", indexes = {
        @Index(name = "idx_auditoria_admin_fecha", columnList = "fecha_hora"),
        @Index(name = "idx_auditoria_admin_admin", columnList = "admin_id")
})
@Getter
@Setter
@NoArgsConstructor
public class AuditoriaAdmin {

    public static final String TIPO_PACIENTE = "PACIENTE";
    public static final String TIPO_HISTORIA_CLINICA = "HISTORIA_CLINICA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_id", nullable = false)
    private Long adminId;

    @Column(name = "admin_email", nullable = false)
    private String adminEmail;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "tipo_dato", nullable = false, length = 30)
    private String tipoDato;

    @Column(name = "recurso_id", nullable = false)
    private Long recursoId;
}
