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
 */
public record FichaAtleta(Long id, String nombreCompleto, String categoria, String especialidad,
                          LocalDate fechaNacimiento, Perfil perfil, List<Medicion> mediciones,
                          boolean sensiblesVisibles, boolean mostrarDatosSensibles,
                          List<Sesion> sesiones) {

    public record Perfil(String modalidad, String estado, String estadoNota, String objetivoCorto,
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
