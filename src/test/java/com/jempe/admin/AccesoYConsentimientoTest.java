package com.jempe.admin;

import com.jempe.admin.correo.ConsolaEnviadorCorreo;
import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.EnlaceGenerado;
import com.jempe.admin.service.InvitacionService;
import com.jempe.admin.service.RecuperacionService;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fase 1b - Invitaciones, consentimiento, recuperacion de contrasena y
 * proteccion contra IDOR. Los correos salen por consola (no se envian).
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class AccesoYConsentimientoTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L);

    @Autowired private MockMvc mvc;
    @Autowired private InvitacionService invitacionService;
    @Autowired private RecuperacionService recuperacionService;
    @Autowired private ConsolaEnviadorCorreo correos;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PadreTutorRepository padreRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private EntrenadorRepository entrenadorRepo;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private com.jempe.admin.service.CategoriaService categoriaService;

    // ── Invitacion de PADRE + consentimiento ─────────────────────────────────

    @Test
    void elPadreActivaSuCuentaAceptandoElConsentimientoYPuedeEntrar() throws Exception {
        PadreTutor padre = nuevoPadre(false);
        EnlaceGenerado inv = invitacionService.invitarPadre(padre.getId(), "admin");

        // El correo llego al padre con el enlace
        assertThat(inv.correoDestino()).isEqualTo(padre.getCorreo());
        assertThat(correos.ultimoPara(padre.getCorreo()).cuerpoHtml()).contains(inv.enlace());

        String usuario = "padre" + n();
        invitacionService.activar(token(inv.enlace()), usuario, "claveSegura1", "claveSegura1", true);

        Usuario u = usuarioRepo.findByUsernameIgnoreCase(usuario).orElseThrow();
        assertThat(u.getRol()).isEqualTo(Rol.PADRE);
        assertThat(u.getCorreo()).isEqualTo(padre.getCorreo());
        PadreTutor recargado = padreRepo.findById(padre.getId()).orElseThrow();
        assertThat(recargado.getConsentimientoDatos()).isTrue();
        assertThat(recargado.getConsentimientoFecha()).isNotNull();

        mvc.perform(formLogin("/login").user(usuario).password("claveSegura1"))
           .andExpect(authenticated().withRoles("PADRE"));
    }

    @Test
    void sinAceptarElConsentimientoLaCuentaNoSeCrea() {
        PadreTutor padre = nuevoPadre(false);
        String token = token(invitacionService.invitarPadre(padre.getId(), "admin").enlace());
        String usuario = "padre" + n();

        assertThatThrownBy(() ->
                invitacionService.activar(token, usuario, "claveSegura1", "claveSegura1", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("consentimiento");

        assertThat(usuarioRepo.existsByUsernameIgnoreCase(usuario)).isFalse();
        // La invitacion sigue sirviendo para intentarlo de nuevo
        assertThat(invitacionService.consultar(token)).isPresent();
    }

    @Test
    void unaInvitacionSoloSirveUnaVez() {
        PadreTutor padre = nuevoPadre(false);
        String token = token(invitacionService.invitarPadre(padre.getId(), "admin").enlace());
        invitacionService.activar(token, "padre" + n(), "claveSegura1", "claveSegura1", true);

        assertThat(invitacionService.consultar(token)).isEmpty();
        assertThatThrownBy(() ->
                invitacionService.activar(token, "otro" + n(), "claveSegura1", "claveSegura1", true))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void contrasenasCortasODistintasSeRechazan() {
        PadreTutor padre = nuevoPadre(false);
        String token = token(invitacionService.invitarPadre(padre.getId(), "admin").enlace());

        assertThatThrownBy(() -> invitacionService.activar(token, "padre" + n(), "corta", "corta", true))
                .hasMessageContaining("al menos 8");
        assertThatThrownBy(() -> invitacionService.activar(token, "padre" + n(), "claveSegura1", "otraClave22", true))
                .hasMessageContaining("no coinciden");
    }

    // ── Activar desde la pantalla, como en el navegador ──────────────────────

    @Test
    void unEntrenadorActivaSuCuentaDesdeLaPantalla() throws Exception {
        Entrenador e = new Entrenador();
        e.setCedula(cedula());
        e.setNombre("Entrenador" + n());
        e.setApellido("Prueba");
        e.setCorreo("entrenador" + n() + "@example.com");
        e.setActivo(true);
        entrenadorRepo.save(e);
        String token = token(invitacionService.invitarEntrenador(e.getId(), "admin").enlace());

        mvc.perform(get("/invitacion/" + token))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString(e.getNombre())));

        String usuario = "entrenador" + n();
        mvc.perform(post("/invitacion/" + token).with(csrf())
                        .param("username", usuario)
                        .param("password", "claveSegura1")
                        .param("confirmacion", "claveSegura1"))
           .andExpect(status().is3xxRedirection())
           .andExpect(redirectedUrl("/login?activada"));

        assertThat(usuarioRepo.findByUsernameIgnoreCase(usuario))
                .hasValueSatisfying(u -> assertThat(u.getRol()).isEqualTo(Rol.ENTRENADOR));
    }

    @Test
    void unPadreActivaSuCuentaDesdeLaPantallaMarcandoElConsentimiento() throws Exception {
        PadreTutor padre = nuevoPadre(false);
        String token = token(invitacionService.invitarPadre(padre.getId(), "admin").enlace());
        String usuario = "padre" + n();

        mvc.perform(post("/invitacion/" + token).with(csrf())
                        .param("username", usuario)
                        .param("password", "claveSegura1")
                        .param("confirmacion", "claveSegura1")
                        .param("consentimiento", "true"))
           .andExpect(redirectedUrl("/login?activada"));

        assertThat(usuarioRepo.existsByUsernameIgnoreCase(usuario)).isTrue();
    }

    @Test
    void siFaltaElConsentimientoLaPantallaMuestraElError() throws Exception {
        PadreTutor padre = nuevoPadre(false);
        String token = token(invitacionService.invitarPadre(padre.getId(), "admin").enlace());

        mvc.perform(post("/invitacion/" + token).with(csrf())
                        .param("username", "padre" + n())
                        .param("password", "claveSegura1")
                        .param("confirmacion", "claveSegura1"))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("consentimiento")));
    }

    // ── Invitacion de DEPORTISTA menor ───────────────────────────────────────

    @Test
    void unMenorNoPuedeSerInvitadoSinConsentimientoDeSuPadre() {
        PadreTutor padre = nuevoPadre(false);
        Atleta menor = nuevoAtleta(padre, LocalDate.now().minusYears(13));

        assertThatThrownBy(() -> invitacionService.invitarAtleta(menor.getId(), "admin"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("consentimiento");
    }

    @Test
    void unMenorConConsentimientoRecibeLaInvitacionEnElCorreoDeSuPadre() throws Exception {
        PadreTutor padre = nuevoPadre(true);
        Atleta menor = nuevoAtleta(padre, LocalDate.now().minusYears(13));

        EnlaceGenerado inv = invitacionService.invitarAtleta(menor.getId(), "admin");
        assertThat(inv.correoDestino()).isEqualTo(padre.getCorreo());

        String usuario = "atleta" + n();
        invitacionService.activar(token(inv.enlace()), usuario, "claveSegura1", "claveSegura1", false);

        Usuario u = usuarioRepo.findByUsernameIgnoreCase(usuario).orElseThrow();
        assertThat(u.getRol()).isEqualTo(Rol.DEPORTISTA);
        assertThat(u.getCorreo()).isEqualTo(padre.getCorreo());
        mvc.perform(formLogin("/login").user(usuario).password("claveSegura1"))
           .andExpect(authenticated().withRoles("DEPORTISTA"));
    }

    // ── Recuperacion de contrasena ───────────────────────────────────────────

    @Test
    void recuperarContrasenaPorCorreoPermiteEntrarConLaNueva() throws Exception {
        PadreTutor padre = nuevoPadre(false);
        String usuario = "padre" + n();
        invitacionService.activar(token(invitacionService.invitarPadre(padre.getId(), "admin").enlace()),
                usuario, "claveSegura1", "claveSegura1", true);

        recuperacionService.solicitar(padre.getCorreo());
        String token = tokenDelCorreo(correos.ultimoPara(padre.getCorreo()).cuerpoHtml(), "/recuperar/");

        recuperacionService.restablecer(token, "claveNueva22", "claveNueva22");

        mvc.perform(formLogin("/login").user(usuario).password("claveNueva22"))
           .andExpect(authenticated());
        // El enlace ya no sirve una segunda vez
        assertThat(recuperacionService.enlaceValido(token)).isFalse();
    }

    @Test
    void unCorreoDesconocidoNoEnviaNadaNiFalla() {
        int antes = correos.getEnviados().size();
        recuperacionService.solicitar("nadie" + n() + "@example.com");
        assertThat(correos.getEnviados()).hasSize(antes);
    }

    @Test
    void laPantallaDeRecuperacionRespondeLoMismoExistaONoElCorreo() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/recuperar")
                        .param("correo", "nadie" + n() + "@example.com")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Si ese correo está registrado")));
    }

    // ── Pantallas publicas ───────────────────────────────────────────────────

    @Test
    void lasPantallasPublicasNoPidenLogin() throws Exception {
        mvc.perform(get("/recuperar")).andExpect(status().isOk());
        mvc.perform(get("/invitacion/token-que-no-existe"))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("no es válido")));
    }

    // ── IDOR: un padre no puede ver al hijo de otro ──────────────────────────

    @Test
    void unPadreVeASuHijoPeroNoAlHijoDeOtroPadre() throws Exception {
        PadreTutor padreA = nuevoPadre(true);
        PadreTutor padreB = nuevoPadre(true);
        Atleta hijoA = nuevoAtleta(padreA, LocalDate.now().minusYears(12));
        Atleta hijoB = nuevoAtleta(padreB, LocalDate.now().minusYears(12));
        String usuarioA = cuentaDePadre(padreA);

        mvc.perform(get("/mi-familia/atleta/" + hijoA.getId()).with(user(usuarioA).roles("PADRE")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString(hijoA.getNombre())));

        mvc.perform(get("/mi-familia/atleta/" + hijoB.getId()).with(user(usuarioA).roles("PADRE")))
           .andExpect(status().isNotFound());

        mvc.perform(get("/mi-familia").with(user(usuarioA).roles("PADRE")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString(hijoA.getNombre())))
           .andExpect(content().string(org.hamcrest.Matchers.not(containsString(hijoB.getNombre()))));
    }

    // ── Pantalla de usuarios ─────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    void elAdminVeLaPantallaDeUsuarios() throws Exception {
        mvc.perform(get("/usuarios")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ENTRENADOR")
    void elEntrenadorNoVeLaPantallaDeUsuarios() throws Exception {
        mvc.perform(get("/usuarios")).andExpect(status().isForbidden());
    }

    // ── Categorias: nunca se borran atletas en cascada ───────────────────────

    @Test
    void noSePuedeBorrarUnaCategoriaConAtletas() {
        Atleta a = nuevoAtleta(null, LocalDate.now().minusYears(20));
        Long categoriaId = a.getCategoria().getId();

        assertThatThrownBy(() -> categoriaService.deleteById(categoriaId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("atleta");
        assertThat(atletaRepo.findById(a.getId())).isPresent();
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private long n() {
        return SECUENCIA.incrementAndGet();
    }

    private String cedula() {
        return String.format("%010d", 9_000_000_000L + n());
    }

    private PadreTutor nuevoPadre(boolean conConsentimiento) {
        PadreTutor p = new PadreTutor();
        p.setCedula(cedula());
        p.setNombre("Padre" + n());
        p.setApellido("Prueba");
        p.setCorreo("padre" + n() + "@example.com");
        p.setConsentimientoDatos(conConsentimiento);
        return padreRepo.save(p);
    }

    private Atleta nuevoAtleta(PadreTutor padre, LocalDate nacimiento) {
        Atleta a = new Atleta();
        a.setCedula(cedula());
        a.setNombre("Atleta" + n());
        a.setApellido("Prueba");
        a.setFechaNacimiento(nacimiento);
        a.setActivo(true);
        a.setCategoria(categoriaDePrueba());
        a.setPadreTutor(padre);
        return atletaRepo.save(a);
    }

    private Categoria categoriaDePrueba() {
        return categoriaRepo.findAll().stream().findFirst().orElseGet(() -> {
            Categoria c = new Categoria();
            c.setNombre("Categoria de prueba");
            c.setRangoEdad("12-17 años");
            return categoriaRepo.save(c);
        });
    }

    private String cuentaDePadre(PadreTutor padre) {
        Usuario u = new Usuario();
        u.setUsername("padre" + n());
        u.setPasswordHash(passwordEncoder.encode("claveSegura1"));
        u.setRol(Rol.PADRE);
        u.setPadreTutor(padre);
        u.setCorreo(padre.getCorreo());
        return usuarioRepo.save(u).getUsername();
    }

    private static String token(String enlace) {
        return enlace.substring(enlace.lastIndexOf('/') + 1);
    }

    private static String tokenDelCorreo(String html, String ruta) {
        Matcher m = Pattern.compile(Pattern.quote(ruta) + "([A-Za-z0-9_-]+)").matcher(html);
        assertThat(m.find()).as("el correo trae un enlace " + ruta).isTrue();
        return m.group(1);
    }
}
