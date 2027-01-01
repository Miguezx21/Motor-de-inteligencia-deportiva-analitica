package com.jempe.admin.service.arquetipo;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.PerfilDeportistaRepository;
import com.jempe.admin.service.AnalisisArquetipo;
import com.jempe.admin.service.ArquetipoService;
import com.jempe.admin.service.ArquetipoService.Variable;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Responsabilidad unica (S de SOLID): comparar a un atleta con su grupo anonimo
 * (misma categoria y rama, sin incluirse).
 */
// >>> MEJORA [SOLID - S, responsabilidad unica]: esta clase solo compara con el grupo anonimo.
@Component
@RequiredArgsConstructor
public class ComparadorCohorte {

    private final AtletaRepository atletaRepo;
    private final PerfilDeportistaRepository perfilRepo;
    private final ValoresAtleta valoresAtleta;

    public List<AnalisisArquetipo.Comparacion> comparar(Atleta atleta, PerfilDeportista.Rama rama,
                                                        Map<String, Double> propios, List<Variable> variables,
                                                        boolean incluirSensibles) {
        List<Map<String, Double>> grupo = atletaRepo
                .findByCategoriaIdOrderByApellidoAscNombreAsc(atleta.getCategoria().getId()).stream()
                .filter(o -> !o.getId().equals(atleta.getId()) && Boolean.TRUE.equals(o.getActivo()))
                .filter(o -> perfilRepo.findByAtletaId(o.getId()).map(p -> p.getRama() == rama).orElse(false))
                .map(o -> valoresAtleta.actuales(o.getId()))
                .toList();

        List<AnalisisArquetipo.Comparacion> out = new ArrayList<>();
        for (Variable var : variables) {
            if (var.sensible() && !incluirSensibles) {
                continue;
            }
            DoubleSummaryStatistics st = grupo.stream()
                    .map(v -> v.get(var.clave())).filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue).summaryStatistics();
            if (st.getCount() < ArquetipoService.GRUPO_MINIMO) {
                continue;
            }
            out.add(new AnalisisArquetipo.Comparacion(var.etiqueta(), var.unidad(), propios.get(var.clave()),
                    Redondeo.a(st.getAverage(), 2), st.getMin(), st.getMax(), (int) st.getCount()));
        }
        return out;
    }
}
