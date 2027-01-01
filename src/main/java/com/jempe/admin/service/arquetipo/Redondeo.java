package com.jempe.admin.service.arquetipo;

/** Redondeo compartido por las clases del motor de perfiles. */
final class Redondeo {

    private Redondeo() { }

    static double a(double v, int decimales) {
        double f = Math.pow(10, decimales);
        return Math.round(v * f) / f;
    }
}
