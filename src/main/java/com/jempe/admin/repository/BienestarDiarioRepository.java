package com.jempe.admin.repository;

import com.jempe.admin.entity.BienestarDiario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface BienestarDiarioRepository extends JpaRepository<BienestarDiario, Long> {

    /** El reporte de un atleta en una fecha concreta (hay como mucho uno). */
    Optional<BienestarDiario> findByAtletaIdAndFecha(Long atletaId, LocalDate fecha);
}
