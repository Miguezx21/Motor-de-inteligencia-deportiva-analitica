package com.jempe.admin.repository;

import com.jempe.admin.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByRol(com.jempe.admin.entity.Rol rol);

    List<Usuario> findAllByCorreoIgnoreCaseAndActivoTrue(String correo);

    boolean existsByPadreTutorId(Long padreTutorId);

    boolean existsByAtletaId(Long atletaId);

    boolean existsByEntrenadorId(Long entrenadorId);

    List<Usuario> findAllByOrderByRolAscUsernameAsc();
}
