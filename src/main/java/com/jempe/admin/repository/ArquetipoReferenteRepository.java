package com.jempe.admin.repository;

import com.jempe.admin.entity.ArquetipoReferente;
import com.jempe.admin.entity.PerfilDeportista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso a los referentes reales (patinadores) de cada perfil.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface ArquetipoReferenteRepository extends JpaRepository<ArquetipoReferente, Long> {

    List<ArquetipoReferente> findByRama(PerfilDeportista.Rama rama);
}
