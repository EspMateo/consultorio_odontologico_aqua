package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Ficha de endodoncia de un diente del paciente: motivo de consulta, características
 * del dolor, sensibilidad y tumefacción. Las opciones múltiples se guardan como
 * códigos separados por coma (ej. "DOLOR,CARIES"); los valores válidos están en
 * FichaEndodonciaService.
 */
@Entity
@Table(name = "fichas_endodoncia", indexes = {
        @Index(name = "idx_fichas_endodoncia_paciente", columnList = "paciente_id")
})
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(com.consultorio.odontologia.service.RegistroActividadListener.class)
public class FichaEndodoncia implements DelPaciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Si se borra el paciente, se borran sus fichas
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Paciente paciente;

    // Quién la cargó
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    // Numeración FDI (11-48 permanentes, 51-85 temporales)
    @Column(name = "diente", nullable = false)
    private Integer diente;

    @Column(name = "motivos", nullable = false, length = 100)
    private String motivos;

    @Column(name = "motivo_otro", length = 255)
    private String motivoOtro;

    // Solo si el motivo incluye DOLOR
    @Column(name = "dolor_tipo", length = 20)
    private String dolorTipo;

    @Column(name = "dolor_zona", length = 500)
    private String dolorZona;

    @Column(name = "dolor_provocado", length = 30)
    private String dolorProvocado;

    @Column(name = "dolor_espontaneo", length = 30)
    private String dolorEspontaneo;

    @Column(name = "sensibilidad", length = 60)
    private String sensibilidad;

    @Column(name = "tumefaccion", length = 60)
    private String tumefaccion;

    // Examen clínico
    @Column(name = "examen_clinico", length = 150)
    private String examenClinico;

    @Column(name = "examen_clinico_otro", length = 255)
    private String examenClinicoOtro;

    // Examen perirradicular y periodontal
    @Column(name = "movilidad")
    private Boolean movilidad;

    // 1 a 3, solo si hay movilidad
    @Column(name = "movilidad_grado")
    private Integer movilidadGrado;

    @Column(name = "palpacion_bolsa", length = 30)
    private String palpacionBolsa;

    @Column(name = "percusion", length = 30)
    private String percusion;

    // Test de sensibilidad pulpar
    @Column(name = "test_frio", length = 20)
    private String testFrio;

    @Column(name = "test_calor", length = 20)
    private String testCalor;

    @Column(name = "tests_pulpares", length = 100)
    private String testsPulpares;

    // Examen radiográfico
    @Column(name = "camara_pulpar", length = 100)
    private String camaraPulpar;

    // Ítems libres del examen radiográfico en JSON: [{"nombre": "...", "descripcion": "..."}]
    @Column(name = "radiografico_items", columnDefinition = "TEXT")
    private String radiograficoItems;

    @Column(name = "tejidos_perirradiculares", length = 60)
    private String tejidosPerirradiculares;

    @Column(name = "tejidos_perirradiculares_otro", length = 255)
    private String tejidosPerirradicularesOtro;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;
}
