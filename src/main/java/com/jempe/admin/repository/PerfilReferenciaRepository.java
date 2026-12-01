package com.jempe.admin.repository;

import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.entity.PerfilReferencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PerfilReferenciaRepository extends JpaRepository<PerfilReferencia, Long> {

    List<PerfilReferencia> findByRama(PerfilDeportista.Rama rama);

    Optional<PerfilReferencia> findByArquetipoIdAndRamaAndVariable(Long arquetipoId, PerfilDeportista.Rama rama,
                                                                  String variable);
}
