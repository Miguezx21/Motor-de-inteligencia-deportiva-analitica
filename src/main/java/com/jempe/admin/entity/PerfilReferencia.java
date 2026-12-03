package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Valor tipico de una variable para un perfil, en una rama y categoria de edad,
 * con su tolerancia (cuanto puede alejarse un atleta y seguir pareciendose).
 * Catalogo precargado en la migracion V10 a partir de estudios publicados.
 */
@Entity
@Getter @Setter
@Table(name = "perfil_referencia")
public class PerfilReferencia {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "arquetipo_id", nullable = false)
    private Arquetipo arquetipo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private PerfilDeportista.Rama rama;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false, length = 40)
    private String variable;

    @Column(name = "valor_tipico", nullable = false)
    private Double valorTipico;

    @Column(nullable = false)
    private Double tolerancia;
}
