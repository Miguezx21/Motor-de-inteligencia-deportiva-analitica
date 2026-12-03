package com.jempe.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Patinador real que representa un perfil en una rama (catalogo fijo, migracion V10). */
@Entity
@Getter @Setter
@Table(name = "arquetipo_referente")
public class ArquetipoReferente {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "arquetipo_id", nullable = false)
    private Arquetipo arquetipo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private PerfilDeportista.Rama rama;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, length = 40)
    private String pais;

    @Column(nullable = false, length = 200)
    private String logro;
}
