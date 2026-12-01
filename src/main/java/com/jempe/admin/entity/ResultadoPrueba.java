package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Un resultado de una prueba fisica. Historial: nunca se sobreescribe. */
@Entity
@Getter @Setter
@Table(name = "resultado_prueba")
public class ResultadoPrueba {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atleta_id", nullable = false)
    private Atleta atleta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prueba_id", nullable = false)
    private PruebaFisica prueba;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private Double valor;

    @Column(name = "fc_media")
    private Integer fcMedia;

    @Column(name = "fc_max")
    private Integer fcMax;

    @Column(length = 300)
    private String condiciones;

    @Column(name = "registrado_por", length = 50)
    private String registradoPor;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();
}
