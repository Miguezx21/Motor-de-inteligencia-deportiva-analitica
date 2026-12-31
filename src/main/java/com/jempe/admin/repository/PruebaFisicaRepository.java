package com.jempe.admin.repository;

import com.jempe.admin.entity.PruebaFisica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso al catálogo de pruebas físicas.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface PruebaFisicaRepository extends JpaRepository<PruebaFisica, Long> {

    List<PruebaFisica> findAllByOrderByCapacidadAscNombreAsc();

    List<PruebaFisica> findByActivaTrueOrderByCapacidadAscNombreAsc();

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByNombreIgnoreCase(String nombre);
}
