package com.jempe.admin.repository;

import com.jempe.admin.entity.SolicitudPrueba;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudPruebaRepository extends JpaRepository<SolicitudPrueba, Long> {

    List<SolicitudPrueba> findByAtletaId(Long atletaId);
}
