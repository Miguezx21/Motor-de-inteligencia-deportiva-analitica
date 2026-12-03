package com.jempe.admin.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Prueba fisica del catalogo. La administra el ENTRENADOR. */
@Entity
@Getter @Setter
@Table(name = "prueba_fisica")
public class PruebaFisica {

    public enum Capacidad {
        AEROBICA("Aeróbica"), ANAEROBICA("Anaeróbica"), FUERZA("Fuerza");
        private final String etiqueta;
        Capacidad(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Codigo estable de las pruebas del catalogo (COOPER, T200, SJ, CMJ). Lo usa el
     * motor de perfiles. Las pruebas que crea el entrenador no tienen codigo.
     */
    @Column(length = 20, unique = true)
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @NotNull(message = "Indica qué capacidad mide")
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Capacidad capacidad;

    @NotBlank(message = "La unidad es obligatoria (ej: m, s)")
    @Size(max = 20)
    @Column(nullable = false, length = 20)
    private String unidad;

    /** true: mas es mejor (metros). false: menos es mejor (segundos). */
    @NotNull
    @Column(name = "mayor_es_mejor", nullable = false)
    private Boolean mayorEsMejor = true;

    @NotBlank(message = "Describe el protocolo")
    @Size(max = 1500)
    @Column(nullable = false, length = 1500)
    private String protocolo;

    /** Todo atleta nuevo la tiene pendiente hasta su primer resultado. */
    @NotNull
    @Column(nullable = false)
    private Boolean obligatoria = true;

    @NotNull
    @Column(nullable = false)
    private Boolean activa = true;
}
