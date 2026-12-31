package com.jempe.admin.repository;

import com.jempe.admin.entity.PlantillaSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a las plantillas de sesión privadas de cada entrenador.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface PlantillaSesionRepository extends JpaRepository<PlantillaSesion, Long> {
    List<PlantillaSesion> findByEntrenadorIdOrderByNombreAsc(Long entrenadorId);
}
