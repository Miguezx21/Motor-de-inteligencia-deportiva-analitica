package com.jempe.admin.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Lo que se muestra de un atleta (Mi perfil, Mi familia y Seguimiento).
 * Se arma en el servicio, dentro de la transaccion, para que las vistas no
 * toquen relaciones perezosas de JPA.
 *
 * @param sensiblesVisibles si es false, masaMuscularKg y grasaPct llegan en null
 *                          (el atleta no los ve hasta que el entrenador lo habilite)
 * @param arquetipo         null si quien mira no tiene permiso de verlo
 *                          (atleta y padre solo cuando el entrenador lo aprueba)
 */
public record FichaAtleta(Long id, String nombreCompleto, String categoria, String especialidad,
                          LocalDate fechaNacimiento, Perfil perfil, List<Medicion> mediciones,
                          boolean sensiblesVisibles, boolean mostrarDatosSensibles,
                          List<Sesion> sesiones, List<Pendiente> pruebasPendientes,
                          List<Resultado> resultados, boolean mostrarArquetipo,
                          AnalisisArquetipo arquetipo, BienestarHoy bienestarHoy,
                          Double mejorVueltaSeg) {

    /** Quien mira la ficha: decide que datos sensibles y si se ve el arquetipo. */
    public enum Vista { ENTRENADOR, PADRE, DEPORTISTA }

    public record Pendiente(Long pruebaId, String nombre, String capacidad, String protocolo) { }

    public record Resultado(LocalDate fecha, String prueba, String capacidad, Double valor, String unidad,
                            Integer fcMedia, Integer fcMax, String condiciones) { }

    public record Perfil(String rama, String modalidad, String objetivoCorto,
                         String objetivoLargo, String competenciaObjetivo, Integer aniosPracticando,
                         Integer horasSemanales, LocalDateTime actualizadoEn) { }

    public record Medicion(LocalDate fecha, String origen, Double tallaCm, Double pesoKg, Double imc,
                           Double envergaduraCm, Double masaMuscularKg, Double grasaPct,
                           String metodo, String notas, String registradoPor) { }

    public record Sesion(String nombre, LocalDateTime fechaInicio, String ubicacion, String estado) { }

    public Medicion ultimaMedicion() {
        return mediciones.isEmpty() ? null : mediciones.get(0);
    }
}
