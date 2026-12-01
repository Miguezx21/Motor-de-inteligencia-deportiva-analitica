package com.jempe.admin;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.*;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Fase 3B - Arquetipos: perfiles de referencia, afinidad, evolucion,
 * comparacion anonima y aprobacion del entrenador.
 * La rama VARONES nunca se calibra en los tests (sirve para "sin calibrar").
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class ArquetiposTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L + 3_000_000L);

    @Autowired private MockMvc mvc;
    @Autowired private ArquetipoService arquetipoService;
    @Autowired private PruebaService pruebaService;
    @Autowired private ArquetipoRepository arquetipoRepo;
    @Autowired private PruebaFisicaRepository pruebaRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private PerfilDeportistaRepository perfilRepo;
    @Autowired private MedicionBiometricaRepository medicionRepo;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    // ── Estados sin calculo ──────────────────────────────────────────────────

    @Test
    void sinRamaNoSeCalcula() {
        Atleta a = nuevoAtleta("Juvenil");
        assertThat(arquetipoService.analizar(a, true).estado())
                .isEqualTo(AnalisisArquetipo.Estado.SIN_RAMA);
    }

    @Test
    void sinPerfilesDeReferenciaQuedaSinCalibrar() {
        Atleta a = nuevoAtleta("Juvenil");
        perfil(a, PerfilDeportista.Rama.VARONES);
        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.estado()).isEqualTo(AnalisisArquetipo.Estado.SIN_CALIBRAR);
        assertThat(an.mensaje()).contains("Sin calibrar");
    }

    @Test
    void conPocosDatosPideLoQueFalta() {
        calibrarDamas();
        Atleta a = nuevoAtleta("Juvenil");
        perfil(a, PerfilDeportista.Rama.DAMAS);
        medicion(a, LocalDate.now(), 50.0, null, 16.0);   // solo % grasa

        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.estado()).isEqualTo(AnalisisArquetipo.Estado.DATOS_INSUFICIENTES);
        assertThat(an.mensaje()).contains("200 m lanzado");
    }

    // ── Afinidad ─────────────────────────────────────────────────────────────

    @Test
    void unPerfilDeVelocistaDaMayorAfinidadConVelocistaPuro() {
        calibrarDamas();
        Atleta a = atletaVelocista("Juvenil", LocalDate.now());

        AnalisisArquetipo an = arquetipoService.analizar(a, true);

        assertThat(an.estado()).isEqualTo(AnalisisArquetipo.Estado.OK);
        assertThat(an.afinidades().get(0).codigo()).isEqualTo("VELOCISTA");
        assertThat(an.afinidades()).extracting(AnalisisArquetipo.Afinidad::porcentaje)
                .satisfies(ps -> assertThat(ps.stream().mapToInt(Integer::intValue).sum()).isEqualTo(100));
        assertThat(an.definicion()).isGreaterThan(ArquetipoService.DEFINICION_MINIMA);
    }

    @Test
    void laAfinidadCambiaSolaCuandoCambianLosDatos() {
        calibrarDamas();
        Atleta a = atletaVelocista("Juvenil", LocalDate.now().minusDays(30));
        int antes = porcentaje(arquetipoService.analizar(a, true), "MARATONISTA");

        // Nueva medicion y nuevo Cooper con perfil de fondista
        medicion(a, LocalDate.now(), 48.0, 18.2, 12.5);
        resultado(a, "Cooper adaptado (12 min)", 3350, LocalDate.now());
        resultado(a, "200 m lanzado", 23.8, LocalDate.now());

        AnalisisArquetipo despues = arquetipoService.analizar(a, true);
        assertThat(porcentaje(despues, "MARATONISTA")).isGreaterThan(antes);
        assertThat(despues.evolucion().fechas()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void seComparaConUnGrupoAnonimoDeAlMenosTresAtletas() {
        calibrarDamas();
        Atleta a = atletaVelocista("Mayores", LocalDate.now());
        for (int i = 0; i < 3; i++) {
            Atleta otro = nuevoAtleta("Mayores");
            perfil(otro, PerfilDeportista.Rama.DAMAS);
            medicion(otro, LocalDate.now(), 55.0, 22.0, 18.0 + i);
        }

        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.cohorte()).anySatisfy(c -> {
            assertThat(c.variable()).isEqualTo("% grasa");
            assertThat(c.grupo()).isGreaterThanOrEqualTo(ArquetipoService.GRUPO_MINIMO);
        });

        // Sin permiso de ver datos sensibles, el % grasa no aparece en la comparacion
        assertThat(arquetipoService.analizar(a, false).cohorte())
                .noneMatch(c -> c.variable().equals("% grasa"));
    }

    // ── Aprobacion del entrenador ────────────────────────────────────────────

    @Test
    void elAtletaSoloVeSuAfinidadCuandoElEntrenadorLaAprueba() throws Exception {
        calibrarDamas();
        Atleta a = atletaVelocista("Juvenil", LocalDate.now());
        String usuario = cuentaDeportista(a);

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(status().isOk())
           .andExpect(content().string(not(containsString("Afinidad de arquetipo"))));

        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/arquetipo-visible").with(csrf())
                        .with(user("entrenador-test").roles("ENTRENADOR"))
                        .param("visible", "true"))
           .andExpect(status().is3xxRedirection());

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(content().string(containsString("Afinidad de arquetipo")))
           .andExpect(content().string(containsString("Velocista Puro")));
    }

    @Test
    void elEntrenadorSiempreVeLaAfinidadEnSeguimiento() throws Exception {
        calibrarDamas();
        Atleta a = atletaVelocista("Juvenil", LocalDate.now());

        mvc.perform(get("/seguimiento/atleta/" + a.getId()).with(user("entrenador-test").roles("ENTRENADOR")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Afinidad de arquetipo")))
           .andExpect(content().string(containsString("Velocista Puro")));
    }

    // ── Pantalla de referencias ──────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ENTRENADOR")
    void elEntrenadorVeLaTablaDeReferencias() throws Exception {
        mvc.perform(get("/arquetipos").param("rama", "VARONES"))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Maratonista Diesel")));
    }

    @Test
    void unaToleranciaEnCeroSeRechaza() {
        Arquetipo hibrido = arquetipo("HIBRIDO");
        List<String> errores = arquetipoService.guardarReferencias(PerfilDeportista.Rama.VARONES,
                List.of(celda(hibrido, ArquetipoService.GRASA, 14.0, 0.0)));
        assertThat(errores).isNotEmpty();
        assertThat(arquetipoService.referencias(PerfilDeportista.Rama.VARONES)).isEmpty();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void elAdminNoVeArquetipos() throws Exception {
        mvc.perform(get("/arquetipos")).andExpect(status().isForbidden());
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    /** Referencias de prueba para DAMAS: Velocista vs. Maratonista. */
    private void calibrarDamas() {
        String sprint = ArquetipoService.PRUEBA + prueba("200 m lanzado").getId();
        String cooper = ArquetipoService.PRUEBA + prueba("Cooper adaptado (12 min)").getId();
        Arquetipo vel = arquetipo("VELOCISTA");
        Arquetipo mar = arquetipo("MARATONISTA");
        List<ReferenciasForm.Celda> celdas = new ArrayList<>(List.of(
                celda(vel, ArquetipoService.GRASA, 16.0, 3.0),
                celda(vel, ArquetipoService.MASA, 44.0, 4.0),
                celda(vel, sprint, 21.0, 1.0),
                celda(vel, cooper, 2800.0, 200.0),
                celda(mar, ArquetipoService.GRASA, 13.0, 3.0),
                celda(mar, ArquetipoService.MASA, 38.0, 4.0),
                celda(mar, sprint, 24.0, 1.5),
                celda(mar, cooper, 3300.0, 200.0)));
        assertThat(arquetipoService.guardarReferencias(PerfilDeportista.Rama.DAMAS, celdas)).isEmpty();
    }

    private Atleta atletaVelocista(String categoria, LocalDate fecha) {
        Atleta a = nuevoAtleta(categoria);
        perfil(a, PerfilDeportista.Rama.DAMAS);
        medicion(a, fecha, 50.0, 22.0, 16.0);              // masa 22/50 = 44 %
        resultado(a, "200 m lanzado", 21.2, fecha);
        resultado(a, "Cooper adaptado (12 min)", 2850, fecha);
        return a;
    }

    private int porcentaje(AnalisisArquetipo an, String codigo) {
        return an.afinidades().stream().filter(af -> af.codigo().equals(codigo))
                .mapToInt(AnalisisArquetipo.Afinidad::porcentaje).findFirst().orElse(0);
    }

    private ReferenciasForm.Celda celda(Arquetipo a, String variable, Double tipico, Double tolerancia) {
        ReferenciasForm.Celda c = new ReferenciasForm.Celda();
        c.setArquetipoId(a.getId());
        c.setVariable(variable);
        c.setValorTipico(tipico);
        c.setTolerancia(tolerancia);
        return c;
    }

    private Arquetipo arquetipo(String codigo) {
        return arquetipoRepo.findAll().stream().filter(a -> a.getCodigo().equals(codigo)).findFirst().orElseThrow();
    }

    private PruebaFisica prueba(String nombre) {
        return pruebaRepo.findAll().stream().filter(p -> p.getNombre().equals(nombre)).findFirst().orElseThrow();
    }

    private Atleta nuevoAtleta(String categoria) {
        long n = SECUENCIA.incrementAndGet();
        Atleta a = new Atleta();
        a.setCedula(String.format("%010d", 6_000_000_000L + n));
        a.setNombre("Atleta" + n);
        a.setApellido("Arquetipo");
        a.setFechaNacimiento(LocalDate.now().minusYears(16));
        a.setActivo(true);
        a.setCategoria(categoriaRepo.findByNombre(categoria).orElseThrow());
        return atletaRepo.save(a);
    }

    private void perfil(Atleta a, PerfilDeportista.Rama rama) {
        PerfilDeportista p = new PerfilDeportista();
        p.setAtleta(a);
        p.setRama(rama);
        p.setModalidadPreferida(PerfilDeportista.Modalidad.AMBAS);
        p.setEstadoActual(PerfilDeportista.Estado.DISPONIBLE);
        perfilRepo.save(p);
    }

    private void medicion(Atleta a, LocalDate fecha, Double peso, Double masa, Double grasa) {
        MedicionBiometrica m = new MedicionBiometrica();
        m.setAtleta(a);
        m.setFecha(fecha);
        m.setOrigen(MedicionBiometrica.Origen.ENTRENADOR);
        m.setMetodo(MedicionBiometrica.Metodo.BIOIMPEDANCIA);
        m.setPesoKg(peso);
        m.setMasaMuscularKg(masa);
        m.setGrasaPct(grasa);
        medicionRepo.save(m);
    }

    private void resultado(Atleta a, String prueba, double valor, LocalDate fecha) {
        ResultadoForm f = new ResultadoForm();
        f.setPruebaId(prueba(prueba).getId());
        f.setFecha(fecha);
        f.setValor(valor);
        pruebaService.registrarResultado(a.getId(), f, "entrenador-test");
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
