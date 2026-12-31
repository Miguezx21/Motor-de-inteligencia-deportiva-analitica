package com.jempe.admin.controller;

import com.jempe.admin.service.EnlaceGenerado;
import com.jempe.admin.service.InvitacionService;
import com.jempe.admin.service.RecuperacionService;
import com.jempe.admin.service.UsuarioAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Cuentas de acceso. Solo ADMIN (regla en SecurityConfig). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/usuarios")
public class UsuarioAdminController {

    private final UsuarioAdminService usuarioAdminService;
    private final InvitacionService invitacionService;
    private final RecuperacionService recuperacionService;

    /** GET /usuarios → cuentas y personas sin cuenta. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("usuarios", usuarioAdminService.listarUsuarios());
        model.addAttribute("padresSinCuenta", usuarioAdminService.padresSinCuenta());
        model.addAttribute("atletasSinCuenta", usuarioAdminService.atletasSinCuenta());
        model.addAttribute("entrenadoresSinCuenta", usuarioAdminService.entrenadoresSinCuenta());
        return "usuario/list";
    }

    /** POST /usuarios/invitar → genera una invitación. */
    @PostMapping("/invitar")
    public String invitar(@RequestParam String tipo, @RequestParam Long id,
                          Principal principal, RedirectAttributes ra) {
        try {
            EnlaceGenerado enlace = switch (tipo) {
                case "PADRE" -> invitacionService.invitarPadre(id, principal.getName());
                case "DEPORTISTA" -> invitacionService.invitarAtleta(id, principal.getName());
                case "ENTRENADOR" -> invitacionService.invitarEntrenador(id, principal.getName());
                default -> throw new IllegalArgumentException("Tipo de invitación desconocido.");
            };
            mostrarEnlace(ra, enlace, "Invitación creada (vence en 7 días).");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    /** POST /usuarios/{id}/estado → activa o desactiva una cuenta. */
    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam boolean activo,
                                Principal principal, RedirectAttributes ra) {
        try {
            usuarioAdminService.cambiarEstado(id, activo, principal.getName());
            ra.addFlashAttribute("exito", activo ? "Cuenta activada." : "Cuenta desactivada.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    /** POST /usuarios/{id}/resetear → genera un enlace de nueva contraseña. */
    @PostMapping("/{id}/resetear")
    public String resetear(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        try {
            EnlaceGenerado enlace = recuperacionService.generarPorAdmin(id, principal.getName());
            mostrarEnlace(ra, enlace, "Enlace para cambiar la contraseña creado (vence en 30 minutos).");
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    private void mostrarEnlace(RedirectAttributes ra, EnlaceGenerado enlace, String mensaje) {
        String detalle = enlace.seEnvioCorreo()
                ? " Se envió a " + enlace.correoDestino() + "."
                : " Esta persona no tiene correo: comparte el enlace a mano.";
        ra.addFlashAttribute("exito", mensaje + detalle);
        ra.addFlashAttribute("enlaceGenerado", enlace.enlace());
    }
}
