package com.jempe.admin.repository;

import com.jempe.admin.entity.Arquetipo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArquetipoRepository extends JpaRepository<Arquetipo, Long> {

    List<Arquetipo> findAllByOrderByOrdenAsc();
}
