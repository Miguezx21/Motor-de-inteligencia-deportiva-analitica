package com.jempe.admin.service;

/**
 * Color del bienestar del dia. El entrenador lo lee de un vistazo:
 * verde = listo, amarillo = con reservas, rojo = ojo con este atleta hoy.
 */
public enum Semaforo {
    VERDE("Verde", "#2e7d32"),
    AMARILLO("Amarillo", "#f9a825"),
    ROJO("Rojo", "#c62828");

    private final String etiqueta;
    private final String color;

    Semaforo(String etiqueta, String color) {
        this.etiqueta = etiqueta;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getColor() { return color; }
}
