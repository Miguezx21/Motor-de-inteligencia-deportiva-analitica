package com.jempe.admin.repository;

import com.jempe.admin.entity.ResultadoPrueba;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso al historial de resultados de pruebas físicas.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface ResultadoPruebaRepository extends JpaRepository<ResultadoPrueba, Long> {

    List<ResultadoPrueba> findByAtletaIdOrderByFechaDescCreadoEnDesc(Long atletaId);
}
