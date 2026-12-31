package com.jempe.admin.repository;

import com.jempe.admin.entity.BloqueSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a los bloques de una sesión concreta.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface BloqueSesionRepository extends JpaRepository<BloqueSesion, Long> {
    List<BloqueSesion> findBySesionIdOrderByOrdenAsc(Long sesionId);
}
