package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Ficha de ortodoncia del paciente (una por paciente): preparación, instalación,
 * las tres fases y las contenciones, todo en texto libre. Las fotos y la
 * imagenología son anexos del paciente con su categoría (AnexoPaciente).
 */
@Entity
@Table(name = "fichas_ortodoncia")
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(com.consultorio.odontologia.service.RegistroActividadListener.class)
public class FichaOrtodoncia implements DelPaciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Paciente paciente;

    // Quién la guardó por última vez
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "preparacion", columnDefinition = "TEXT")
    private String preparacion;

    @Column(name = "tipo_brackets", columnDefinition = "TEXT")
    private String tipoBrackets;

    @Column(name = "arcos", columnDefinition = "TEXT")
    private String arcos;

    @Column(name = "alineacion_arco", columnDefinition = "TEXT")
    private String alineacionArco;

    @Column(name = "alineacion_observaciones", columnDefinition = "TEXT")
    private String alineacionObservaciones;

    @Column(name = "cierre_espacios_arco", columnDefinition = "TEXT")
    private String cierreEspaciosArco;

    @Column(name = "asentamiento_arco", columnDefinition = "TEXT")
    private String asentamientoArco;

    @Column(name = "contenciones", columnDefinition = "TEXT")
    private String contenciones;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;
}
