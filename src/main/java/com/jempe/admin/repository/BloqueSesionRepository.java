package com.jempe.admin.repository;

import com.jempe.admin.entity.BloqueSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BloqueSesionRepository extends JpaRepository<BloqueSesion, Long> {
    List<BloqueSesion> findBySesionIdOrderByOrdenAsc(Long sesionId);
}
