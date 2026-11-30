package com.jempe.admin.entity;

/**
 * Roles del sistema, aplicando minimo privilegio:
 *  ADMIN       - cuentas, categorias y entrenadores. NO ve datos de salud.
 *  ENTRENADOR  - datos deportivos de los atletas, sesiones, mediciones y tests.
 *  PADRE       - solo la informacion de sus propios hijos.
 *  DEPORTISTA  - solo su propia informacion.
 */
public enum Rol {
    ADMIN,
    ENTRENADOR,
    PADRE,
    DEPORTISTA
}
