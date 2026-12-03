package com.jempe.admin.repository;

import com.jempe.admin.entity.ArquetipoReferente;
import com.jempe.admin.entity.PerfilDeportista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArquetipoReferenteRepository extends JpaRepository<ArquetipoReferente, Long> {

    List<ArquetipoReferente> findByRama(PerfilDeportista.Rama rama);
}
