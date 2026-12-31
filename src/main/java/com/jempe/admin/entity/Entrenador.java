package com.jempe.admin.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import java.util.List;

/**
 * Entrenador del club: dirige las sesiones y registra las mediciones y pruebas
 * físicas de los atletas. Su cuenta de acceso se crea por invitación.
 */
@Entity @Data
@Table(name = "entrenador")
public class Entrenador {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "La cédula es obligatoria")
    @Pattern(regexp = "\\d{10}", message = "La cédula debe tener 10 dígitos")
    @Column(unique = true, nullable = false, length = 10)
    private String cedula;

    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false, length = 100)
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Column(nullable = false, length = 100)
    private String apellido;

    @Email(message = "Correo inválido")
    @Column(length = 150)
    private String correo;

    @Column(length = 20)
    private String telefono;

    @Column(nullable = false)
    private Boolean activo = true;

    @OneToMany(mappedBy = "entrenador", fetch = FetchType.LAZY)
    @ToString.Exclude @EqualsAndHashCode.Exclude // evita cargar la coleccion perezosa al imprimir
    private List<Sesion> sesiones;
}
