package com.jempe.admin;

import com.jempe.admin.entity.Rol;
import com.jempe.admin.entity.Usuario;
import com.jempe.admin.repository.UsuarioRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fase 1a - Usuarios en base de datos y minimo privilegio por rol.
 * Cada test comprueba UNA regla de la matriz de permisos.
 * 200 = puede entrar, 403 = prohibido, 3xx = lo manda al login.
 */
@SpringBootTest
// print = NONE: MockMvc no imprime el modelo completo (evita tocar relaciones perezosas)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class SeguridadPorRolTest {

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private com.jempe.admin.repository.CategoriaRepository categoriaRepository;
    @Value("${app.admin.user}") private String adminUser;

    // ── Usuarios en la tabla "usuario" ────────────────────────────────────────

    @Test
    void soloSeCreaElAdminInicialConContrasenaCifrada() {
        assertThat(usuarioRepository.findByUsernameIgnoreCase(adminUser))
                .hasValueSatisfying(u -> assertThat(u.getRol()).isEqualTo(Rol.ADMIN));
        // El entrenador ya NO se crea solo: toda cuenta ENTRENADOR viene de una
        // invitacion y por eso siempre esta vinculada a su ficha de entrenador.
        assertThat(usuarioRepository.findAll())
                .noneMatch(u -> u.getRol() == Rol.ENTRENADOR && u.getEntrenador() == null);
        // BCrypt siempre empieza con "$2": nunca se guarda en texto plano
        List<Usuario> usuarios = usuarioRepository.findAll();
        assertThat(usuarios).allSatisfy(u ->
                assertThat(u.getPasswordHash()).startsWith("$2"));
    }

    @Test
    void elAdminEntraConSuContrasenaDesdeLaBase() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("jempe2024"))
           .andExpect(authenticated().withRoles("ADMIN"));
    }

    @Test
    void unaContrasenaIncorrectaNoEntra() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("incorrecta"))
           .andExpect(unauthenticated());
    }

    @Test
    void sinIniciarSesionTeMandaAlLogin() throws Exception {
        mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
    }

    // ── ADMIN ────────────────────────────────────────────────────────────────

    @Nested
    @WithMockUser(roles = "ADMIN")
    class ComoAdmin {
        @Test void gestionaAtletas() throws Exception {
            mvc.perform(get("/atletas/nuevo")).andExpect(status().isOk());
        }
        @Test void veLosAtletasDeUnaCategoria() throws Exception {
            Long id = categoriaRepository.findByNombre("Juvenil").orElseThrow().getId();
            mvc.perform(get("/categorias/" + id)).andExpect(status().isOk());
        }
        @Test void noPuedeCrearCategorias() throws Exception {
            mvc.perform(get("/categorias/nueva")).andExpect(status().isForbidden());
        }
        @Test void veElListadoDeSesiones() throws Exception {
            mvc.perform(get("/sesiones")).andExpect(status().isOk());
        }
        @Test void noCreaSesiones() throws Exception {
            mvc.perform(get("/sesiones/nueva")).andExpect(status().isForbidden());
        }
        @Test void unaRutaNoDeclaradaEstaProhibida() throws Exception {
            mvc.perform(get("/ruta-que-no-existe")).andExpect(status().isForbidden());
        }
    }

    // ── ENTRENADOR ───────────────────────────────────────────────────────────

    @Nested
    @WithMockUser(roles = "ENTRENADOR")
    class ComoEntrenador {
        @Test void veElListadoDeAtletas() throws Exception {
            mvc.perform(get("/atletas")).andExpect(status().isOk());
        }
        @Test void noVeBotonesDeGestionDeAtletas() throws Exception {
            mvc.perform(get("/atletas"))
               .andExpect(content().string(not(containsString("/atletas/nuevo"))));
        }
        @Test void noCreaAtletas() throws Exception {
            mvc.perform(get("/atletas/nuevo")).andExpect(status().isForbidden());
        }
        @Test void noGestionaCategorias() throws Exception {
            mvc.perform(get("/categorias/nueva")).andExpect(status().isForbidden());
        }
        @Test void gestionaSesiones() throws Exception {
            mvc.perform(get("/sesiones/nueva")).andExpect(status().isOk());
        }
    }

    // ── PADRE ────────────────────────────────────────────────────────────────

    @Nested
    @WithMockUser(roles = "PADRE")
    class ComoPadre {
        @Test void entraAlDashboardSinEstadisticasDelClub() throws Exception {
            mvc.perform(get("/dashboard"))
               .andExpect(status().isOk())
               .andExpect(content().string(not(containsString("stat-card"))));
        }
        @Test void noVeElListadoDeAtletas() throws Exception {
            mvc.perform(get("/atletas")).andExpect(status().isForbidden());
        }
        @Test void noVeOtrosPadres() throws Exception {
            mvc.perform(get("/padres")).andExpect(status().isForbidden());
        }
    }

    // ── DEPORTISTA ───────────────────────────────────────────────────────────

    @Nested
    @WithMockUser(roles = "DEPORTISTA")
    class ComoDeportista {
        @Test void entraAlDashboard() throws Exception {
            mvc.perform(get("/dashboard")).andExpect(status().isOk());
        }
        @Test void noVeSesionesDelClub() throws Exception {
            mvc.perform(get("/sesiones")).andExpect(status().isForbidden());
        }
        @Test void noVeAtletas() throws Exception {
            mvc.perform(get("/atletas")).andExpect(status().isForbidden());
        }
    }
}
