package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Un bloque que pertenece a una sesion concreta. */
@Entity
@Getter @Setter
@Table(name = "bloque_sesion")
public class BloqueSesion extends BloqueBase {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sesion_id", nullable = false)
    private Sesion sesion;
}
