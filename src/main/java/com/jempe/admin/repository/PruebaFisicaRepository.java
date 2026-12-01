package com.jempe.admin.repository;

import com.jempe.admin.entity.PruebaFisica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PruebaFisicaRepository extends JpaRepository<PruebaFisica, Long> {

    List<PruebaFisica> findAllByOrderByCapacidadAscNombreAsc();

    List<PruebaFisica> findByActivaTrueOrderByCapacidadAscNombreAsc();

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByNombreIgnoreCase(String nombre);
}
