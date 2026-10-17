package com.consultorio.odontologia.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "usuarios")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    // Estas anotaciones solo se aplican donde el controller use @Valid
    // (hoy: solo en /api/auth/register, no afectan al login).
    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no tiene un formato válido")
    private String email;

    // Se puede recibir en el JSON de entrada (login/registro) pero nunca
    // se devuelve en las respuestas, para no filtrar la contraseña.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
    private String password;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede tener más de 100 caracteres")
    private String name;

    // null en usuarios creados antes de existir los roles: se tratan como USER
    @Enumerated(EnumType.STRING)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Rol rol;

    // Se incrementa al cerrar sesión: invalida todos los JWT emitidos antes
    @JsonIgnore
    private Integer tokenVersion;

    // Nunca se serializa: si no, cualquier respuesta que incluya al usuario
    // arrastra todas sus historias clínicas (y entra en recursión infinita
    // historia -> usuario -> historias -> ...).
    @JsonIgnore
    @OneToMany(mappedBy = "usuario")
    private List<HistoriaClinica> historiaClinicas;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @JsonIgnore
    public Rol getRolEfectivo() {
        return rol == null ? Rol.USER : rol;
    }

    @JsonIgnore
    public int getTokenVersionEfectiva() {
        return tokenVersion == null ? 0 : tokenVersion;
    }
}
