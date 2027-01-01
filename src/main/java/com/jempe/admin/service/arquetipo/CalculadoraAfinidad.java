package com.jempe.admin.service.arquetipo;

import com.jempe.admin.entity.Arquetipo;
import com.jempe.admin.entity.PerfilReferencia;
import com.jempe.admin.service.ArquetipoService;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Responsabilidad unica (S de SOLID): la matematica de la afinidad.
 * No consulta la base de datos ni arma pantallas, asi se puede probar sola.
 */
// >>> MEJORA [SOLID - S, responsabilidad unica]: esta clase solo hace la matematica.
@Component
public class CalculadoraAfinidad {

    /**
     * @param parecidos  por perfil: 1 si coincide, tiende a 0 si se aleja
     * @param definicion parecido del perfil mas cercano (0-100)
     */
    public record Calculo(Map<Arquetipo, Double> parecidos, int definicion) {

        public Map<String, Double> porCodigo() {
            Map<String, Double> m = new LinkedHashMap<>();
            parecidos.forEach((a, v) -> m.put(a.getCodigo(), v));
            return m;
        }
    }

    /** Vacio si ningun perfil tiene suficientes variables en comun con el atleta. */
    public Optional<Calculo> calcular(Map<String, Double> valores,
                                      Map<Arquetipo, List<PerfilReferencia>> referencias) {
        Map<Arquetipo, Double> parecidos = new LinkedHashMap<>();
        referencias.forEach((arquetipo, lista) -> {
            double sumaZ2 = 0;
            int n = 0;
            for (PerfilReferencia r : lista) {
                Double x = valores.get(r.getVariable());
                double tolerancia = r.getTolerancia();
                if (x == null || tolerancia <= 0) {
                    continue;
                }
                double z = (x - r.getValorTipico()) / tolerancia;
                sumaZ2 += z * z;
                n++;
            }
            if (n >= ArquetipoService.MIN_VARIABLES) {
                parecidos.put(arquetipo, Math.exp(-0.5 * sumaZ2 / n));
            }
        });
        if (parecidos.isEmpty()) {
            return Optional.empty();
        }
        double maximo = parecidos.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        return Optional.of(new Calculo(parecidos, (int) Math.round(maximo * 100)));
    }

    /** Convierte parecidos en porcentajes enteros que suman exactamente 100. */
    public Map<String, Integer> porcentajes(Map<String, Double> parecidos) {
        double total = parecidos.values().stream().mapToDouble(Double::doubleValue).sum();
        Map<String, Integer> pct = new LinkedHashMap<>();
        if (total <= 0) {
            parecidos.keySet().forEach(k -> pct.put(k, 0));
            return pct;
        }
        parecidos.forEach((k, v) -> pct.put(k, (int) Math.round(v / total * 100)));
        int suma = pct.values().stream().mapToInt(Integer::intValue).sum();
        if (suma != 100) {
            String mayor = Collections.max(parecidos.entrySet(), Map.Entry.comparingByValue()).getKey();
            pct.put(mayor, pct.get(mayor) + (100 - suma));
        }
        return pct;
    }
}
