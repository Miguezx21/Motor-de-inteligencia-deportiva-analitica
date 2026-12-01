package com.jempe.admin.service;

/**
 * Resultado de crear una invitacion o un enlace de recuperacion.
 * @param enlace        URL completa de un solo uso (se muestra al ADMIN para compartirla si hace falta)
 * @param correoDestino a donde se envio el correo; null si la persona no tiene correo registrado
 */
public record EnlaceGenerado(String enlace, String correoDestino) {

    public boolean seEnvioCorreo() {
        return correoDestino != null && !correoDestino.isBlank();
    }
}
