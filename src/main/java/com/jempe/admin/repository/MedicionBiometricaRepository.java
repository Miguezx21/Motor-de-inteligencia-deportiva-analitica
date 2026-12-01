package com.jempe.admin.repository;

import com.jempe.admin.entity.MedicionBiometrica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicionBiometricaRepository extends JpaRepository<MedicionBiometrica, Long> {

    /** Historial del atleta, la mas reciente primero. */
    List<MedicionBiometrica> findByAtletaIdOrderByFechaDescCreadoEnDesc(Long atletaId);
}
