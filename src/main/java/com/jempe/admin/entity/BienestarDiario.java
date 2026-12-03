package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Reporte diario de bienestar del atleta (cuestionario Hooper simplificado).
 * Cuatro valores de 1 a 5 (5 = mejor) y una nota opcional.
 * Uno por atleta por dia: el UNIQUE(atleta_id, fecha) evita duplicados;
 * si el atleta vuelve a enviar el mismo dia, se actualiza la misma fila.
 * Lo llena SOLO el DEPORTISTA; el entrenador y el padre lo ven.
 */
@Entity
@Getter @Setter
@Table(name = "bienestar_diario")
public class BienestarDiario {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atleta_id", nullable = false)
    private Atleta atleta;

    @Column(nullable = false)
    private LocalDate fecha;

    /** ¿Qué tan descansado amaneciste? (1 muy mal … 5 excelente) */
    @Column(nullable = false)
    private Integer sueno;

    /** ¿Qué tan lleno de energía te sientes? (inverso de la fatiga) */
    @Column(nullable = false)
    private Integer energia;

    /** ¿Qué tan libre de dolor muscular estás? */
    @Column(nullable = false)
    private Integer musculos;

    /** ¿Qué tan tranquilo / sin estrés te sientes? */
    @Column(nullable = false)
    private Integer animo;

    @Column(length = 300)
    private String nota;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn = LocalDateTime.now();
}
