package com.jempe.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

/**
 * Campos comunes de un bloque de entrenamiento, compartidos por el bloque de una
 * SESION y el de una PLANTILLA. No es una tabla: cada subclase tiene la suya.
 */
@MappedSuperclass
@Getter @Setter
public abstract class BloqueBase {

    /** Momento del entrenamiento al que pertenece el bloque. */
    public enum Tipo {
        CALENTAMIENTO("Calentamiento"), PRINCIPAL("Principal"), VUELTA_CALMA("Vuelta a la calma");
        private final String etiqueta;
        Tipo(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    @Column(nullable = false)
    private Integer orden;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Column(nullable = false, length = 200)
    private String nombre;

    private Integer series;
    private Integer repeticiones;

    @Column(name = "distancia_m")
    private Integer distanciaM;

    @Column(name = "duracion_min")
    private Integer duracionMin;

    /** Esfuerzo percibido objetivo del bloque (0 a 100). En 4D se traduce a ritmo por atleta. */
    @Column(name = "esfuerzo_pct")
    private Integer esfuerzoPct;

    @Column(length = 1000)
    private String descripcion;
}
