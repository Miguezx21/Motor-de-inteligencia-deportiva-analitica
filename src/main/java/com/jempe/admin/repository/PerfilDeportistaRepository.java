package com.jempe.admin.repository;

import com.jempe.admin.entity.PerfilDeportista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Acceso al perfil auto-reportado de cada deportista.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface PerfilDeportistaRepository extends JpaRepository<PerfilDeportista, Long> {

    Optional<PerfilDeportista> findByAtletaId(Long atletaId);
}
