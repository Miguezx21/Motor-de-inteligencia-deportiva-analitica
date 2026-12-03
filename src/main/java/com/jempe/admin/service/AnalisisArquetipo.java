package com.jempe.admin.service;

import java.util.List;

/**
 * Resultado del analisis de perfil de un atleta (se calcula al consultar).
 *
 * @param definicion     0-100: cuanto se parece al perfil MAS cercano. Si es bajo, el
 *                       atleta no se parece claramente a ninguno aunque los % sumen 100.
 * @param numeros        sus valores actuales junto al tipico de su perfil principal.
 * @param fechaAnterior  fecha del calculo anterior con el que se comparan los cambios.
 */
public record AnalisisArquetipo(Estado estado, String mensaje, List<Afinidad> afinidades,
                                Integer definicion, Evolucion evolucion, List<Comparacion> cohorte,
                                List<Numero> numeros, String fechaAnterior) {

    public enum Estado { SIN_RAMA, SIN_CATEGORIA, SIN_CALIBRAR, DATOS_INSUFICIENTES, OK }

    /**
     * Afinidad con un perfil.
     * @param cambio puntos que subio (+) o bajo (-) desde el calculo anterior; null si no hay anterior.
     */
    public record Afinidad(String codigo, String nombre, String descripcion, int porcentaje, Integer cambio,
                           String referente, String referentePais, String referenteLogro) {
        public boolean subio() { return cambio != null && cambio > 0; }
        public boolean bajo() { return cambio != null && cambio < 0; }
    }

    /**
     * Un numero actual del atleta.
     * @param tipico     valor tipico de su perfil principal en su rama y categoria.
     * @param haciaArriba true si para parecerse mas a ese perfil tendria que subir el valor.
     */
    public record Numero(String variable, String unidad, Double valor, Double tipico, Boolean haciaArriba) { }

    /** Para el grafico: una fecha por punto y una serie por perfil (los principales). */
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

    /** Los 3 perfiles mas cercanos (los "principales referentes"). */
    public List<Afinidad> principales() {
        return afinidades.stream().limit(3).toList();
    }

    public Afinidad principal() {
        return afinidades.isEmpty() ? null : afinidades.get(0);
    }
}
