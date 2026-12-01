package com.jempe.admin.repository;

import com.jempe.admin.entity.TokenAcceso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TokenAccesoRepository extends JpaRepository<TokenAcceso, Long> {

    Optional<TokenAcceso> findByTokenHashAndTipo(String tokenHash, TokenAcceso.Tipo tipo);
}
