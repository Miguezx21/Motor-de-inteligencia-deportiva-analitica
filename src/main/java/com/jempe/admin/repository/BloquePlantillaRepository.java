package com.jempe.admin.repository;

import com.jempe.admin.entity.BloquePlantilla;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a los bloques de las plantillas de sesión.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface BloquePlantillaRepository extends JpaRepository<BloquePlantilla, Long> {
    List<BloquePlantilla> findByPlantillaIdOrderByOrdenAsc(Long plantillaId);
}
