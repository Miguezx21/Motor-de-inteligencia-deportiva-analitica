package com.jempe.admin.service;

import com.jempe.admin.correo.EnviadorCorreo;
import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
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
 * Registro por INVITACION (no hay registro libre):
 *  1. El ADMIN invita a una persona que el club ya registro (padre, atleta o entrenador).
 *  2. La persona recibe un enlace de un solo uso (vence en 7 dias) y elige usuario y contrasena.
 *  3. El PADRE acepta el consentimiento de datos al activar su cuenta.
 *  4. Un atleta MENOR solo puede ser invitado si su padre ya acepto el consentimiento.
 */
@Service
@RequiredArgsConstructor
public class InvitacionService {

    public static final Duration VIGENCIA = Duration.ofDays(7);

    private final TokenAccesoRepository tokenRepo;
    private final UsuarioRepository usuarioRepo;
    private final PadreTutorRepository padreRepo;
    private final AtletaRepository atletaRepo;
    private final EntrenadorRepository entrenadorRepo;
    private final PasswordEncoder passwordEncoder;
    private final EnviadorCorreo enviadorCorreo;

    @Value("${app.base-url}")
    private String baseUrl;

    /** Lo que ve la persona en la pantalla de activacion. */
    public record DatosInvitacion(Rol rol, String nombrePersona, boolean requiereConsentimiento) { }

    // ── Crear invitaciones (ADMIN) ───────────────────────────────────────────

    @Transactional
    public EnlaceGenerado invitarPadre(Long padreId, String creadoPor) {
        PadreTutor p = padreRepo.findById(padreId)
                .orElseThrow(() -> new IllegalArgumentException("Padre/tutor no encontrado."));
        if (usuarioRepo.existsByPadreTutorId(padreId)) {
            throw new IllegalStateException("Este padre/tutor ya tiene una cuenta.");
        }
        TokenAcceso t = nuevaInvitacion(Rol.PADRE, creadoPor);
        t.setPadreTutor(p);
        return emitir(t, p.getCorreo(), p.getNombre());
    }

    @Transactional
    public EnlaceGenerado invitarAtleta(Long atletaId, String creadoPor) {
        Atleta a = atletaRepo.findById(atletaId)
                .orElseThrow(() -> new IllegalArgumentException("Atleta no encontrado."));
        if (usuarioRepo.existsByAtletaId(atletaId)) {
            throw new IllegalStateException("Este atleta ya tiene una cuenta.");
        }
        PadreTutor padre = a.getPadreTutor();
        if (ReglasCuenta.esMenorDeEdad(a.getFechaNacimiento())) {
            if (padre == null) {
                throw new IllegalStateException(
                        "El atleta es menor de edad y no tiene padre/tutor registrado.");
            }
            if (!Boolean.TRUE.equals(padre.getConsentimientoDatos())) {
                throw new IllegalStateException(
                        "El atleta es menor de edad: primero su padre/tutor debe activar su cuenta "
                        + "y aceptar el consentimiento de datos.");
            }
        }
        TokenAcceso t = nuevaInvitacion(Rol.DEPORTISTA, creadoPor);
        t.setAtleta(a);
        // Los atletas no tienen correo propio: la invitacion llega al padre/tutor.
        String correo = padre != null ? padre.getCorreo() : null;
        return emitir(t, correo, a.getNombre());
    }

    @Transactional
    public EnlaceGenerado invitarEntrenador(Long entrenadorId, String creadoPor) {
        Entrenador e = entrenadorRepo.findById(entrenadorId)
                .orElseThrow(() -> new IllegalArgumentException("Entrenador no encontrado."));
        if (usuarioRepo.existsByEntrenadorId(entrenadorId)) {
            throw new IllegalStateException("Este entrenador ya tiene una cuenta.");
        }
        TokenAcceso t = nuevaInvitacion(Rol.ENTRENADOR, creadoPor);
        t.setEntrenador(e);
        return emitir(t, e.getCorreo(), e.getNombre());
    }

    // ── Usar la invitacion (publico) ─────────────────────────────────────────

    @Transactional(readOnly = true)
    public Optional<DatosInvitacion> consultar(String token) {
        return buscarValida(token).map(t -> new DatosInvitacion(
                t.getRol(), nombreDe(t), t.getRol() == Rol.PADRE));
    }

