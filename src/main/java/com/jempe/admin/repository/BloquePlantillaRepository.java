package com.jempe.admin.repository;

import com.jempe.admin.entity.BloquePlantilla;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BloquePlantillaRepository extends JpaRepository<BloquePlantilla, Long> {
    List<BloquePlantilla> findByPlantillaIdOrderByOrdenAsc(Long plantillaId);
}
