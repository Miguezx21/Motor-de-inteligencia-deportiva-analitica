package com.jempe.admin.service;

import java.util.List;

/**
 * Resultado del analisis de arquetipos de un atleta (se calcula al consultar).
 *
 * @param definicion 0-100: cuanto se parece al arquetipo MAS cercano. Si es bajo,
 *                   el atleta no se parece claramente a ninguno aunque los % sumen 100.
 */
public record AnalisisArquetipo(Estado estado, String mensaje, List<Afinidad> afinidades,
                                Integer definicion, Evolucion evolucion, List<Comparacion> cohorte) {

    public enum Estado { SIN_RAMA, SIN_CALIBRAR, DATOS_INSUFICIENTES, OK }

    public record Afinidad(String codigo, String nombre, String descripcion, int porcentaje) { }

    /** Para el grafico: una fecha por punto y una serie por arquetipo. */
    public record Evolucion(List<String> fechas, List<Serie> series) { }

    public record Serie(String nombre, List<Integer> valores) { }

    /** Atleta vs. su grupo anonimo (misma categoria y rama). */
    public record Comparacion(String variable, String unidad, Double valorAtleta,
                              Double promedio, Double minimo, Double maximo, int grupo) { }

    public boolean ok() {
        return estado == Estado.OK;
    }

    public boolean perfilDefinido() {
        return definicion != null && definicion >= ArquetipoService.DEFINICION_MINIMA;
    }
}
