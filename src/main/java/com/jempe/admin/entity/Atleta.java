package com.jempe.admin.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import java.time.LocalDate;
import java.util.List;

/**
 * Deportista del club: la entidad central del sistema. Se relaciona con su
 * categoría, su padre/tutor, sus sesiones, mediciones, resultados y su perfil.
 * Los campos mostrarDatosSensibles y mostrarArquetipo controlan la privacidad
 * de sus datos (los habilita el entrenador).
 */
@Entity @Data
@Table(name = "atleta")
public class Atleta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "La cédula es obligatoria")
    @Pattern(regexp = "\\d{10}", message = "La cédula debe tener exactamente 10 dígitos")
    @Column(unique = true, nullable = false, length = 10)
    private String cedula;

    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false, length = 100)
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Column(nullable = false, length = 100)
    private String apellido;

    /** Mejor tiempo de vuelta del atleta en segundos (referencia para el ritmo objetivo, Fase 4D). */
    @jakarta.persistence.Column(name = "mejor_vuelta_seg")
    private Double mejorVueltaSeg;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento debe ser en el pasado")
    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    @Column(length = 20)
    private String especialidad; // "Velocidad" o "Fondo" — opcional

    @Column(length = 20)
    private String lateralidad;

    @Column(nullable = false)
    private Boolean activo = true;

    /** El ENTRENADOR decide si el atleta ve su % grasa y masa muscular. */
    @Column(name = "mostrar_datos_sensibles", nullable = false)
    private Boolean mostrarDatosSensibles = false;

    /** El ENTRENADOR aprueba que el atleta y su padre vean su % de afinidad. */
    @Column(name = "mostrar_arquetipo", nullable = false)
    private Boolean mostrarArquetipo = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "padre_tutor_id")
    private PadreTutor padreTutor;

    @ManyToMany(mappedBy = "atletas", fetch = FetchType.LAZY)
    @ToString.Exclude @EqualsAndHashCode.Exclude // evita cargar la coleccion perezosa al imprimir
    private List<Sesion> sesiones;

    @Column(name = "club_procedencia", length = 255)
    private String clubProcedencia; // Fase 4D: de que club viene el atleta, si es de otro club o es independiente. Esto permite filtrar los atletas por procedencia.

}
