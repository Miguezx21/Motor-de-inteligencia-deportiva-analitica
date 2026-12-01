package com.jempe.admin.correo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Envia correos con la API HTTPS de Brevo (puerto 443).
 * Se usa API y no SMTP porque Render bloquea SMTP en el plan gratuito.
 * Configuracion (variables de entorno, nunca en el codigo):
 *   APP_CORREO_PROVEEDOR=brevo
 *   BREVO_API_KEY=...            (la API key de Brevo)
 *   CORREO_REMITENTE=...         (el Gmail de SkatePulse, verificado en Brevo)
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.correo.proveedor", havingValue = "brevo")
public class BrevoEnviadorCorreo implements EnviadorCorreo {

    private static final String URL_API = "https://api.brevo.com/v3/smtp/email";

    private final RestClient restClient;
    private final String remitente;
    private final String remitenteNombre;

    public BrevoEnviadorCorreo(@Value("${app.correo.brevo.api-key}") String apiKey,
                               @Value("${app.correo.remitente}") String remitente,
                               @Value("${app.correo.remitente-nombre}") String remitenteNombre) {
        if (apiKey == null || apiKey.isBlank() || remitente == null || remitente.isBlank()) {
            throw new IllegalStateException(
                    "Correo con Brevo activado pero faltan BREVO_API_KEY o CORREO_REMITENTE.");
        }
        this.remitente = remitente;
        this.remitenteNombre = remitenteNombre;
        this.restClient = RestClient.builder()
                .baseUrl(URL_API)
                .defaultHeader("api-key", apiKey)
                .build();
    }

    @Override
    public void enviar(String para, String asunto, String cuerpoHtml) {
        Map<String, Object> cuerpo = Map.of(
                "sender", Map.of("email", remitente, "name", remitenteNombre),
                "to", List.of(Map.of("email", para)),
                "subject", asunto,
                "htmlContent", cuerpoHtml);
        try {
            restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Correo enviado con Brevo a {} ({})", para, asunto);
        } catch (RestClientException ex) {
            // No se propaga: un fallo de correo no debe tumbar la pantalla del usuario.
            log.error("No se pudo enviar el correo con Brevo a {}: {}", para, ex.getMessage());
        }
    }
}
