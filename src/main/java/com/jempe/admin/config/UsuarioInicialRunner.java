package com.jempe.admin.config;

import com.jempe.admin.entity.Rol;
import com.jempe.admin.entity.Usuario;
import com.jempe.admin.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Migra los 2 usuarios que antes vivian en memoria a la tabla "usuario".
 *
 * Solo actua cuando la tabla esta VACIA (primer arranque despues de V2).
 * Toma usuario y contrasena de las mismas variables de entorno de siempre
 * (ADMIN_USER / ADMIN_PASSWORD / ENTRENADOR_USER / ENTRENADOR_PASSWORD),
 * asi que el login no cambia. Desde ese momento las contrasenas viven
 * cifradas en la base: cambiar esas variables ya no tiene efecto.
 */
@Slf4j
@Component
@Order(0)
@RequiredArgsConstructor
public class UsuarioInicialRunner implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.user}")
    private String adminUser;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.entrenador.user}")
    private String entrenadorUser;

    @Value("${app.entrenador.password}")
    private String entrenadorPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        crear(adminUser, adminPassword, Rol.ADMIN);
        crear(entrenadorUser, entrenadorPassword, Rol.ENTRENADOR);
        log.info("UsuarioInicialRunner: usuarios iniciales migrados a la tabla 'usuario' (ADMIN y ENTRENADOR).");
    }

    private void crear(String username, String passwordPlano, Rol rol) {
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setPasswordHash(passwordEncoder.encode(passwordPlano));
        u.setRol(rol);
        u.setActivo(true);
        usuarioRepository.save(u);
    }
}
