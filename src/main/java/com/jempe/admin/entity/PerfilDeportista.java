package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Lo que el propio atleta reporta sobre si mismo. Uno por atleta.
 * Lo edita SOLO el DEPORTISTA; el padre y el entrenador lo ven.
 */
@Entity
@Getter @Setter
@Table(name = "perfil_deportista")
public class PerfilDeportista {

    public enum Modalidad {
        VELOCIDAD("Velocidad"), FONDO("Fondo"), AMBAS("Ambas");
        private final String etiqueta;
        Modalidad(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    public enum Estado {
        DISPONIBLE("Disponible"), FATIGA("Con fatiga"), LESIONADO("Lesionado"), ENFERMO("Enfermo");
        private final String etiqueta;
        Estado(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    /** Rama de competencia: para comparar solo entre atletas de la misma rama. */
    public enum Rama {
        DAMAS("Damas"), VARONES("Varones");
        private final String etiqueta;
        Rama(String etiqueta) { this.etiqueta = etiqueta; }
        public String getEtiqueta() { return etiqueta; }
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atleta_id", nullable = false, unique = true)
    private Atleta atleta;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private Rama rama;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "modalidad_preferida", length = 20)
    private Modalidad modalidadPreferida;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "estado_actual", length = 20)
    private Estado estadoActual;

    @Column(name = "estado_nota", length = 300)
    private String estadoNota;

    @Column(name = "objetivo_corto", length = 300)
    private String objetivoCorto;

    @Column(name = "objetivo_largo", length = 300)
    private String objetivoLargo;

    @Column(name = "competencia_objetivo", length = 150)
    private String competenciaObjetivo;

    @Column(name = "anios_practicando")
    private Integer aniosPracticando;

    @Column(name = "horas_semanales")
    private Integer horasSemanales;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn = LocalDateTime.now();
}
