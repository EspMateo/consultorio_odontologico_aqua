package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Solicitud de registro que todavía no es un usuario. Pasa por dos etapas:
 * 1) el mail se valida con un código de 6 dígitos (emailVerificado = true)
 * 2) un administrador la aprueba, y recién ahí se crea el Usuario.
 */
@Entity
@Table(name = "registros_pendientes")
@Getter @Setter
@NoArgsConstructor
public class RegistroPendiente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 100)
    private String name;

    // Hash BCrypt de la contraseña elegida; se copia tal cual al Usuario al aprobar
    @Column(nullable = false)
    private String passwordHash;

    // Hash BCrypt del código de verificación enviado por mail
    private String codigoHash;

    private LocalDateTime codigoExpira;

    private int intentosCodigo;

    private LocalDateTime ultimoEnvio;

    private boolean emailVerificado;

    @Column(nullable = false)
    private LocalDateTime creado;
}
