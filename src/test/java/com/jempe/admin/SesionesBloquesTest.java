package com.jempe.admin;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.BloqueForm;
import com.jempe.admin.service.BloqueSesionService;
import com.jempe.admin.service.PlantillaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fase 4C - Sesiones por bloques y plantillas privadas.
 * Reglas: el entrenador arma la sesion por bloques ordenados; guarda/copia
 * plantillas que son SOLO suyas; cada rol ve solo lo que le toca.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class SesionesBloquesTest {

    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime() % 1_000_000L + 300_000L);

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private EntrenadorRepository entrenadorRepo;
    @Autowired private SesionRepository sesionRepo;
    @Autowired private BloqueSesionService bloques;
    @Autowired private PlantillaService plantillas;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;

    // ── Bloques de la sesion ──────────────────────────────────────────────────

    @Test
    void agregarYReordenarBloques() {
        Entrenador e = nuevoEntrenador();
        Sesion s = nuevaSesion(e);

        bloques.agregar(s.getId(), bloque(BloqueBase.Tipo.CALENTAMIENTO, "Movilidad"));
        bloques.agregar(s.getId(), bloque(BloqueBase.Tipo.PRINCIPAL, "Series 150 m"));

        List<BloqueSesion> l = bloques.bloquesDe(s.getId());
        assertThat(l).hasSize(2);
        assertThat(l.get(0).getNombre()).isEqualTo("Movilidad");

        // Subir el segundo bloque: queda primero.
        bloques.mover(s.getId(), l.get(1).getId(), -1);
        assertThat(bloques.bloquesDe(s.getId()).get(0).getNombre()).isEqualTo("Series 150 m");

        // Eliminar uno: queda uno solo, bien renumerado.
        bloques.eliminar(s.getId(), l.get(0).getId());
        List<BloqueSesion> fin = bloques.bloquesDe(s.getId());
        assertThat(fin).hasSize(1);
        assertThat(fin.get(0).getOrden()).isEqualTo(1);
    }

    // ── Guardar y copiar plantilla ────────────────────────────────────────────

    @Test
    void guardarComoPlantillaYLuegoCopiarla() {
        Entrenador e = nuevoEntrenador();
        String u = cuenta(e);
        Sesion s = nuevaSesion(e);
        bloques.agregar(s.getId(), bloque(BloqueBase.Tipo.PRINCIPAL, "4×150 m"));

        Long pid = bloques.guardarComoPlantilla(s.getId(), "Velocidad base", u);
        assertThat(plantillas.bloquesDe(u, pid)).hasSize(1);

        Sesion s2 = nuevaSesion(e);
        bloques.copiarDesdePlantilla(s2.getId(), pid, u);
        assertThat(bloques.bloquesDe(s2.getId())).hasSize(1);
        assertThat(bloques.bloquesDe(s2.getId()).get(0).getNombre()).isEqualTo("4×150 m");
    }

    // ── Plantillas privadas ───────────────────────────────────────────────────

    @Test
    void lasPlantillasSonPrivadasDeCadaEntrenador() {
        String a = cuenta(nuevoEntrenador());
        String b = cuenta(nuevoEntrenador());

        plantillas.crear(a, "Plan de A", null);

        assertThat(plantillas.misPlantillas(a)).hasSize(1);
        assertThat(plantillas.misPlantillas(b)).isEmpty(); // B no ve las de A
    }

    // ── Visibilidad por rol ───────────────────────────────────────────────────

    @Test
    void soloElEntrenadorEntraAPlantillas() throws Exception {
        mvc.perform(get("/plantillas").with(user("dep").roles("DEPORTISTA"))).andExpect(status().isForbidden());
        mvc.perform(get("/plantillas").with(user("pad").roles("PADRE"))).andExpect(status().isForbidden());
        mvc.perform(get("/plantillas").with(user("adm").roles("ADMIN"))).andExpect(status().isForbidden());
    }

    // ── Ritmo objetivo (4D) ──────────────────────────────────────────────────

    @Test
    void ritmoObjetivoSegunEsfuerzoYMejorVuelta() {
        Entrenador e = nuevoEntrenador();
        Atleta a = nuevoAtletaConVuelta(20.0);
        Sesion s = nuevaSesion(e);
        s.setAtletas(List.of(a));
        sesionRepo.save(s);
        bloques.agregar(s.getId(), bloqueEsfuerzo(BloqueBase.Tipo.PRINCIPAL, "4×150 m", 85));

        List<BloqueSesionService.RitmoAtleta> filas = bloques.ritmos(s.getId()).values().iterator().next();
        assertThat(filas).hasSize(1);
        assertThat(filas.get(0).objetivo()).isEqualTo(23.5); // 20 / 0.85 = 23.52 -> 23.5
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private long n() { return SEQ.incrementAndGet(); }

    private BloqueForm bloque(BloqueBase.Tipo tipo, String nombre) {
        BloqueForm f = new BloqueForm();
        f.setTipo(tipo);
        f.setNombre(nombre);
        return f;
    }

    private BloqueForm bloqueEsfuerzo(BloqueBase.Tipo tipo, String nombre, int esfuerzo) {
        BloqueForm f = bloque(tipo, nombre);
        f.setEsfuerzoPct(esfuerzo);
        return f;
    }

    private Atleta nuevoAtletaConVuelta(Double seg) {
        Atleta a = new Atleta();
        a.setCedula(String.format("%010d", 8_300_000_000L + n()));
        a.setNombre("Atleta" + n());
        a.setApellido("Prueba");
        a.setFechaNacimiento(java.time.LocalDate.now().minusYears(14));
        a.setActivo(true);
        a.setCategoria(categoriaRepo.findAll().stream().findFirst().orElseThrow());
        a.setMejorVueltaSeg(seg);
        return atletaRepo.save(a);
    }

    private Entrenador nuevoEntrenador() {
        Entrenador e = new Entrenador();
        e.setCedula(String.format("%010d", 7_500_000_000L + n()));
        e.setNombre("Entrenador" + n());
        e.setApellido("Prueba");
        e.setActivo(true);
        return entrenadorRepo.save(e);
    }

    private String cuenta(Entrenador e) {
        Usuario u = new Usuario();
        u.setUsername("entrenador" + n());
        u.setPasswordHash(passwordEncoder.encode("claveSegura1"));
        u.setRol(Rol.ENTRENADOR);
        u.setEntrenador(e);
        return usuarioRepo.save(u).getUsername();
    }

    private Sesion nuevaSesion(Entrenador e) {
        Sesion s = new Sesion();
        s.setNombre("Sesión " + n());
        s.setFechaInicio(LocalDateTime.now().plusDays(1));
        s.setEntrenador(e);
        return sesionRepo.save(s);
    }
}
