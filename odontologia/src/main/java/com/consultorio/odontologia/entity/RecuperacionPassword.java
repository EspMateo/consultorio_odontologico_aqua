package com.consultorio.odontologia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Pedido de "olvidé mi contraseña": código de 6 dígitos enviado por mail
 * (se guarda solo su hash). Uno por usuario; se borra al usarse.
 */
@Entity
@Table(name = "recuperaciones_password")
@Getter
@Setter
@NoArgsConstructor
public class RecuperacionPassword {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false, unique = true)
    private Long usuarioId;

    @Column(name = "codigo_hash", nullable = false)
    private String codigoHash;

    @Column(name = "codigo_expira", nullable = false)
    private LocalDateTime codigoExpira;

    @Column(name = "intentos", nullable = false)
    private int intentos;

    @Column(name = "ultimo_envio", nullable = false)
    private LocalDateTime ultimoEnvio;
}