    @Transactional
    public void activar(String token, String username, String password,
                        String confirmacion, boolean aceptaConsentimiento) {
        TokenAcceso t = buscarValida(token).orElseThrow(() -> new IllegalArgumentException(
                "La invitación no es válida o ya venció. Pide una nueva al club."));

        ReglasCuenta.validarUsername(username);
        if (usuarioRepo.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Ese nombre de usuario ya está en uso. Elige otro.");
        }
        ReglasCuenta.validarPassword(password, confirmacion);

        Usuario u = new Usuario();
        u.setUsername(username);
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRol(t.getRol());
        u.setActivo(true);

        switch (t.getRol()) {
            case PADRE -> {
                if (!aceptaConsentimiento) {
                    throw new IllegalArgumentException(
                            "Para activar tu cuenta debes aceptar el consentimiento de tratamiento de datos.");
                }
                PadreTutor p = t.getPadreTutor();
                p.setConsentimientoDatos(true);
                p.setConsentimientoFecha(LocalDateTime.now());
                u.setPadreTutor(p);
                u.setCorreo(p.getCorreo());
            }
            case DEPORTISTA -> {
                Atleta a = t.getAtleta();
                u.setAtleta(a);
                u.setCorreo(a.getPadreTutor() != null ? a.getPadreTutor().getCorreo() : null);
            }
            case ENTRENADOR -> {
                Entrenador e = t.getEntrenador();
                u.setEntrenador(e);
                u.setCorreo(e.getCorreo());
            }
            default -> throw new IllegalStateException("Rol de invitación no soportado.");
        }

        usuarioRepo.save(u);
        t.setUsadoEn(LocalDateTime.now());
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private TokenAcceso nuevaInvitacion(Rol rol, String creadoPor) {
        TokenAcceso t = new TokenAcceso();
        t.setTipo(TokenAcceso.Tipo.INVITACION);
        t.setRol(rol);
        t.setCreadoPor(creadoPor);
        t.setExpiraEn(LocalDateTime.now().plus(VIGENCIA));
        return t;
    }

    private EnlaceGenerado emitir(TokenAcceso t, String correo, String nombre) {
        String token = TokenUtil.nuevoToken();
        t.setTokenHash(TokenUtil.hash(token));
        tokenRepo.save(t);

        String enlace = baseUrl + "/invitacion/" + token;
        if (correo != null && !correo.isBlank()) {
            enviadorCorreo.enviar(correo, "Activa tu cuenta en JEMPE",
                    "<p>Hola " + HtmlUtils.htmlEscape(nombre) + ",</p>"
                    + "<p>El Club JEMPE te invita a activar tu cuenta en SkatePulse.</p>"
                    + "<p><a href=\"" + enlace + "\">Activar mi cuenta</a></p>"
                    + "<p>El enlace vence en " + VIGENCIA.toDays() + " días y solo se puede usar una vez.</p>"
                    + "<p>Si no esperabas este correo, ignóralo.</p>");
        }
        return new EnlaceGenerado(enlace, correo);
    }

    private Optional<TokenAcceso> buscarValida(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return tokenRepo.findByTokenHashAndTipo(TokenUtil.hash(token), TokenAcceso.Tipo.INVITACION)
                .filter(TokenAcceso::esValido)
                .filter(t -> !personaYaTieneCuenta(t));
    }

    /**
     * Si el admin pulso "Invitar" dos veces, existen dos enlaces para la misma
     * persona. Al activar uno, el otro debe dejar de servir: sin esta regla se
     * podia crear una segunda cuenta para el mismo entrenador o padre.
     */
    private boolean personaYaTieneCuenta(TokenAcceso t) {
        if (t.getAtleta() != null)     return usuarioRepo.existsByAtletaId(t.getAtleta().getId());
        if (t.getPadreTutor() != null) return usuarioRepo.existsByPadreTutorId(t.getPadreTutor().getId());
        if (t.getEntrenador() != null) return usuarioRepo.existsByEntrenadorId(t.getEntrenador().getId());
        return false;
    }

    private String nombreDe(TokenAcceso t) {
        if (t.getPadreTutor() != null) return t.getPadreTutor().getNombre() + " " + t.getPadreTutor().getApellido();
        if (t.getAtleta() != null)     return t.getAtleta().getNombre() + " " + t.getAtleta().getApellido();
        if (t.getEntrenador() != null) return t.getEntrenador().getNombre() + " " + t.getEntrenador().getApellido();
        return "";
    }
}
