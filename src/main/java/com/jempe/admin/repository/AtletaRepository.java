package com.jempe.admin.repository;
import com.jempe.admin.entity.Atleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a los atletas. Incluye consultas con fetch-join para traer categoría y
 * padre en una sola consulta y evitar el problema N+1.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface AtletaRepository extends JpaRepository<Atleta, Long> {
    Optional<Atleta> findByCedula(String cedula);
    boolean existsByCedula(String cedula);

    long countByCategoriaId(Long categoriaId);

    List<Atleta> findByCategoriaIdOrderByApellidoAscNombreAsc(Long categoriaId);

    @Query("SELECT a FROM Atleta a WHERE a.activo = true ORDER BY a.apellido, a.nombre")
    List<Atleta> findAllActivos();

    @Query("SELECT a FROM Atleta a LEFT JOIN FETCH a.categoria LEFT JOIN FETCH a.padreTutor ORDER BY a.apellido, a.nombre")
    List<Atleta> findAllConRelaciones();
}
