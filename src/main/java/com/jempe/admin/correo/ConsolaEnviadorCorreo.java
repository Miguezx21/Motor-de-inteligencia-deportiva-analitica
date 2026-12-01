package com.jempe.admin.correo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Para desarrollo local y tests: NO envia correos, los escribe en la consola.
 * Guarda los ultimos mensajes en memoria para que los tests puedan leer el enlace.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.correo.proveedor", havingValue = "consola", matchIfMissing = true)
public class ConsolaEnviadorCorreo implements EnviadorCorreo {

    public record Mensaje(String para, String asunto, String cuerpoHtml) { }

    private final List<Mensaje> enviados = new CopyOnWriteArrayList<>();

    @Override
    public void enviar(String para, String asunto, String cuerpoHtml) {
        enviados.add(new Mensaje(para, asunto, cuerpoHtml));
        log.info("""

                ===== CORREO (modo consola, no se envio de verdad) =====
                Para:   {}
                Asunto: {}
                {}
                ========================================================""", para, asunto, cuerpoHtml);
    }

    public List<Mensaje> getEnviados() {
        return enviados;
    }

    public Mensaje ultimoPara(String para) {
        for (int i = enviados.size() - 1; i >= 0; i--) {
            if (enviados.get(i).para().equalsIgnoreCase(para)) {
                return enviados.get(i);
            }
        }
        return null;
    }
}
