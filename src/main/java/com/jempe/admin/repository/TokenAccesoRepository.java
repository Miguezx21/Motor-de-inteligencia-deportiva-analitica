package com.jempe.admin.repository;

import com.jempe.admin.entity.TokenAcceso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Acceso a los tokens de invitación y recuperación de contraseña.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface TokenAccesoRepository extends JpaRepository<TokenAcceso, Long> {

    Optional<TokenAcceso> findByTokenHashAndTipo(String tokenHash, TokenAcceso.Tipo tipo);
}
