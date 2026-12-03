package com.jempe.admin.repository;

import com.jempe.admin.entity.PlantillaSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantillaSesionRepository extends JpaRepository<PlantillaSesion, Long> {
    List<PlantillaSesion> findByEntrenadorIdOrderByNombreAsc(Long entrenadorId);
}
