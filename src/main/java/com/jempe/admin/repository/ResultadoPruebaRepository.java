package com.jempe.admin.repository;

import com.jempe.admin.entity.ResultadoPrueba;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResultadoPruebaRepository extends JpaRepository<ResultadoPrueba, Long> {

    List<ResultadoPrueba> findByAtletaIdOrderByFechaDescCreadoEnDesc(Long atletaId);
}
