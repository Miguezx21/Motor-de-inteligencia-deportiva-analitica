package com.jempe.admin.repository;
import com.jempe.admin.entity.PadreTutor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
/**
 * Acceso a los padres/tutores.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface PadreTutorRepository extends JpaRepository<PadreTutor, Long> {
    Optional<PadreTutor> findByCedula(String cedula);
    boolean existsByCedula(String cedula);
}
