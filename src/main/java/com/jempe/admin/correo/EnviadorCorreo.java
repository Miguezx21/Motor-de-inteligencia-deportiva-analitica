package com.jempe.admin.correo;

/**
 * Abstraccion para enviar correos. El resto del sistema depende SOLO de esta
 * interfaz, no del proveedor. Implementaciones:
 *  - ConsolaEnviadorCorreo (app.correo.proveedor=consola, por defecto): imprime en el log.
 *  - BrevoEnviadorCorreo   (app.correo.proveedor=brevo): envia por la API HTTPS de Brevo.
 * Cambiar de proveedor = escribir otra implementacion; la logica no se toca.
 */
public interface EnviadorCorreo {

    void enviar(String para, String asunto, String cuerpoHtml);
}
