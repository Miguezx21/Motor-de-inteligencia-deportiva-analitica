package com.jempe.admin;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.PruebaService;
import com.jempe.admin.service.ResultadoForm;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Fase 3A - Pruebas fisicas: catalogo, resultados, pendientes y "repetir".
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class PruebasFisicasTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L + 2_000_000L);

    @Autowired private MockMvc mvc;
    @Autowired private PruebaService pruebaService;
    @Autowired private PruebaFisicaRepository pruebaRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void elCatalogoTraeLasDosPruebasPropuestas() {
        assertThat(pruebaService.catalogo()).extracting(PruebaFisica::getNombre)
                .contains("Cooper adaptado (12 min)", "200 m lanzado");
    }

    @Test
    void unAtletaNuevoTieneLasPruebasObligatoriasPendientes() {
        Atleta a = nuevoAtleta();
        assertThat(pruebaService.pendientes(a.getId())).extracting(PruebaFisica::getNombre)
                .contains("Cooper adaptado (12 min)", "200 m lanzado");
    }

    @Test
    void registrarElResultadoQuitaLaPruebaDePendientes() {
        Atleta a = nuevoAtleta();
        PruebaFisica sprint = prueba("200 m lanzado");

        pruebaService.registrarResultado(a.getId(), resultado(sprint, 21.4), "entrenador-test");

        assertThat(pruebaService.pendientes(a.getId())).extracting(PruebaFisica::getNombre)
                .doesNotContain("200 m lanzado")
                .contains("Cooper adaptado (12 min)");
    }

    @Test
    void pedirRepetirLaVuelveAPonerPendienteHastaElNuevoResultado() throws Exception {
        Atleta a = nuevoAtleta();
        PruebaFisica sprint = prueba("200 m lanzado");
        pruebaService.registrarResultado(a.getId(), resultado(sprint, 21.4), "entrenador-test");
        Thread.sleep(5); // el pedido ocurre despues del resultado

        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/repetir").with(csrf())
                        .with(user("entrenador-test").roles("ENTRENADOR"))
                        .param("pruebaId", sprint.getId().toString()))
           .andExpect(redirectedUrl("/seguimiento/atleta/" + a.getId()));
        assertThat(pruebaService.pendientes(a.getId())).extracting(PruebaFisica::getNombre)
                .contains("200 m lanzado");

        Thread.sleep(5);
        pruebaService.registrarResultado(a.getId(), resultado(sprint, 21.1), "entrenador-test");
        assertThat(pruebaService.pendientes(a.getId())).extracting(PruebaFisica::getNombre)
                .doesNotContain("200 m lanzado");
    }

    @Test
    void elEntrenadorRegistraUnResultadoDesdeSeguimiento() throws Exception {
        Atleta a = nuevoAtleta();
        PruebaFisica cooper = prueba("Cooper adaptado (12 min)");

        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/resultado").with(csrf())
                        .with(user("entrenador-test").roles("ENTRENADOR"))
                        .param("pruebaId", cooper.getId().toString())
                        .param("fecha", LocalDate.now().toString())
                        .param("valor", "3150")
                        .param("fcMedia", "168")
                        .param("fcMax", "189"))
           .andExpect(redirectedUrl("/seguimiento/atleta/" + a.getId()));

        assertThat(pruebaService.resultados(a.getId()))
                .anySatisfy(r -> assertThat(r.valor()).isEqualTo(3150.0));
    }

    @Test
    void elAtletaVeSusPruebasPendientesEnSuPerfil() throws Exception {
        Atleta a = nuevoAtleta();
        String usuario = cuentaDeportista(a);
        mvc.perform(post("/mi-perfil").with(csrf()).with(user(usuario).roles("DEPORTISTA"))
                .param("rama", "VARONES").param("tallaCm", "170").param("pesoKg", "60")
                .param("estadoActual", "DISPONIBLE").param("modalidadPreferida", "FONDO"));

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Pendientes")))
           .andExpect(content().string(containsString("200 m lanzado")))
           .andExpect(content().string(containsString("Varones")));
    }

    @Test
    @WithMockUser(username = "entrenador-test", roles = "ENTRENADOR")
    void elEntrenadorCreaUnaPruebaNueva() throws Exception {
        String nombre = "300 m contrarreloj " + SECUENCIA.incrementAndGet();
        mvc.perform(post("/pruebas/guardar").with(csrf())
                        .param("nombre", nombre)
                        .param("capacidad", "ANAEROBICA")
                        .param("unidad", "s")
                        .param("mayorEsMejor", "false")
                        .param("obligatoria", "false")
                        .param("activa", "true")
                        .param("protocolo", "Salida detenida, 300 m cronometrados."))
           .andExpect(redirectedUrl("/pruebas"));
        assertThat(pruebaService.catalogo()).extracting(PruebaFisica::getNombre).contains(nombre);
    }

    @Test
    @WithMockUser(username = "entrenador-test", roles = "ENTRENADOR")
    void noSePuedenRepetirNombresDePrueba() throws Exception {
        mvc.perform(post("/pruebas/guardar").with(csrf())
                        .param("nombre", "200 m lanzado")
                        .param("capacidad", "ANAEROBICA")
                        .param("unidad", "s")
                        .param("mayorEsMejor", "false")
                        .param("obligatoria", "true")
                        .param("activa", "true")
                        .param("protocolo", "Duplicada"))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Ya existe una prueba con ese nombre")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void elAdminNoAdministraPruebas() throws Exception {
        mvc.perform(get("/pruebas")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "DEPORTISTA")
    void unDeportistaNoAdministraPruebas() throws Exception {
        mvc.perform(get("/pruebas")).andExpect(status().isForbidden());
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private PruebaFisica prueba(String nombre) {
        return pruebaRepo.findAll().stream().filter(p -> p.getNombre().equals(nombre)).findFirst().orElseThrow();
    }

    private ResultadoForm resultado(PruebaFisica p, double valor) {
        ResultadoForm f = new ResultadoForm();
        f.setPruebaId(p.getId());
        f.setFecha(LocalDate.now());
        f.setValor(valor);
        return f;
    }

    private Atleta nuevoAtleta() {
        long n = SECUENCIA.incrementAndGet();
        Atleta a = new Atleta();
        a.setCedula(String.format("%010d", 7_000_000_000L + n));
        a.setNombre("Atleta" + n);
        a.setApellido("Prueba");
        a.setFechaNacimiento(LocalDate.now().minusYears(19));
        a.setActivo(true);
        a.setCategoria(categoriaRepo.findByNombre("Mayores").orElseThrow());
        return atletaRepo.save(a);
    }

    private String cuentaDeportista(Atleta a) {
        Usuario u = new Usuario();
        u.setUsername("deportista" + SECUENCIA.incrementAndGet());
        u.setPasswordHash(passwordEncoder.encode("claveSegura1"));
        u.setRol(Rol.DEPORTISTA);
        u.setAtleta(a);
        return usuarioRepo.save(u).getUsername();
    }
}
