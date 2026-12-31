package com.jempe.admin.repository;

import com.jempe.admin.entity.BienestarDiario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Acceso a los reportes diarios de bienestar del atleta.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface BienestarDiarioRepository extends JpaRepository<BienestarDiario, Long> {

    /** El reporte de un atleta en una fecha concreta (hay como mucho uno). */
    Optional<BienestarDiario> findByAtletaIdAndFecha(Long atletaId, LocalDate fecha);
}
