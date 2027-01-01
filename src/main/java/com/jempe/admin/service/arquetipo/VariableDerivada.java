package com.jempe.admin.service.arquetipo;

import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.service.ArquetipoService.Variable;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * Patron Strategy: cada variable que se DERIVA de otras (no se mide directamente)
 * tiene su propia formula en una clase aparte.
 *
 * Principio abierto/cerrado (O de SOLID): para agregar una variable derivada se
 * crea una clase nueva con @Component; no se modifica el codigo existente.
 */
// >>> MEJORA [PATRON Strategy]: contrato comun de las formulas.
// >>> MEJORA [SOLID - O, abierto/cerrado]: una variable nueva = una clase nueva que implementa esto.
public interface VariableDerivada {

    /** Como se llama la variable, en que unidad va y si es un dato sensible. */
    Variable variable();

    /**
     * @param mediciones mediciones del atleta hasta la fecha consultada, de la mas antigua a la mas reciente
     * @param valores    valores directos ya conocidos a esa fecha
     * @return vacio si faltan datos para calcularla
     */
    OptionalDouble calcular(List<MedicionBiometrica> mediciones, Map<String, Double> valores);

    /** true si en las tablas se muestra junto a los datos del cuerpo, antes de las pruebas. */
    default boolean antesDeLasPruebas() {
        return false;
    }
}
