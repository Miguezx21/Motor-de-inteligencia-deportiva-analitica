package com.jempe.admin;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.ArquetipoService;
import com.jempe.admin.service.PruebaService;
import com.jempe.admin.service.ResultadoForm;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Fase 4A - Saltos SJ y CMJ en lugar de la envergadura.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class SaltosTest {

    private static final AtomicLong SECUENCIA = new AtomicLong(System.nanoTime() % 1_000_000L + 6_000_000L);

    @Autowired private MockMvc mvc;
    @Autowired private ArquetipoService arquetipoService;
    @Autowired private PruebaService pruebaService;
    @Autowired private PruebaFisicaRepository pruebaRepo;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;

    @Test
    void elCatalogoTraeLosDosSaltosComoPruebasDeFuerza() {
        assertThat(pruebaRepo.findAll())
                .filteredOn(p -> p.getNombre().equals(ArquetipoService.PRUEBA_SJ)
                        || p.getNombre().equals(ArquetipoService.PRUEBA_CMJ))
                .hasSize(2)
                .allSatisfy(p -> {
                    assertThat(p.getCapacidad()).isEqualTo(PruebaFisica.Capacidad.FUERZA);
                    assertThat(p.getUnidad()).isEqualTo("cm");
                    assertThat(p.getMayorEsMejor()).isTrue();
                });
    }

    @Test
    void laEnvergaduraSaleYEntraElIndiceElastico() {
        assertThat(arquetipoService.variables())
                .extracting(ArquetipoService.Variable::clave)
                .contains(ArquetipoService.INDICE_ELASTICO)
                .doesNotContain("ENVERGADURA_RATIO");
    }

    @Test
    void elIndiceElasticoEsCmjEntreSj() {
        Atleta a = nuevoAtleta();
        resultado(a, ArquetipoService.PRUEBA_SJ, 40.0);
        resultado(a, ArquetipoService.PRUEBA_CMJ, 44.0);

        Map<String, Double> v = arquetipoService.valoresActuales(a.getId());
        assertThat(v.get(ArquetipoService.INDICE_ELASTICO)).isEqualTo(1.1);
    }

    @Test
    void sinLosDosSaltosNoHayIndice() {
        Atleta a = nuevoAtleta();
        resultado(a, ArquetipoService.PRUEBA_SJ, 40.0);

        assertThat(arquetipoService.valoresActuales(a.getId()))
                .doesNotContainKey(ArquetipoService.INDICE_ELASTICO);
    }

    @Test
    void elEntrenadorTieneLaCalculadoraDeTiempoDeVueloYYaNoRegistraEnvergadura() throws Exception {
        Atleta a = nuevoAtleta();
        mvc.perform(get("/seguimiento/atleta/" + a.getId()).with(user("entrenador-test").roles("ENTRENADOR")))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("vueloInput")))
           .andExpect(content().string(containsString("data-unidad=\"cm\"")))
           .andExpect(content().string(not(containsString("Envergadura"))));
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private void resultado(Atleta a, String prueba, double valor) {
        ResultadoForm f = new ResultadoForm();
        f.setPruebaId(pruebaRepo.findAll().stream()
                .filter(p -> p.getNombre().equals(prueba)).findFirst().orElseThrow().getId());
        f.setFecha(LocalDate.now());
        f.setValor(valor);
        pruebaService.registrarResultado(a.getId(), f, "entrenador-test");
    }

    private Atleta nuevoAtleta() {
        long n = SECUENCIA.incrementAndGet();
        Atleta a = new Atleta();
        a.setCedula(String.format("%010d", 6_000_000_000L + n));
        a.setNombre("Saltador" + n);
        a.setApellido("Prueba");
        a.setFechaNacimiento(LocalDate.now().minusYears(20));
        a.setCategoria(categoriaRepo.findAll().get(0));
        a.setActivo(true);
        return atletaRepo.save(a);
    }
}
