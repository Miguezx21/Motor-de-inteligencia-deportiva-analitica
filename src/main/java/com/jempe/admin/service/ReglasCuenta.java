package com.jempe.admin.service;

import java.time.LocalDate;
import java.time.Period;

/** Reglas compartidas al crear cuentas o cambiar contrasenas. */
public final class ReglasCuenta {

    public static final int MIN_PASSWORD = 8;
    public static final int MAYORIA_EDAD = 18;

    private ReglasCuenta() { }

    public static void validarUsername(String username) {
        if (username == null || !username.matches("[A-Za-z0-9._-]{3,50}")) {
            throw new IllegalArgumentException(
                    "El usuario debe tener entre 3 y 50 caracteres: letras, números, punto, guion o guion bajo.");
        }
    }

    public static void validarPassword(String password, String confirmacion) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos " + MIN_PASSWORD + " caracteres.");
        }
        if (!password.equals(confirmacion)) {
            throw new IllegalArgumentException("Las contraseñas no coinciden.");
        }
    }

    public static boolean esMenorDeEdad(LocalDate fechaNacimiento) {
        return fechaNacimiento != null
                && Period.between(fechaNacimiento, LocalDate.now()).getYears() < MAYORIA_EDAD;
    }
}
