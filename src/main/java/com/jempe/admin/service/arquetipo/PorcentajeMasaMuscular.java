package com.jempe.admin.service.arquetipo;

import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.service.ArquetipoService;
import com.jempe.admin.service.ArquetipoService.Variable;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** % de masa muscular = masa muscular (kg) / ultimo peso conocido (kg) x 100. */
// >>> MEJORA [PATRON Strategy]: estrategia 1 (% de masa muscular).
@Component
@Order(1)
public class PorcentajeMasaMuscular implements VariableDerivada {

    @Override
    public Variable variable() {
        return new Variable(ArquetipoService.MASA, "% masa muscular", "% del peso", true, true);
    }

    @Override
    public OptionalDouble calcular(List<MedicionBiometrica> mediciones, Map<String, Double> valores) {
        OptionalDouble resultado = OptionalDouble.empty();
        Double ultimoPeso = null;
        for (MedicionBiometrica m : mediciones) {
            if (m.getPesoKg() != null) ultimoPeso = m.getPesoKg();
            if (m.getMasaMuscularKg() != null && ultimoPeso != null && ultimoPeso > 0) {
                resultado = OptionalDouble.of(Redondeo.a(m.getMasaMuscularKg() / ultimoPeso * 100, 1));
            }
        }
        return resultado;
    }

    @Override
    public boolean antesDeLasPruebas() {
        return true;
    }
}
