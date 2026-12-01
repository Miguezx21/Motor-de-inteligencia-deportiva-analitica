package com.jempe.admin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad de jempe-admin con politica de MINIMO PRIVILEGIO.
 *
 * Los usuarios se cargan desde la tabla "usuario" (UsuarioDetailsService).
 * Las reglas se evaluan de arriba hacia abajo: gana la PRIMERA que coincide.
 * Lo que no esta permitido explicitamente queda denegado (denyAll al final).
 *
 * Matriz actual (Fase 1b):
 *   Recurso        | ADMIN            | ENTRENADOR       | PADRE | DEPORTISTA
 *   Categorias     | ver + gestionar  | ver              |   -   |    -
 *   Entrenadores   | ver + gestionar  | ver              |   -   |    -
 *   Padres/Tutores | ver + gestionar  | ver              |   -   |    -
 *   Atletas        | ver + gestionar  | ver              |   -   |    -
 *   Sesiones       | ver              | ver + gestionar  |   -   |    -
 *   Usuarios       | gestionar        |   -              |   -   |    -
 *   Mi familia     |   -              |   -              | sus hijos |  -
 *   Mi perfil      |   -              |   -              |   -   | el suyo
 *   Dashboard      | si               | si               |  si   |   si
 * Publico: login, activar invitacion y recuperar contrasena.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String ENTRENADOR = "ENTRENADOR";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Publico: estilos, imagenes, login y pagina de error
                .requestMatchers("/css/**", "/js/**", "/img/**", "/images/**").permitAll()
                .requestMatchers("/login", "/error").permitAll()
                // Activar cuenta con invitacion y recuperar contrasena (enlaces de un solo uso)
                .requestMatchers("/invitacion/**", "/recuperar", "/recuperar/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll() // solo existe en el perfil local

                // Configuracion y personas: ADMIN gestiona, ENTRENADOR solo consulta el listado
                .requestMatchers(HttpMethod.GET, "/categorias", "/entrenadores", "/padres", "/atletas")
                    .hasAnyRole(ADMIN, ENTRENADOR)
                .requestMatchers("/categorias/**", "/entrenadores/**", "/padres/**", "/atletas/**")
                    .hasRole(ADMIN)

                // Sesiones: ENTRENADOR gestiona, ADMIN solo consulta el listado
                .requestMatchers(HttpMethod.GET, "/sesiones").hasAnyRole(ADMIN, ENTRENADOR)
                .requestMatchers("/sesiones/**").hasRole(ENTRENADOR)

                // API interna usada por los formularios
                .requestMatchers("/api/**").hasAnyRole(ADMIN, ENTRENADOR)

                // Cuentas de acceso: solo ADMIN
                .requestMatchers("/usuarios", "/usuarios/**").hasRole(ADMIN)

                // Espacio propio: cada uno solo ve lo suyo (verificado tambien en MiEspacioService)
                .requestMatchers("/mi-familia", "/mi-familia/**").hasRole("PADRE")
                .requestMatchers("/mi-perfil").hasRole("DEPORTISTA")

                // Todos los roles autenticados
                .requestMatchers("/", "/dashboard").authenticated()

                // Todo lo demas: prohibido
                .anyRequest().denyAll()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard", true)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**")
            )
            .headers(headers -> headers
                .frameOptions(fo -> fo.sameOrigin())
            );
        return http.build();
    }
}
