package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Un bloque que pertenece a una plantilla reutilizable. */
@Entity
@Getter @Setter
@Table(name = "bloque_plantilla")
public class BloquePlantilla extends BloqueBase {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plantilla_id", nullable = false)
    private PlantillaSesion plantilla;
}
