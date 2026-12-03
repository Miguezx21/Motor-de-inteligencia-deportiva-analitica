package com.jempe.admin.repository;

import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.entity.PerfilReferencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PerfilReferenciaRepository extends JpaRepository<PerfilReferencia, Long> {

    List<PerfilReferencia> findByRamaAndCategoriaId(PerfilDeportista.Rama rama, Long categoriaId);
}
