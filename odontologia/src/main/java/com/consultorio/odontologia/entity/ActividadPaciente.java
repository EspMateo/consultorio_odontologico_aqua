package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;

/**
 * Qué área se trabajó con un paciente en un día (odontograma, endodoncia...).
 * Se registra sola al guardar cada ficha (RegistroActividadListener) y el
 * historial de la historia clínica la muestra por la fecha de cada consulta.
 */
@Entity
@Table(name = "actividad_paciente", uniqueConstraints = {
        @UniqueConstraint(name = "uk_actividad_paciente_dia_area", columnNames = {"paciente_id", "fecha", "area"})
})
@Getter
@Setter
@NoArgsConstructor
public class ActividadPaciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Paciente paciente;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "area", nullable = false, length = 30)
    private String area;
}
