package com.jempe.admin;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.CategoriaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * El ADMIN registra atletas desde el formulario.
 * Caso que fallaba con error 500: guardar un atleta con "Padre / Tutor: Sin asignar".
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("local")
class AtletaFormularioTest {

    @Autowired private MockMvc mvc;
    @Autowired private AtletaRepository atletaRepo;
    @Autowired private CategoriaRepository categoriaRepo;

    @Test
    @Transactional
    void elAdminCreaUnAtletaSinPadreAsignado() throws Exception {
        String cedula = cedulaValida();
        Long categoriaId = categoriaRepo.findAll().get(0).getId();

        mvc.perform(post("/atletas/guardar").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("categoria.id", categoriaId.toString())
                        .param("padreTutor.id", "")
                        .param("cedula", cedula)
                        .param("fechaNacimiento", "2001-03-10")
                        .param("nombre", "Mayor")
                        .param("apellido", "SinPadre"))
           .andExpect(redirectedUrl("/atletas"));

        Atleta guardado = atletaRepo.findAll().stream()
                .filter(a -> cedula.equals(a.getCedula())).findFirst().orElseThrow();
        assertThat(guardado.getPadreTutor()).isNull();
        assertThat(guardado.getCategoria().getId()).isEqualTo(categoriaId);
    }

    @Test
    void sinCategoriaVuelveAlFormularioConUnMensajeYNoUn500() throws Exception {
        mvc.perform(post("/atletas/guardar").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("categoria.id", "")
                        .param("padreTutor.id", "")
                        .param("cedula", cedulaValida())
                        .param("fechaNacimiento", "2001-03-10")
                        .param("nombre", "Sin")
                        .param("apellido", "Categoria"))
           .andExpect(status().isOk())
           .andExpect(view().name("atleta/form"));
    }

    /** Cedula ecuatoriana valida (modulo 10) y distinta en cada ejecucion. */
    private static String cedulaValida() {
        String base = "17" + ThreadLocalRandom.current().nextInt(0, 6)
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        int[] coef = {2, 1, 2, 1, 2, 1, 2, 1, 2};
        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int r = Character.getNumericValue(base.charAt(i)) * coef[i];
            suma += r >= 10 ? r - 9 : r;
        }
        int verificador = suma % 10 == 0 ? 0 : 10 - suma % 10;
        return base + verificador;
    }
}
