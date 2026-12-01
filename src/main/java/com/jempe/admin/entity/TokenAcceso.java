package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Enlace de un solo uso, con vencimiento.
 *  INVITACION   - activa una cuenta nueva para una persona ya registrada por el club.
 *  RECUPERACION - permite elegir una contrasena nueva.
 * Solo se guarda el hash SHA-256 del token; el token real viaja en el enlace.
 */
@Entity
@Getter @Setter
@Table(name = "token_acceso")
public class TokenAcceso {

    public enum Tipo { INVITACION, RECUPERACION }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /** Rol que tendra la cuenta (solo INVITACION). */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Rol rol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atleta_id")
    private Atleta atleta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "padre_tutor_id")
    private PadreTutor padreTutor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entrenador_id")
    private Entrenador entrenador;

    /** Cuenta a la que se le cambia la contrasena (solo RECUPERACION). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "creado_por", length = 50)
    private String creadoPor;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    @Column(name = "expira_en", nullable = false)
    private LocalDateTime expiraEn;

    @Column(name = "usado_en")
    private LocalDateTime usadoEn;

    public boolean esValido() {
        return usadoEn == null && LocalDateTime.now().isBefore(expiraEn);
    }
}
