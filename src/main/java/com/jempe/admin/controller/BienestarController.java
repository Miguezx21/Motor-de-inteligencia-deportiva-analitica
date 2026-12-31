package com.jempe.admin.controller;

import com.jempe.admin.service.BienestarForm;
import com.jempe.admin.service.BienestarService;
import com.jempe.admin.service.MiEspacioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Bienestar diario (Fase 4B).
 *  - DEPORTISTA registra / edita su reporte de hoy en /mi-bienestar.
 *  - ENTRENADOR ve el semaforo del dia de todo el club en /bienestar.
 * Las reglas de rol viven en SecurityConfig.
 */
@Controller
@RequiredArgsConstructor
public class BienestarController {

    private final BienestarService bienestarService;
    private final MiEspacioService miEspacioService;

    // ── DEPORTISTA ───────────────────────────────────────────────────────────

    /** GET /mi-bienestar → formulario del deportista para reportar su día. */
    @GetMapping("/mi-bienestar")
    public String form(Principal principal, Model model) {
        Long atletaId = miEspacioService.atletaIdDe(principal.getName());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", bienestarService.formularioDeHoy(atletaId));
        }
        model.addAttribute("yaReporto", bienestarService.yaReportoHoy(atletaId));
        return "mi/bienestar-form";
    }

    /** POST /mi-bienestar → guarda el reporte del día. */
    @PostMapping("/mi-bienestar")
    public String guardar(@Valid @ModelAttribute("form") BienestarForm form, BindingResult br,
                          Principal principal, Model model, RedirectAttributes ra) {
        Long atletaId = miEspacioService.atletaIdDe(principal.getName());
        if (br.hasErrors()) {
            model.addAttribute("yaReporto", bienestarService.yaReportoHoy(atletaId));
            return "mi/bienestar-form";
        }
        bienestarService.guardar(atletaId, form);
        ra.addFlashAttribute("exito", "¡Gracias! Registramos cómo amaneciste hoy.");
        return "redirect:/mi-bienestar";
    }

    // ── ENTRENADOR ───────────────────────────────────────────────────────────

    /** GET /bienestar → semáforo del día para el entrenador. */
    @GetMapping("/bienestar")
    public String dia(Model model) {
        model.addAttribute("resumen", bienestarService.resumenDelDia());
        return "bienestar/dia";
    }
}
