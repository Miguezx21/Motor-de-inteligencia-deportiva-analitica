package com.jempe.admin.repository;

import com.jempe.admin.entity.MedicionBiometrica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acceso al historial de mediciones biométricas de los atletas.
 *
 * Repositorio de Spring Data JPA: la implementación y el SQL los genera Spring
 * automáticamente a partir del nombre de cada método.
 */
public interface MedicionBiometricaRepository extends JpaRepository<MedicionBiometrica, Long> {

    /** Historial del atleta, la mas reciente primero. */
    List<MedicionBiometrica> findByAtletaIdOrderByFechaDescCreadoEnDesc(Long atletaId);
}
