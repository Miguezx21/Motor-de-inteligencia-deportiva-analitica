package com.jempe.admin.repository;

import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.entity.PerfilReferencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a los valores de referencia (valor típico y tolerancia) de los perfiles.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface PerfilReferenciaRepository extends JpaRepository<PerfilReferencia, Long> {

    List<PerfilReferencia> findByRamaAndCategoriaId(PerfilDeportista.Rama rama, Long categoriaId);
}
