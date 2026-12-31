package com.jempe.admin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.util.matcher.RegexRequestMatcher;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad de jempe-admin con politica de MINIMO PRIVILEGIO.
 *
 * Los usuarios se cargan desde la tabla "usuario" (UsuarioDetailsService).
 * Las reglas se evaluan de arriba hacia abajo: gana la PRIMERA que coincide.
 * Lo que no esta permitido explicitamente queda denegado (denyAll al final).
 *
 * Matriz actual (Fase 2):
 *   Recurso        | ADMIN            | ENTRENADOR       | PADRE | DEPORTISTA
 *   Categorias     | ver (fijas)      | ver (fijas)      |   -   |    -
 *   Entrenadores   | ver + gestionar  | ver              |   -   |    -
 *   Padres/Tutores | ver + gestionar  | ver              |   -   |    -
 *   Atletas        | ver + gestionar  | ver              |   -   |    -
 *   Sesiones       | ver              | ver + gestionar  |   -   |    -
 *   Seguimiento    |   -              | ver + medir      |   -   |    -
 *   Pruebas (cat.) |   -              | gestionar        |   -   |    -
 *   Perfil patin.  |   -              | ve + aprueba     | si aprobado | si aprobado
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

    /**
     * Despues del login cada rol cae en SU pantalla:
     * DEPORTISTA -> Mi perfil (la primera vez, a completarlo), PADRE -> Mi familia,
     * ADMIN y ENTRENADOR -> Dashboard.
     */
    private AuthenticationSuccessHandler destinoSegunRol() {
        return (request, response, authentication) -> {
            String destino = "/dashboard";
            for (GrantedAuthority a : authentication.getAuthorities()) {
                if ("ROLE_DEPORTISTA".equals(a.getAuthority())) destino = "/mi-perfil";
                if ("ROLE_PADRE".equals(a.getAuthority()))      destino = "/mi-familia";
            }
            response.sendRedirect(request.getContextPath() + destino);
        };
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

                // Categorias: catalogo fijo, solo lectura (ver cada una con sus atletas)
                .requestMatchers(HttpMethod.GET, "/categorias").hasAnyRole(ADMIN, ENTRENADOR)
                .requestMatchers(new RegexRequestMatcher("^/categorias/\\d+$", "GET")).hasAnyRole(ADMIN, ENTRENADOR)
                .requestMatchers("/categorias/**").denyAll()

                // Personas: ADMIN gestiona, ENTRENADOR solo consulta el listado
                .requestMatchers(HttpMethod.GET, "/entrenadores", "/padres", "/atletas")
                    .hasAnyRole(ADMIN, ENTRENADOR)
                .requestMatchers("/entrenadores/**", "/padres/**", "/atletas/**")
                    .hasRole(ADMIN)

                // Sesiones: ENTRENADOR gestiona, ADMIN solo consulta el listado
                .requestMatchers(HttpMethod.GET, "/sesiones").hasAnyRole(ADMIN, ENTRENADOR)
                .requestMatchers("/sesiones/**").hasRole(ENTRENADOR)

                // API interna usada por los formularios
                .requestMatchers("/api/**").hasAnyRole(ADMIN, ENTRENADOR)

                // Cuentas de acceso: solo ADMIN
                .requestMatchers("/usuarios", "/usuarios/**").hasRole(ADMIN)

                // Seguimiento (perfil, mediciones, datos sensibles): solo ENTRENADOR
                .requestMatchers("/seguimiento", "/seguimiento/**").hasRole(ENTRENADOR)
                .requestMatchers("/pruebas", "/pruebas/**").hasRole(ENTRENADOR)
                .requestMatchers("/bienestar", "/bienestar/**").hasRole(ENTRENADOR)
                .requestMatchers("/plantillas", "/plantillas/**").hasRole(ENTRENADOR)

                // Espacio propio: cada uno solo ve lo suyo (verificado tambien en MiEspacioService)
                .requestMatchers("/mi-familia", "/mi-familia/**").hasRole("PADRE")
                .requestMatchers("/mi-perfil", "/mi-perfil/**").hasRole("DEPORTISTA")
                .requestMatchers("/mi-bienestar", "/mi-bienestar/**").hasRole("DEPORTISTA")

                // Todos los roles autenticados
                .requestMatchers("/", "/dashboard").authenticated()

                // Todo lo demas: prohibido
                .anyRequest().denyAll()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(destinoSegunRol())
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
