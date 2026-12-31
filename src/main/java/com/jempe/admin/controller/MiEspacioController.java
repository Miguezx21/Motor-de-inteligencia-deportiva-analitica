package com.jempe.admin.controller;

import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.service.AutorreporteForm;
import com.jempe.admin.service.BienestarService;
import com.jempe.admin.service.FichaAtleta;
import com.jempe.admin.service.MiEspacioService;
import com.jempe.admin.service.PerfilAtletaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;

/**
 * Espacio propio de PADRE (/mi-familia) y DEPORTISTA (/mi-perfil).
 * El usuario sale SIEMPRE de la sesion (Principal), nunca de un parametro.
 */
@Controller
@RequiredArgsConstructor
public class MiEspacioController {

    private final MiEspacioService miEspacioService;
    private final PerfilAtletaService perfilAtletaService;
    private final BienestarService bienestarService;

    // ── PADRE ────────────────────────────────────────────────────────────────

    /** GET /mi-familia → los hijos del padre/tutor. */
    @GetMapping("/mi-familia")
    public String miFamilia(Principal principal, Model model) {
        model.addAttribute("hijos", miEspacioService.hijosDe(principal.getName()));
        return "mi/familia";
    }

    /** GET /mi-familia/atleta/{id} → ficha de un hijo (verifica pertenencia). */
    @GetMapping("/mi-familia/atleta/{id}")
    public String hijo(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("atleta", miEspacioService.hijoDe(principal.getName(), id));
        model.addAttribute("volver", "/mi-familia");
        return "mi/atleta";
    }

    // ── DEPORTISTA ───────────────────────────────────────────────────────────

    /** Si todavia no completo su perfil (primer ingreso), va directo al formulario. */
    /** GET /mi-perfil → ficha del propio deportista. */
    @GetMapping("/mi-perfil")
    public String miPerfil(Principal principal, Model model) {
        Long atletaId = miEspacioService.atletaIdDe(principal.getName());
        if (!perfilAtletaService.perfilCompleto(atletaId)) {
            return formulario(model, perfilAtletaService.formulario(atletaId), true);
        }
        FichaAtleta ficha = miEspacioService.perfilDe(principal.getName());
        model.addAttribute("atleta", ficha);
        model.addAttribute("recordarBienestar", tieneSesionHoy(ficha) && !bienestarService.yaReportoHoy(atletaId));
        return "mi/atleta";
    }

    /** True si el deportista tiene una sesion programada para hoy (compara en el servidor). */
    private boolean tieneSesionHoy(FichaAtleta ficha) {
        if (ficha.sesiones() == null) return false;
        LocalDate hoy = LocalDate.now();
        return ficha.sesiones().stream()
                .anyMatch(s -> s.fechaInicio() != null && s.fechaInicio().toLocalDate().equals(hoy));
    }

    /** GET /mi-perfil/editar → formulario del propio perfil. */
    @GetMapping("/mi-perfil/editar")
    public String editar(Principal principal, Model model) {
        Long atletaId = miEspacioService.atletaIdDe(principal.getName());
        return formulario(model, perfilAtletaService.formulario(atletaId),
                !perfilAtletaService.perfilCompleto(atletaId));
    }

    /** POST /mi-perfil → guarda el autoreporte del deportista. */
    @PostMapping("/mi-perfil")
    public String guardar(@Valid @ModelAttribute("form") AutorreporteForm form, BindingResult br,
                          Principal principal, Model model, RedirectAttributes ra) {
        Long atletaId = miEspacioService.atletaIdDe(principal.getName());
        if (br.hasErrors()) {
            return formulario(model, form, !perfilAtletaService.perfilCompleto(atletaId));
        }
        perfilAtletaService.guardarAutorreporte(atletaId, form, principal.getName());
        ra.addFlashAttribute("exito", "Perfil guardado.");
        return "redirect:/mi-perfil";
    }

    private String formulario(Model model, AutorreporteForm form, boolean primeraVez) {
        model.addAttribute("form", form);
        model.addAttribute("primeraVez", primeraVez);
        model.addAttribute("ramas", PerfilDeportista.Rama.values());
        model.addAttribute("modalidades", PerfilDeportista.Modalidad.values());
        return "mi/perfil-form";
    }

    /** Datos ajenos o inexistentes: 404, sin revelar si el atleta existe. */
    @ExceptionHandler(MiEspacioService.NoEsTuyo.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not Found");
        model.addAttribute("message", "La página que buscas no existe.");
        return "error";
    }
}
