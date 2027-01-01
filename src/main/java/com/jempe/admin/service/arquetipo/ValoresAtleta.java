package com.jempe.admin.service.arquetipo;

import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.entity.ResultadoPrueba;
import com.jempe.admin.repository.MedicionBiometricaRepository;
import com.jempe.admin.repository.ResultadoPruebaRepository;
import com.jempe.admin.service.ArquetipoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;

/**
 * Responsabilidad unica (S de SOLID): reunir los datos de un atleta y decir
 * cuales eran sus valores a una fecha. No compara ni calcula afinidades.
 */
// >>> MEJORA [SOLID - S, responsabilidad unica]: esta clase solo reune los datos del atleta.
@Component
@RequiredArgsConstructor
public class ValoresAtleta {

    private final MedicionBiometricaRepository medicionRepo;
    private final ResultadoPruebaRepository resultadoRepo;
    /** Spring entrega aqui todas las clases que implementan la interfaz. */
    private final List<VariableDerivada> derivadas;

    /** Historial de un atleta, ordenado de lo mas antiguo a lo mas reciente. */
    public record Historial(List<MedicionBiometrica> mediciones, List<ResultadoPrueba> resultados) {

        /** Fechas en las que hubo alguna medicion o prueba. */
        public SortedSet<LocalDate> fechas() {
            SortedSet<LocalDate> fechas = new TreeSet<>();
            mediciones.forEach(m -> fechas.add(m.getFecha()));
            resultados.forEach(r -> fechas.add(r.getFecha()));
            return fechas;
        }
    }

    public Historial historial(Long atletaId) {
        List<MedicionBiometrica> mediciones =
                new ArrayList<>(medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId));
        Collections.reverse(mediciones);
        List<ResultadoPrueba> resultados =
                new ArrayList<>(resultadoRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId));
        Collections.reverse(resultados);
        return new Historial(mediciones, resultados);
    }

    /** Valores conocidos hasta una fecha: los mas recientes de cada variable. */
    public Map<String, Double> hasta(Historial historial, LocalDate fecha) {
        List<MedicionBiometrica> mediciones = historial.mediciones().stream()
                .filter(m -> !m.getFecha().isAfter(fecha))
                .toList();
        Map<String, Double> v = new HashMap<>();
        for (MedicionBiometrica m : mediciones) {
            if (m.getTallaCm() != null) v.put(ArquetipoService.TALLA, m.getTallaCm());
            if (m.getGrasaPct() != null) v.put(ArquetipoService.GRASA, m.getGrasaPct());
        }
        for (ResultadoPrueba r : historial.resultados()) {
            String codigo = r.getPrueba().getCodigo();
            if (codigo != null && !r.getFecha().isAfter(fecha)) {
                v.put(ArquetipoService.PRUEBA + codigo, r.getValor());
            }
        }
        // >>> MEJORA [PATRON Strategy]: se usan todas igual, sin saber cual es cual.
        // >>> MEJORA [SOLID - O, abierto/cerrado]: este bucle no cambia al agregar una variable.
        for (VariableDerivada d : derivadas) {
            d.calcular(mediciones, v).ifPresent(x -> v.put(d.variable().clave(), x));
        }
        return v;
    }

    /** Valores mas recientes del atleta. */
    public Map<String, Double> actuales(Long atletaId) {
        return hasta(historial(atletaId), LocalDate.MAX);
    }
}
