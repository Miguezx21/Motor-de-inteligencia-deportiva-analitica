package com.jempe.admin.repository;
import com.jempe.admin.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
/**
 * Acceso a las categorías de edad (catálogo fijo).
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    boolean existsByNombre(String nombre);

    java.util.Optional<Categoria> findByNombre(String nombre);
}
