package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Cuenta de acceso al sistema. La persona real (atleta, padre o entrenador)
 * vive en su propia tabla; aqui solo se guarda como entra y con que rol.
 */
@Entity
@Getter @Setter
@Table(name = "usuario")
public class Usuario {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** Hash BCrypt. Nunca la contrasena en texto plano. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR) // texto simple en la base, igual en PostgreSQL y H2
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private Boolean activo = true;

    /** Solo para rol DEPORTISTA. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atleta_id", unique = true)
    private Atleta atleta;

    /** Solo para rol PADRE. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "padre_tutor_id")
    private PadreTutor padreTutor;

    /** Solo para rol ENTRENADOR. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entrenador_id")
    private Entrenador entrenador;

    /** Correo para recuperar la contrasena. DEPORTISTA usa el de su padre/tutor. */
    @Column(length = 150)
    private String correo;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();
}
