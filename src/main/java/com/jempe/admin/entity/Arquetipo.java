package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Uno de los 4 arquetipos MIDA (catalogo fijo, migracion V8). */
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
}
