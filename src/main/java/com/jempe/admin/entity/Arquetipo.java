package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Perfil de patinador del catalogo (8 perfiles, migracion V10).
 * Sus valores de referencia dependen de la rama y la categoria (PerfilReferencia)
 * y cada rama tiene un referente real (ArquetipoReferente).
 */
@Entity
@Getter @Setter
@Table(name = "arquetipo")
public class Arquetipo {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 500)
    private String descripcion;

    /** Orden de presentacion: primero los de velocidad, luego fondo y el mixto. */
    @Column(nullable = false)
    private Integer orden = 0;

    /** VELOCIDAD, FONDO o MIXTO. */
    @Column(nullable = false, length = 20)
    private String modalidad = "MIXTO";
}
