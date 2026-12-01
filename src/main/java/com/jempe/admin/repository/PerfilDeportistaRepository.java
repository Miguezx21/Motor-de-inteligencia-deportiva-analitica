package com.jempe.admin.repository;

import com.jempe.admin.entity.PerfilDeportista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerfilDeportistaRepository extends JpaRepository<PerfilDeportista, Long> {

    Optional<PerfilDeportista> findByAtletaId(Long atletaId);
}
