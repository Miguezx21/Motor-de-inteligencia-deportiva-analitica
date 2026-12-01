package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una medicion corporal en una fecha. El historial NUNCA se sobreescribe:
 * cada medicion nueva es una fila nueva, asi se ve la evolucion.
 *  AUTOREPORTE - la registra el propio atleta (talla, peso, envergadura).
 *  ENTRENADOR  - la registra el entrenador; incluye datos sensibles
 *                (masa muscular, % grasa) que requieren equipo.
 */
@Entity
@Getter @Setter
@Table(name = "medicion_biometrica")
public class MedicionBiometrica {

    public enum Origen {
        AUTOREPORTE("Autoreporte"), ENTRENADOR("Entrenador");
        private final String etiqueta;
        Origen(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    public enum Metodo {
        CINTA_BASCULA("Cinta y báscula"), BIOIMPEDANCIA("Bioimpedancia"), PLICOMETRIA("Plicometría"), OTRO("Otro");
        private final String etiqueta;
        Metodo(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atleta_id", nullable = false)
    private Atleta atleta;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Origen origen;

    @Column(name = "talla_cm")
    private Double tallaCm;

    @Column(name = "peso_kg")
    private Double pesoKg;

    @Column(name = "envergadura_cm")
    private Double envergaduraCm;

    /** Sensible. */
    @Column(name = "masa_muscular_kg")
    private Double masaMuscularKg;

    /** Sensible. */
    @Column(name = "grasa_pct")
    private Double grasaPct;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Metodo metodo;

    @Column(length = 300)
    private String notas;

    @Column(name = "registrado_por", length = 50)
    private String registradoPor;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    /** IMC = peso / talla^2 (talla en metros). Se calcula, no se guarda. */
    public Double getImc() {
        if (pesoKg == null || tallaCm == null || tallaCm <= 0) {
            return null;
        }
        double m = tallaCm / 100.0;
        return Math.round(pesoKg / (m * m) * 10.0) / 10.0;
    }
}
