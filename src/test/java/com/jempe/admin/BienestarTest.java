package com.jempe.admin;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.BienestarService;
import com.jempe.admin.service.Semaforo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fase 4B - Bienestar diario (Hooper).
 * Reglas: el deportista reporta una vez al dia (editable, no duplica); el
 * semaforo sale del promedio pero una respuesta <=2 impide el verde; cada rol
 * ve solo lo suyo.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class BienestarTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L + 700_000L);

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PadreTutorRepository padreRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private BienestarDiarioRepository bienestarRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    // ── La regla del semaforo (prueba pura, sin base de datos) ────────────────

    @Test
    void cuatroEstrellasAltasDanVerde() {
        assertThat(BienestarService.semaforo(5, 5, 5, 5)).isEqualTo(Semaforo.VERDE);
        assertThat(BienestarService.semaforo(4, 4, 4, 4)).isEqualTo(Semaforo.VERDE);
    }

    @Test
    void unaSolaRespuestaBajaImpideElVerde() {
        // Promedio 4.25, pero los musculos en 2: no puede ser verde.
        assertThat(BienestarService.semaforo(5, 5, 2, 5)).isEqualTo(Semaforo.AMARILLO);
    }

    @Test
    void promedioMedioDaAmarilloYPromedioBajoDaRojo() {
        assertThat(BienestarService.semaforo(3, 3, 3, 3)).isEqualTo(Semaforo.AMARILLO); // 3.0
        assertThat(BienestarService.semaforo(2, 2, 2, 2)).isEqualTo(Semaforo.ROJO);     // 2.0
        assertThat(BienestarService.semaforo(3, 3, 2, 2)).isEqualTo(Semaforo.ROJO);     // 2.5
    }

    // ── Un reporte por dia: editar no duplica ─────────────────────────────────

    @Test
    void reportarDosVecesElMismoDiaActualizaLaMismaFila() throws Exception {
        Atleta a = nuevoAtleta();
        String usuario = cuentaDeportista(a);

        enviar(usuario, 5, 5, 5, 5).andExpect(redirectedUrl("/mi-bienestar"));
        enviar(usuario, 2, 2, 2, 2).andExpect(redirectedUrl("/mi-bienestar"));

        long filas = bienestarRepo.findAll().stream()
                .filter(b -> b.getAtleta().getId().equals(a.getId())).count();
        assertThat(filas).isEqualTo(1);
        BienestarDiario hoy = bienestarRepo.findByAtletaIdAndFecha(a.getId(), LocalDate.now()).orElseThrow();
        assertThat(hoy.getSueno()).isEqualTo(2); // quedo el ultimo envio
    }

    // ── Visibilidad por rol ───────────────────────────────────────────────────

    @Test
    void elDeportistaRegistraYVeSuFormulario() throws Exception {
        Atleta a = nuevoAtleta();
        String usuario = cuentaDeportista(a);
        mvc.perform(get("/mi-bienestar").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(status().isOk());
        enviar(usuario, 4, 4, 4, 4).andExpect(redirectedUrl("/mi-bienestar"));
    }

    @Test
    void soloElEntrenadorVeElSemaforoDelDia() throws Exception {
        mvc.perform(get("/bienestar").with(user("ent").roles("ENTRENADOR"))).andExpect(status().isOk());
        mvc.perform(get("/bienestar").with(user("adm").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/bienestar").with(user("pad").roles("PADRE"))).andExpect(status().isForbidden());
    }

    @Test
    void nadieMasPuedeAbrirElReporteDelDeportista() throws Exception {
        mvc.perform(get("/mi-bienestar").with(user("ent").roles("ENTRENADOR"))).andExpect(status().isForbidden());
        mvc.perform(get("/mi-bienestar").with(user("pad").roles("PADRE"))).andExpect(status().isForbidden());
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private org.springframework.test.web.servlet.ResultActions enviar(
            String usuario, int s, int e, int m, int an) throws Exception {
        return mvc.perform(post("/mi-bienestar").with(csrf()).with(user(usuario).roles("DEPORTISTA"))
                .param("sueno", String.valueOf(s))
                .param("energia", String.valueOf(e))
                .param("musculos", String.valueOf(m))
                .param("animo", String.valueOf(an)));
    }

    private long n() { return SECUENCIA.incrementAndGet(); }
    private String cedula() { return String.format("%010d", 8_000_000_000L + n()); }

    private PadreTutor nuevoPadre() {
        PadreTutor p = new PadreTutor();
        p.setCedula(cedula());
        p.setNombre("Padre" + n());
        p.setApellido("Prueba");
        p.setCorreo("padre" + n() + "@example.com");
        p.setConsentimientoDatos(true);
        return padreRepo.save(p);
    }

    private Atleta nuevoAtleta() {
        Atleta a = new Atleta();
        a.setCedula(cedula());
        a.setNombre("Atleta" + n());
        a.setApellido("Prueba");
        a.setFechaNacimiento(LocalDate.now().minusYears(14));
        a.setActivo(true);
        a.setCategoria(categoriaRepo.findAll().stream().findFirst().orElseThrow());
        a.setPadreTutor(nuevoPadre());
        return atletaRepo.save(a);
    }

    private String cuentaDeportista(Atleta atleta) {
        Usuario u = new Usuario();
        u.setUsername("deportista" + n());
        u.setPasswordHash(passwordEncoder.encode("claveSegura1"));
        u.setRol(Rol.DEPORTISTA);
        u.setAtleta(atleta);
        return usuarioRepo.save(u).getUsername();
    }
}
