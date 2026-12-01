package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** El entrenador pide repetir una prueba; queda pendiente hasta un resultado posterior. */
@Entity
@Getter @Setter
@Table(name = "solicitud_prueba")
public class SolicitudPrueba {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atleta_id", nullable = false)
    private Atleta atleta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prueba_id", nullable = false)
    private PruebaFisica prueba;

    @Column(name = "solicitada_en", nullable = false)
    private LocalDateTime solicitadaEn = LocalDateTime.now();

    @Column(name = "solicitada_por", length = 50)
    private String solicitadaPor;
}
