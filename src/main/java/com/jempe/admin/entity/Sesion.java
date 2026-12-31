package com.jempe.admin.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sesión de entrenamiento planificada por un entrenador. Agrupa a varios atletas
 * (relación muchos-a-muchos) y se compone de bloques ordenados: calentamiento,
 * parte principal y vuelta a la calma.
 */
@Entity @Data
@Table(name = "sesion")
public class Sesion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre de la sesión es obligatorio")
    @Column(nullable = false, length = 200)
    private String nombre;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    @Column(length = 200)
    private String ubicacion;

    @Column(length = 1000)
    private String observaciones;

    @Column(length = 20)
    private String estado = "PLANIFICADA";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entrenador_id", nullable = false)
    private Entrenador entrenador;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "sesion_atleta",
        joinColumns = @JoinColumn(name = "sesion_id"),
        inverseJoinColumns = @JoinColumn(name = "atleta_id")
    )
    @ToString.Exclude @EqualsAndHashCode.Exclude // evita cargar la coleccion perezosa al imprimir
    private List<Atleta> atletas;

    @OneToMany(mappedBy = "sesion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private List<BloqueSesion> bloques = new ArrayList<>();
}
