package com.jempe.admin.controller;

import com.jempe.admin.service.InvitacionService;
import com.jempe.admin.service.RecuperacionService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * Pantallas publicas (sin iniciar sesion):
 *  /invitacion/{token}  activar una cuenta con el enlace de invitacion
 *  /recuperar           pedir el enlace para cambiar la contrasena
 *  /recuperar/{token}   elegir la contrasena nueva
 */
@Controller
@RequiredArgsConstructor
public class AccesoController {

    private final InvitacionService invitacionService;
    private final RecuperacionService recuperacionService;

    // ── Invitacion ───────────────────────────────────────────────────────────

    /** GET /invitacion/{token} → muestra la pantalla para activar la cuenta. */
    @GetMapping("/invitacion/{token}")
    public String verInvitacion(@PathVariable String token, Model model) {
        return invitacionService.consultar(token).map(datos -> {
            model.addAttribute("datos", datos);
            model.addAttribute("token", token);
            return "acceso/activar";
        }).orElse("acceso/enlace-invalido");
    }

    /** POST /invitacion/{token} → crea la cuenta (y consentimiento si es padre). */
    @PostMapping("/invitacion/{token}")
    public String activar(@PathVariable String token,
                          @RequestParam String username,
                          @RequestParam String password,
                          @RequestParam String confirmacion,
                          @RequestParam(defaultValue = "false") boolean consentimiento,
                          HttpServletRequest request,
                          Model model) {
        try {
            invitacionService.activar(token, username.trim(), password, confirmacion, consentimiento);
            // Si en este navegador habia otra sesion abierta (por ejemplo la del admin),
            // se cierra: la persona nueva debe entrar con SU usuario.
            try {
                request.logout();
            } catch (ServletException ignorada) {
                // no habia sesion
            }
            return "redirect:/login?activada";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return invitacionService.consultar(token).map(datos -> {
                model.addAttribute("datos", datos);
                model.addAttribute("token", token);
                model.addAttribute("username", username);
                model.addAttribute("error", ex.getMessage());
                return "acceso/activar";
            }).orElse("acceso/enlace-invalido");
        }
    }

    // ── Recuperar contrasena ─────────────────────────────────────────────────

    /** GET /recuperar → formulario para pedir recuperación. */
    @GetMapping("/recuperar")
    public String pedirEnlace() {
        return "acceso/recuperar";
    }

    /** POST /recuperar → envía el enlace de recuperación. */
    @PostMapping("/recuperar")
    public String enviarEnlace(@RequestParam(defaultValue = "") String correo, Model model) {
        recuperacionService.solicitar(correo);
        // Mismo mensaje exista o no el correo: no revela quien tiene cuenta.
        model.addAttribute("enviado", true);
        return "acceso/recuperar";
    }

    /** GET /recuperar/{token} → formulario para la nueva contraseña. */
    @GetMapping("/recuperar/{token}")
    public String verNuevaPassword(@PathVariable String token, Model model) {
        if (!recuperacionService.enlaceValido(token)) {
            return "acceso/enlace-invalido";
        }
        model.addAttribute("token", token);
        return "acceso/nueva-password";
    }

    /** POST /recuperar/{token} → guarda la nueva contraseña. */
    @PostMapping("/recuperar/{token}")
    public String guardarNuevaPassword(@PathVariable String token,
                                       @RequestParam String password,
                                       @RequestParam String confirmacion,
                                       Model model) {
        try {
            recuperacionService.restablecer(token, password, confirmacion);
            return "redirect:/login?restablecida";
        } catch (IllegalArgumentException ex) {
            if (!recuperacionService.enlaceValido(token)) {
                return "acceso/enlace-invalido";
            }
            model.addAttribute("token", token);
            model.addAttribute("error", ex.getMessage());
            return "acceso/nueva-password";
        }
    }
}
