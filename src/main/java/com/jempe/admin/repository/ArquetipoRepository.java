package com.jempe.admin.repository;

import com.jempe.admin.entity.Arquetipo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso al catálogo de los 8 perfiles de patinador.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface ArquetipoRepository extends JpaRepository<Arquetipo, Long> {

    List<Arquetipo> findAllByOrderByOrdenAsc();
}
