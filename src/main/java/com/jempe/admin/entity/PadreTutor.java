package com.jempe.admin.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Padre o tutor de uno o varios atletas. Da el consentimiento de tratamiento de
 * datos de sus hijos menores (LOPDP) y es el contacto al que llegan las invitaciones.
 */
@Entity @Data
@Table(name = "padre_tutor")
public class PadreTutor {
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

    @Column(length = 50)
    private String parentesco;

    @Email(message = "Correo inválido")
    @Column(length = 150)
    private String correo;

    @Column(length = 20)
    private String telefono;

    /** El padre acepto el tratamiento de datos de salud de sus hijos menores (LOPDP). */
    @Column(name = "consentimiento_datos", nullable = false)
    private Boolean consentimientoDatos = false;

    @Column(name = "consentimiento_fecha")
    private LocalDateTime consentimientoFecha;

    @OneToMany(mappedBy = "padreTutor", fetch = FetchType.LAZY)
    @ToString.Exclude @EqualsAndHashCode.Exclude // evita cargar la coleccion perezosa al imprimir
    private List<Atleta> atletas;
}
