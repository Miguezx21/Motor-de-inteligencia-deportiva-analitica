package com.jempe.admin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fase 0 - Red de seguridad.
 * Si este test pasa, significa que:
 *  1. Flyway ejecuto V1__esquema_inicial.sql sobre una base vacia.
 *  2. Hibernate (ddl-auto=validate) confirmo que las tablas coinciden
 *     con las entidades. Si alguna columna no coincide, la app no arranca
 *     y este test falla.
 *  3. Se creo el administrador inicial (la unica cuenta al arrancar).
 */
@SpringBootTest
@ActiveProfiles("local")
class EsquemaYArranqueTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void flywayAplicoLaVersion1() {
        Integer aplicadas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"version\" = '1' AND \"success\" = TRUE",
                Integer.class);
        assertThat(aplicadas).isEqualTo(1);
    }

    @Test
    void existenLasSeisTablasDelNegocio() {
        for (String tabla : new String[]{"categoria", "entrenador", "padre_tutor",
                                         "atleta", "sesion", "sesion_atleta"}) {
            Integer existe = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE LOWER(table_name) = ?",
                    Integer.class, tabla);
            assertThat(existe).as("tabla " + tabla).isEqualTo(1);
        }
    }

    @Test
    void lasCategoriasFijasVienenCargadas() {
        Integer categorias = jdbc.queryForObject(
                "SELECT COUNT(*) FROM categoria WHERE nombre IN ('Prejuvenil', 'Juvenil', 'Mayores')",
                Integer.class);
        assertThat(categorias).isEqualTo(3);
    }

    @Test
    void alArrancarExisteElAdministradorInicial() {
        Integer admins = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuario WHERE rol = 'ADMIN'", Integer.class);
        assertThat(admins).isEqualTo(1);
    }
}
