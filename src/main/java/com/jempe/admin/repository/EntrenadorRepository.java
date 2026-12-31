package com.jempe.admin.repository;
import com.jempe.admin.entity.Entrenador;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
/**
 * Acceso a los entrenadores del club.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface EntrenadorRepository extends JpaRepository<Entrenador, Long> {
    Optional<Entrenador> findByCedula(String cedula);
    boolean existsByCedula(String cedula);
}
