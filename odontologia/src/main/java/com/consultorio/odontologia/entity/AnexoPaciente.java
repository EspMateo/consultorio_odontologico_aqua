package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Archivo adjunto a la historia clínica de un paciente: PDF, radiografía, foto,
 * estudio, etc. El contenido se guarda en la base (LONGBLOB) porque el disco de
 * Railway no es persistente. Para listar se usa una proyección sin el contenido.
 */
@Entity
@Table(name = "anexos_paciente", indexes = {
        @Index(name = "idx_anexos_paciente_paciente", columnList = "paciente_id")
})
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(com.consultorio.odontologia.service.RegistroActividadListener.class)
public class AnexoPaciente implements DelPaciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Si se borra el paciente, se borran sus anexos
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Paciente paciente;

    // Quién lo subió
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "nombre_archivo", nullable = false)
    private String nombreArchivo;

    @Column(name = "tipo_contenido", nullable = false, length = 150)
    private String tipoContenido;

    @Column(name = "tamanio_bytes", nullable = false)
    private Long tamanioBytes;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    // null = anexo de la historia clínica; si no, la sección que lo muestra (ver AnexoPacienteService.CATEGORIAS)
    @Column(name = "categoria", length = 40)
    private String categoria;

    @Column(name = "fecha_subida", nullable = false)
    private LocalDateTime fechaSubida;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "contenido", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] contenido;
}
