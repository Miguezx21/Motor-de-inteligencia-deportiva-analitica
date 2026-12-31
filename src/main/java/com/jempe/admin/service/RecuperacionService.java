package com.jempe.admin.service;

import com.jempe.admin.correo.EnviadorCorreo;
import com.jempe.admin.entity.TokenAcceso;
import com.jempe.admin.entity.Usuario;
import com.jempe.admin.repository.TokenAccesoRepository;
import com.jempe.admin.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Recuperacion de contrasena por correo.
 *  - El enlace vence en 30 minutos y sirve una sola vez.
 *  - La pantalla responde SIEMPRE lo mismo, exista o no el correo:
 *    asi nadie puede averiguar quien tiene cuenta en el club.
 *  - Un padre y su hijo comparten correo: llega un enlace por cada cuenta.
 */
@Service
@RequiredArgsConstructor
public class RecuperacionService {

    public static final Duration VIGENCIA = Duration.ofMinutes(30);

    private final TokenAccesoRepository tokenRepo;
    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder passwordEncoder;
    private final EnviadorCorreo enviadorCorreo;

    @Value("${app.base-url}")
    private String baseUrl;

    /** El usuario pide un enlace de recuperación por correo (vence en 30 min). */
    @Transactional
    public void solicitar(String correo) {
        if (correo == null || correo.isBlank()) {
            return;
        }
        for (Usuario u : usuarioRepo.findAllByCorreoIgnoreCaseAndActivoTrue(correo.trim())) {
            String enlace = crearEnlace(u, null);
            enviarCorreo(u, enlace);
        }
    }

    /** El ADMIN genera un enlace para una cuenta (respaldo si la persona no recibe el correo). */
    /** El admin genera un enlace de recuperación para una cuenta. */
    @Transactional
    public EnlaceGenerado generarPorAdmin(Long usuarioId, String admin) {
        Usuario u = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        String enlace = crearEnlace(u, admin);
        if (u.getCorreo() != null && !u.getCorreo().isBlank()) {
            enviarCorreo(u, enlace);
        }
        return new EnlaceGenerado(enlace, u.getCorreo());
    }

    /** Comprueba si el token de recuperación sigue siendo válido. */
    @Transactional(readOnly = true)
    public boolean enlaceValido(String token) {
        return buscarValido(token).isPresent();
    }

    /** Fija la nueva contraseña usando un token válido. */
    @Transactional
    public void restablecer(String token, String password, String confirmacion) {
        TokenAcceso t = buscarValido(token).orElseThrow(() -> new IllegalArgumentException(
                "El enlace no es válido o ya venció. Solicita uno nuevo."));
        ReglasCuenta.validarPassword(password, confirmacion);
        t.getUsuario().setPasswordHash(passwordEncoder.encode(password));
        t.setUsadoEn(LocalDateTime.now());
    }

    private String crearEnlace(Usuario u, String creadoPor) {
        String token = TokenUtil.nuevoToken();
        TokenAcceso t = new TokenAcceso();
        t.setTipo(TokenAcceso.Tipo.RECUPERACION);
        t.setUsuario(u);
        t.setCreadoPor(creadoPor);
        t.setTokenHash(TokenUtil.hash(token));
        t.setExpiraEn(LocalDateTime.now().plus(VIGENCIA));
        tokenRepo.save(t);
        return baseUrl + "/recuperar/" + token;
    }

    private void enviarCorreo(Usuario u, String enlace) {
        enviadorCorreo.enviar(u.getCorreo(), "Recupera tu contraseña de JEMPE",
                "<p>Recibimos una solicitud para cambiar la contraseña de la cuenta <b>"
                + HtmlUtils.htmlEscape(u.getUsername()) + "</b>.</p>"
                + "<p><a href=\"" + enlace + "\">Elegir una contraseña nueva</a></p>"
                + "<p>El enlace vence en " + VIGENCIA.toMinutes() + " minutos y solo se puede usar una vez.</p>"
                + "<p>Si no fuiste tú, ignora este correo: tu contraseña no cambia.</p>");
    }

    private Optional<TokenAcceso> buscarValido(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return tokenRepo.findByTokenHashAndTipo(TokenUtil.hash(token), TokenAcceso.Tipo.RECUPERACION)
                .filter(TokenAcceso::esValido);
    }
}
