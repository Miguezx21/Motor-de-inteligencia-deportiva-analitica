package com.jempe.admin;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Fase 2 - Perfil del deportista e historial de mediciones.
 * Reglas: el atleta completa su perfil al entrar; el entrenador registra
 * mediciones y decide si el atleta ve sus datos sensibles; el padre ve los de
 * su hijo; el ADMIN no ve nada de esto.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class PerfilYMedicionesTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L + 500_000L);

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PadreTutorRepository padreRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private PerfilDeportistaRepository perfilRepo;
    @Autowired private MedicionBiometricaRepository medicionRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    // ── DEPORTISTA: primer ingreso y autorreporte ────────────────────────────

    @Test
    void alIniciarSesionElDeportistaVaASuPerfil() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);

        mvc.perform(formLogin("/login").user(usuario).password("claveSegura1"))
           .andExpect(redirectedUrl("/mi-perfil"));
    }

    @Test
    void laPrimeraVezVeElFormularioParaCompletarSuPerfil() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Completa tu perfil")));
    }

    @Test
    void guardarSuPerfilCreaElAutorreporteYUnaMedicion() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);

        enviarAutorreporte(usuario, "162", "52.5")
           .andExpect(redirectedUrl("/mi-perfil"));

        PerfilDeportista p = perfilRepo.findByAtletaId(a.getId()).orElseThrow();
        assertThat(p.getModalidadPreferida()).isEqualTo(PerfilDeportista.Modalidad.VELOCIDAD);
        List<MedicionBiometrica> ms = medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(a.getId());
        assertThat(ms).hasSize(1);
        assertThat(ms.get(0).getOrigen()).isEqualTo(MedicionBiometrica.Origen.AUTOREPORTE);
        assertThat(ms.get(0).getPesoKg()).isEqualTo(52.5);
    }

    @Test
    void corregirElMismoDiaNoDuplicaLaMedicion() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);

        enviarAutorreporte(usuario, "162", "52.5");
        enviarAutorreporte(usuario, "162", "53.0");

        List<MedicionBiometrica> ms = medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(a.getId());
        assertThat(ms).hasSize(1);
        assertThat(ms.get(0).getPesoKg()).isEqualTo(53.0);
    }

    @Test
    void unaTallaFueraDeRangoSeRechaza() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);

        enviarAutorreporte(usuario, "1.62", "52.5")   // metros en vez de centimetros
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("centímetros")));
        assertThat(perfilRepo.findByAtletaId(a.getId())).isEmpty();
    }

    // ── ENTRENADOR: mediciones y datos sensibles ─────────────────────────────

    @Test
    @WithMockUser(username = "entrenador-test", roles = "ENTRENADOR")
    void elEntrenadorRegistraUnaMedicionConDatosSensibles() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());

        registrarMedicionSensible(a)
           .andExpect(redirectedUrl("/seguimiento/atleta/" + a.getId()));

        MedicionBiometrica m = medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(a.getId()).get(0);
        assertThat(m.getOrigen()).isEqualTo(MedicionBiometrica.Origen.ENTRENADOR);
        assertThat(m.getGrasaPct()).isEqualTo(17.4);
        assertThat(m.getRegistradoPor()).isEqualTo("entrenador-test");
    }

    @Test
    void elDeportistaNoVeSusDatosSensiblesHastaQueElEntrenadorLoHabilite() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);
        enviarAutorreporte(usuario, "162", "52.5");
        registrarMedicionSensibleComo(a, "entrenador-test");

        // Oculto por defecto
        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(status().isOk())
           .andExpect(content().string(not(containsString("% grasa"))))
           .andExpect(content().string(not(containsString("17.4"))));

        // El entrenador lo habilita
        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/visibilidad").with(csrf())
                        .with(user("entrenador-test").roles("ENTRENADOR"))
                        .param("visible", "true"))
           .andExpect(status().is3xxRedirection());

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(content().string(containsString("% grasa")))
           .andExpect(content().string(containsString("17.4")));
    }

    @Test
    void elPadreVeLasMedicionesCompletasDeSuHijo() throws Exception {
        PadreTutor padre = nuevoPadre();
        Atleta hijo = nuevoAtleta(padre);
        String usuarioPadre = cuenta(Rol.PADRE, null, padre);
        registrarMedicionSensibleComo(hijo, "entrenador-test");

        mvc.perform(get("/mi-familia/atleta/" + hijo.getId()).with(user(usuarioPadre).roles("PADRE")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("17.4")));
    }

    @Test
    void elPadreNoPuedeEditarElPerfilDeSuHijo() throws Exception {
        PadreTutor padre = nuevoPadre();
        String usuarioPadre = cuenta(Rol.PADRE, null, padre);

        mvc.perform(get("/mi-perfil/editar").with(user(usuarioPadre).roles("PADRE")))
           .andExpect(status().isForbidden());
    }

    // ── Lo que NO pueden hacer ───────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    void elAdminNoEntraASeguimiento() throws Exception {
        mvc.perform(get("/seguimiento")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void laFichaDelAtletaYaNoTienePesoNiTalla() throws Exception {
        mvc.perform(get("/atletas/nuevo"))
           .andExpect(status().isOk())
           .andExpect(content().string(not(containsString("Peso"))))
           .andExpect(content().string(not(containsString("Talla"))));
    }

    @Test
    void unDeportistaNoPuedeRegistrarMediciones() throws Exception {
        Atleta a = nuevoAtleta(nuevoPadre());
        String usuario = cuenta(Rol.DEPORTISTA, a, null);

        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/visibilidad").with(csrf())
                        .with(user(usuario).roles("DEPORTISTA"))
                        .param("visible", "true"))
           .andExpect(status().isForbidden());
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private org.springframework.test.web.servlet.ResultActions enviarAutorreporte(
            String usuario, String talla, String peso) throws Exception {
        return mvc.perform(post("/mi-perfil").with(csrf()).with(user(usuario).roles("DEPORTISTA"))
                .param("tallaCm", talla)
                .param("pesoKg", peso)
                .param("rama", "DAMAS")
                .param("estadoActual", "DISPONIBLE")
                .param("modalidadPreferida", "VELOCIDAD")
                .param("objetivoCorto", "Bajar mi tiempo en 300 m"));
    }

    private org.springframework.test.web.servlet.ResultActions registrarMedicionSensible(Atleta a) throws Exception {
        return mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/medicion").with(csrf())
                .param("fecha", LocalDate.now().toString())
                .param("metodo", "BIOIMPEDANCIA")
                .param("pesoKg", "52.0")
                .param("masaMuscularKg", "24.3")
                .param("grasaPct", "17.4"));
    }

    private void registrarMedicionSensibleComo(Atleta a, String entrenador) throws Exception {
        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/medicion").with(csrf())
                        .with(user(entrenador).roles("ENTRENADOR"))
                        .param("fecha", LocalDate.now().toString())
                        .param("metodo", "BIOIMPEDANCIA")
                        .param("pesoKg", "52.0")
                        .param("masaMuscularKg", "24.3")
                        .param("grasaPct", "17.4"))
           .andExpect(status().is3xxRedirection());
    }

    private long n() {
        return SECUENCIA.incrementAndGet();
    }

    private String cedula() {
        return String.format("%010d", 8_000_000_000L + n());
    }

    private PadreTutor nuevoPadre() {
        PadreTutor p = new PadreTutor();
        p.setCedula(cedula());
        p.setNombre("Padre" + n());
        p.setApellido("Prueba");
        p.setCorreo("padre" + n() + "@example.com");
        p.setConsentimientoDatos(true);
        return padreRepo.save(p);
    }

    private Atleta nuevoAtleta(PadreTutor padre) {
        Atleta a = new Atleta();
        a.setCedula(cedula());
        a.setNombre("Atleta" + n());
        a.setApellido("Prueba");
        a.setFechaNacimiento(LocalDate.now().minusYears(14));
        a.setActivo(true);
        a.setCategoria(categoria());
        a.setPadreTutor(padre);
        return atletaRepo.save(a);
    }

    private Categoria categoria() {
        return categoriaRepo.findAll().stream().findFirst().orElseGet(() -> {
            Categoria c = new Categoria();
            c.setNombre("Categoria de prueba F2");
            c.setRangoEdad("12-17 años");
            return categoriaRepo.save(c);
        });
    }

    private String cuenta(Rol rol, Atleta atleta, PadreTutor padre) {
        Usuario u = new Usuario();
        u.setUsername(rol.name().toLowerCase() + n());
        u.setPasswordHash(passwordEncoder.encode("claveSegura1"));
        u.setRol(rol);
        u.setAtleta(atleta);
        u.setPadreTutor(padre);
        return usuarioRepo.save(u).getUsername();
    }
}
