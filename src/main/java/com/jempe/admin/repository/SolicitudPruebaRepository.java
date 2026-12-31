package com.jempe.admin.repository;

import com.jempe.admin.entity.SolicitudPrueba;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a las solicitudes del entrenador para repetir una prueba.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface SolicitudPruebaRepository extends JpaRepository<SolicitudPrueba, Long> {

    List<SolicitudPrueba> findByAtletaId(Long atletaId);
}
