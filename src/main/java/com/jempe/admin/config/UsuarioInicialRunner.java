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
 * Crea al ADMINISTRADOR inicial, la unica cuenta que existe al arrancar.
 * Todas las demas (entrenadores, padres, deportistas) se crean por invitacion
 * desde la pantalla Usuarios.
 *
 * Solo actua si todavia no hay ningun ADMIN. Toma usuario y contrasena de
 * ADMIN_USER / ADMIN_PASSWORD; despues la contrasena vive cifrada en la base
 * y cambiar esas variables ya no tiene efecto.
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

    @Value("${app.admin.password:}")
    private String adminPassword;

    /** Opcional (ADMIN_CORREO): para que el ADMIN tambien pueda recuperar su contrasena. */
    @Value("${app.admin.correo:}")
    private String adminCorreo;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByRol(Rol.ADMIN)) {
            completarCorreoDelAdmin();
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "No existe ningún ADMIN y falta la variable ADMIN_PASSWORD para crearlo.");
        }
        Usuario admin = new Usuario();
        admin.setUsername(adminUser);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRol(Rol.ADMIN);
        admin.setActivo(true);
        admin.setCorreo(adminCorreo.isBlank() ? null : adminCorreo.trim());
        usuarioRepository.save(admin);
        log.info("UsuarioInicialRunner: administrador inicial '{}' creado.", adminUser);
    }

    /** Si el ADMIN ya existia sin correo y ahora se definio ADMIN_CORREO, se lo asigna. */
    private void completarCorreoDelAdmin() {
        if (adminCorreo.isBlank()) {
            return;
        }
        usuarioRepository.findByUsernameIgnoreCase(adminUser)
                .filter(u -> u.getRol() == Rol.ADMIN && (u.getCorreo() == null || u.getCorreo().isBlank()))
                .ifPresent(u -> u.setCorreo(adminCorreo.trim()));
    }
}
