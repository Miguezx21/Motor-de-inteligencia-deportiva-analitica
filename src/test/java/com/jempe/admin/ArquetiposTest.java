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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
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
 * Fase 4E - Catalogo de perfiles precargado (8 perfiles por rama y categoria con
 * referente real), afinidad, acercarse/alejarse entre mediciones, numeros actuales,
 * posicion en el grupo y aprobacion del entrenador.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class ArquetiposTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L + 3_000_000L);
    private static final LocalDate HOY = LocalDate.now();

    @Autowired private MockMvc mvc;
    @Autowired private ArquetipoService arquetipoService;
    @Autowired private PruebaService pruebaService;
    @Autowired private ArquetipoRepository arquetipoRepo;
    @Autowired private ArquetipoReferenteRepository referenteRepo;
    @Autowired private PerfilReferenciaRepository referenciaRepo;
    @Autowired private PruebaFisicaRepository pruebaRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private PerfilDeportistaRepository perfilRepo;
    @Autowired private MedicionBiometricaRepository medicionRepo;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    // ── Catalogo ─────────────────────────────────────────────────────────────

    @Test
    void elCatalogoTraeOchoPerfilesConUnReferentePorRama() {
        assertThat(arquetipoRepo.findAllByOrderByOrdenAsc()).hasSize(8)
                .extracting(Arquetipo::getCodigo)
                .containsExactly("EXPLOSIVO", "CONTRARRELOJ", "VUELTA", "PROLONGADO",
                        "PUNTOS", "ELIMINADOR", "MARATONISTA", "HIBRIDO");
        assertThat(referenteRepo.findByRama(PerfilDeportista.Rama.DAMAS)).hasSize(8)
                .anySatisfy(r -> assertThat(r.getNombre()).isEqualTo("Gabriela Vargas"));
        assertThat(referenteRepo.findByRama(PerfilDeportista.Rama.VARONES)).hasSize(8);
    }

    @Test
    void hayValoresParaCadaRamaYCategoriaIncluidaInfantil() {
        for (String cat : new String[]{"Infantil", "Prejuvenil", "Juvenil", "Mayores"}) {
            Long id = categoriaRepo.findByNombre(cat).orElseThrow().getId();
            for (PerfilDeportista.Rama r : PerfilDeportista.Rama.values()) {
                // 8 perfiles x 8 variables
                assertThat(referenciaRepo.findByRamaAndCategoriaId(r, id)).as(cat + " " + r).hasSize(64);
            }
        }
    }

    @Test
    void lasPruebasDelCatalogoTienenCodigoEstable() {
        assertThat(pruebaRepo.findAll()).extracting(PruebaFisica::getCodigo)
                .contains("COOPER", "T200", "SJ", "CMJ");
    }

    // ── Estados sin calculo ──────────────────────────────────────────────────

    @Test
    void sinRamaNoSeCalcula() {
        Atleta a = nuevoAtleta("Juvenil");
        assertThat(arquetipoService.analizar(a, true).estado()).isEqualTo(AnalisisArquetipo.Estado.SIN_RAMA);
    }

    @Test
    void conPocosDatosPideLoQueFalta() {
        Atleta a = nuevoAtleta("Juvenil");
        perfil(a, PerfilDeportista.Rama.VARONES);
        medicion(a, HOY, 170.0, 60.0, null, null);

        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.estado()).isEqualTo(AnalisisArquetipo.Estado.DATOS_INSUFICIENTES);
        assertThat(an.mensaje()).contains("Squat Jump");
    }

    // ── Afinidad ─────────────────────────────────────────────────────────────

    @Test
    void unVaronJuvenilExplosivoSeParecePrimeroAlExplosivoYSuReferente() {
        Atleta a = explosivoVaronJuvenil(HOY);

        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.ok()).isTrue();
        assertThat(an.principal().codigo()).isEqualTo("EXPLOSIVO");
        assertThat(an.principal().referente()).isEqualTo("Chevi Guzmán");
        assertThat(an.afinidades()).hasSize(8);
        assertThat(an.afinidades().stream().mapToInt(AnalisisArquetipo.Afinidad::porcentaje).sum()).isEqualTo(100);
        assertThat(an.principales()).hasSize(3);
    }

    @Test
    void unaDamaMayorConPerfilDeFondoSeParecePrimeroALaMaratonista() {
        Atleta a = nuevoAtleta("Mayores");
        perfil(a, PerfilDeportista.Rama.DAMAS);
        medicion(a, HOY, 160.0, 52.0, 20.5, 15.6);
        resultado(a, "SJ", 32.0, HOY);
        resultado(a, "CMJ", 35.5, HOY);
        resultado(a, "COOPER", 7430, HOY);
        resultado(a, "T200", 18.7, HOY);

        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.principal().codigo()).isEqualTo("MARATONISTA");
        assertThat(an.principal().referente()).isEqualTo("Johana Viveros");
    }

    @Test
    void conCadaMedicionSeVeSiSeAcercaOSeAlejaDeCadaPerfil() {
        Atleta a = explosivoVaronJuvenil(HOY.minusDays(10));
        // Despues mejora mucho su resistencia y baja su velocidad
        resultado(a, "COOPER", 7700, HOY);
        resultado(a, "T200", 18.0, HOY);

        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.fechaAnterior()).isNotNull();
        AnalisisArquetipo.Afinidad maratonista = an.afinidades().stream()
                .filter(af -> af.codigo().equals("MARATONISTA")).findFirst().orElseThrow();
        AnalisisArquetipo.Afinidad explosivo = an.afinidades().stream()
                .filter(af -> af.codigo().equals("EXPLOSIVO")).findFirst().orElseThrow();
        assertThat(maratonista.cambio()).isPositive();
        assertThat(explosivo.cambio()).isNegative();
        assertThat(an.evolucion().fechas()).hasSize(2);
        assertThat(an.evolucion().series()).hasSize(3);
    }

    @Test
    void losNumerosActualesMuestranElTipicoDelPerfilPrincipalYOcultanLosSensibles() {
        Atleta a = explosivoVaronJuvenil(HOY);

        assertThat(arquetipoService.analizar(a, true).numeros())
                .anySatisfy(n -> assertThat(n.variable()).isEqualTo("% grasa"))
                .anySatisfy(n -> {
                    assertThat(n.variable()).isEqualTo("Squat Jump (SJ)");
                    assertThat(n.valor()).isEqualTo(48.6);
                    assertThat(n.tipico()).isEqualTo(48.6);
                });
        assertThat(arquetipoService.analizar(a, false).numeros())
                .noneSatisfy(n -> assertThat(n.variable()).isIn("% grasa", "% masa muscular"));
    }

    @Test
    void unAtletaInfantilSeComparaConLosValoresDeSuCategoria() {
        Atleta a = nuevoAtleta("Infantil");
        perfil(a, PerfilDeportista.Rama.DAMAS);
        medicion(a, HOY, 152.0, 42.0, 16.0, 21.9);
        resultado(a, "SJ", 26.0, HOY);
        resultado(a, "CMJ", 28.5, HOY);

        assertThat(arquetipoService.analizar(a, true).ok()).isTrue();
    }

    @Test
    void seComparaConUnGrupoAnonimoDeAlMenosTresAtletas() {
        Atleta a = explosivoVaronJuvenil(HOY);
        for (int i = 0; i < 3; i++) {
            explosivoVaronJuvenil(HOY);
        }
        AnalisisArquetipo an = arquetipoService.analizar(a, true);
        assertThat(an.cohorte()).isNotEmpty()
                .allSatisfy(c -> assertThat(c.grupo()).isGreaterThanOrEqualTo(ArquetipoService.GRUPO_MINIMO));
        assertThat(arquetipoService.analizar(a, false).cohorte())
                .noneSatisfy(c -> assertThat(c.variable()).isEqualTo("% grasa"));
    }

    // ── Quien lo ve ──────────────────────────────────────────────────────────

    @Test
    void elAtletaSoloVeSuPerfilCuandoElEntrenadorLoAprueba() throws Exception {
        Atleta a = explosivoVaronJuvenil(HOY);
        String usuario = cuentaDeportista(a);

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(status().isOk())
           .andExpect(content().string(not(containsString("Perfil de patinador"))));

        mvc.perform(post("/seguimiento/atleta/" + a.getId() + "/arquetipo-visible").with(csrf())
                        .with(user("entrenador-test").roles("ENTRENADOR"))
                        .param("visible", "true"))
           .andExpect(status().is3xxRedirection());

        mvc.perform(get("/mi-perfil").with(user(usuario).roles("DEPORTISTA")))
           .andExpect(content().string(containsString("Perfil de patinador")))
           .andExpect(content().string(containsString("Explosivo de salida")))
           .andExpect(content().string(containsString("Chevi Guzmán")))
           .andExpect(content().string(containsString("Posición en el grupo")));
    }

    @Test
    void elEntrenadorSiempreVeElPerfilEnSeguimiento() throws Exception {
        Atleta a = explosivoVaronJuvenil(HOY);
        mvc.perform(get("/seguimiento/atleta/" + a.getId()).with(user("entrenador-test").roles("ENTRENADOR")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Perfil de patinador")))
           .andExpect(content().string(containsString("Números actuales")));
    }

    @Test
    void laPantallaParaEditarReferenciasYaNoExiste() throws Exception {
        mvc.perform(get("/arquetipos").with(user("entrenador-test").roles("ENTRENADOR")))
           .andExpect(status().isForbidden());
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    /** Valores iguales al perfil "Explosivo de salida" de Varones Juvenil (V10). */
    private Atleta explosivoVaronJuvenil(LocalDate fecha) {
        Atleta a = nuevoAtleta("Juvenil");
        perfil(a, PerfilDeportista.Rama.VARONES);
        medicion(a, fecha, 172.0, 60.0, 29.1, 11.4);
        resultado(a, "SJ", 48.6, fecha);
        resultado(a, "CMJ", 52.0, fecha);
        resultado(a, "COOPER", 6600, fecha);
        resultado(a, "T200", 16.6, fecha);
        return a;
    }

    private Atleta nuevoAtleta(String categoria) {
        long n = SECUENCIA.incrementAndGet();
        Atleta a = new Atleta();
        a.setCedula(String.format("%010d", 6_000_000_000L + n));
        a.setNombre("Atleta" + n);
        a.setApellido("Perfil");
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

    private void medicion(Atleta a, LocalDate fecha, Double talla, Double peso, Double masa, Double grasa) {
        MedicionBiometrica m = new MedicionBiometrica();
        m.setAtleta(a);
        m.setFecha(fecha);
        m.setOrigen(MedicionBiometrica.Origen.ENTRENADOR);
        m.setMetodo(MedicionBiometrica.Metodo.BIOIMPEDANCIA);
        m.setTallaCm(talla);
        m.setPesoKg(peso);
        m.setMasaMuscularKg(masa);
        m.setGrasaPct(grasa);
        medicionRepo.save(m);
    }

    private void resultado(Atleta a, String codigo, double valor, LocalDate fecha) {
        ResultadoForm f = new ResultadoForm();
        f.setPruebaId(pruebaRepo.findAll().stream()
                .filter(p -> codigo.equals(p.getCodigo())).findFirst().orElseThrow().getId());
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
