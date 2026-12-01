package com.jempe.admin.controller;

import com.jempe.admin.entity.PruebaFisica;
import com.jempe.admin.service.PruebaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Catalogo de pruebas fisicas: solo ENTRENADOR (regla en SecurityConfig). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/pruebas")
public class PruebaController {

    private final PruebaService pruebaService;

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("pruebas", pruebaService.catalogo());
        return "pruebas/list";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        return form(model, new PruebaFisica());
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        return form(model, pruebaService.buscar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("prueba") PruebaFisica prueba, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return form(model, prueba);
        }
        try {
            pruebaService.guardar(prueba);
        } catch (IllegalArgumentException ex) {
            br.rejectValue("nombre", "duplicado", ex.getMessage());
            return form(model, prueba);
        }
        ra.addFlashAttribute("exito", "Prueba guardada.");
        return "redirect:/pruebas";
    }

    private String form(Model model, PruebaFisica prueba) {
        model.addAttribute("prueba", prueba);
        model.addAttribute("capacidades", PruebaFisica.Capacidad.values());
        return "pruebas/form";
    }
}
