package com.jempe.admin.service.arquetipo;

import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.service.ArquetipoService;
import com.jempe.admin.service.ArquetipoService.Variable;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** Indice elastico = salto con contramovimiento (CMJ) / salto sin el (SJ). */
// >>> MEJORA [PATRON Strategy]: estrategia 2 (indice elastico).
@Component
@Order(2)
public class IndiceElastico implements VariableDerivada {

    @Override
    public Variable variable() {
        return new Variable(ArquetipoService.INDICE_ELASTICO, "Índice elástico (CMJ ÷ SJ)", "razón", false, true);
    }

    @Override
    public OptionalDouble calcular(List<MedicionBiometrica> mediciones, Map<String, Double> valores) {
        Double sj = valores.get(ArquetipoService.PRUEBA + ArquetipoService.SJ);
        Double cmj = valores.get(ArquetipoService.PRUEBA + ArquetipoService.CMJ);
        if (sj == null || cmj == null || sj <= 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(Redondeo.a(cmj / sj, 2));
    }
}
