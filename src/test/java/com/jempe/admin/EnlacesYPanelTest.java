package com.jempe.admin;

import com.jempe.admin.entity.Entrenador;
import com.jempe.admin.repository.EntrenadorRepository;
import com.jempe.admin.repository.UsuarioRepository;
import com.jempe.admin.service.InvitacionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Enlaces de invitacion de un solo uso por persona y detalles del panel.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class EnlacesYPanelTest {

    @Autowired private MockMvc mvc;
    @Autowired private InvitacionService invitacionService;
    @Autowired private EntrenadorRepository entrenadorRepo;
    @Autowired private UsuarioRepository usuarioRepo;

    @Test
    void siSeInvitoDosVecesAlActivarUnEnlaceElOtroDejaDeServir() throws Exception {
        Entrenador e = nuevoEntrenador();
        String primero = token(invitacionService.invitarEntrenador(e.getId(), "admin").enlace());
        String segundo = token(invitacionService.invitarEntrenador(e.getId(), "admin").enlace());
        String usuario = "entre" + ThreadLocalRandom.current().nextInt(1_000_000);

        mvc.perform(post("/invitacion/" + primero).with(csrf())
                        .param("username", usuario)
                        .param("password", "claveSegura1")
                        .param("confirmacion", "claveSegura1"))
           .andExpect(redirectedUrl("/login?activada"));

        // Ninguno de los dos enlaces vuelve a abrir el formulario de activacion
        mvc.perform(get("/invitacion/" + primero)).andExpect(view().name("acceso/enlace-invalido"));
        mvc.perform(get("/invitacion/" + segundo)).andExpect(view().name("acceso/enlace-invalido"));

        // Y el segundo enlace no permite crear otra cuenta para la misma persona
        mvc.perform(post("/invitacion/" + segundo).with(csrf())
                        .param("username", usuario + "b")
                        .param("password", "claveSegura1")
                        .param("confirmacion", "claveSegura1"))
           .andExpect(view().name("acceso/enlace-invalido"));
        assertThat(usuarioRepo.existsByUsernameIgnoreCase(usuario + "b")).isFalse();
    }

    @Test
    void elTituloDeLaPestanaEsTextoYNoCodigo() throws Exception {
        mvc.perform(get("/dashboard").with(user("admin").roles("ADMIN")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Dashboard — JEMPE Admin</title>")))
           .andExpect(content().string(not(containsString("th:fragment"))));
    }

    @Test
    void lasTarjetasDelPanelAbrenSuSeccion() throws Exception {
        mvc.perform(get("/dashboard").with(user("alexis").roles("ENTRENADOR")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("class=\"stat-card\" href=\"/atletas\"")))
           .andExpect(content().string(containsString("href=\"/sesiones\"")));
    }

    private Entrenador nuevoEntrenador() {
        Entrenador e = new Entrenador();
        e.setCedula(String.format("%010d", 7_000_000_000L + ThreadLocalRandom.current().nextInt(1_000_000_000)));
        e.setNombre("Entrenador");
        e.setApellido("Prueba");
        e.setActivo(true);
        return entrenadorRepo.save(e);
    }

    private static String token(String enlace) {
        return enlace.substring(enlace.lastIndexOf('/') + 1);
    }
}
