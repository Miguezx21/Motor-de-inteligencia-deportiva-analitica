package com.jempe.admin.service;

import java.time.LocalDate;

/**
 * Lo que se muestra del bienestar de un atleta en un dia: los cuatro valores,
 * la nota y el semaforo ya calculado. Es solo lectura (lo arma el servicio).
 */
public record BienestarHoy(LocalDate fecha, int sueno, int energia, int musculos, int animo,
                           String nota, Semaforo semaforo) {

    /** Dibuja el valor como estrellas llenas y vacias, p. ej. 3 -> "★★★☆☆". */
    public String estrellas(int n) {
        int v = Math.max(0, Math.min(5, n));
        return "★★★★★".substring(0, v) + "☆☆☆☆☆".substring(0, 5 - v);
    }
}
