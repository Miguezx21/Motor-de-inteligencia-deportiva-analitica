package com.jempe.admin.controller;

import com.jempe.admin.entity.BloqueBase;
import com.jempe.admin.service.BloqueForm;
import com.jempe.admin.service.PlantillaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Plantillas de sesion privadas del entrenador (Fase 4C). Solo ENTRENADOR (SecurityConfig). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/plantillas")
public class PlantillaController {

    private final PlantillaService service;

    /** GET /plantillas → plantillas del entrenador. */
    @GetMapping
    public String lista(Principal principal, Model model) {
        model.addAttribute("plantillas", service.misPlantillas(principal.getName()));
        return "plantilla/list";
    }

    /** POST /plantillas → crea una plantilla. */
    @PostMapping
    public String crear(@RequestParam String nombre, @RequestParam(required = false) String descripcion,
                        Principal principal, RedirectAttributes ra) {
        if (nombre == null || nombre.isBlank()) {
            ra.addFlashAttribute("error", "Ponle un nombre a la plantilla.");
            return "redirect:/plantillas";
        }
        Long id = service.crear(principal.getName(), nombre.trim(), descripcion);
        ra.addFlashAttribute("exito", "Plantilla creada.");
        return "redirect:/plantillas/" + id;
    }

    /** GET /plantillas/{id} → detalle con sus bloques. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("plantilla", service.mia(principal.getName(), id));
        model.addAttribute("bloques", service.bloquesDe(principal.getName(), id));
        model.addAttribute("tipos", BloqueBase.Tipo.values());
        return "plantilla/detalle";
    }

    /** POST /plantillas/{id}/bloques → añade un bloque. */
    @PostMapping("/{id}/bloques")
    public String agregar(@PathVariable Long id, @Valid @ModelAttribute BloqueForm form, BindingResult br,
                          Principal principal, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("error", "Revisa los datos del bloque.");
            return "redirect:/plantillas/" + id;
        }
        service.agregarBloque(principal.getName(), id, form);
        ra.addFlashAttribute("exito", "Bloque agregado.");
        return "redirect:/plantillas/" + id;
    }

    /** POST .../bloques/{bid}/eliminar → elimina un bloque. */
    @PostMapping("/{id}/bloques/{bid}/eliminar")
    public String eliminarBloque(@PathVariable Long id, @PathVariable Long bid, Principal principal, RedirectAttributes ra) {
        service.eliminarBloque(principal.getName(), id, bid);
        ra.addFlashAttribute("exito", "Bloque eliminado.");
        return "redirect:/plantillas/" + id;
    }

    /** POST .../bloques/{bid}/mover → reordena un bloque. */
    @PostMapping("/{id}/bloques/{bid}/mover")
    public String moverBloque(@PathVariable Long id, @PathVariable Long bid, @RequestParam int dir, Principal principal) {
        service.moverBloque(principal.getName(), id, bid, dir);
        return "redirect:/plantillas/" + id;
    }

    /** POST /plantillas/{id}/eliminar → elimina la plantilla. */
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        service.eliminar(principal.getName(), id);
        ra.addFlashAttribute("exito", "Plantilla eliminada.");
        return "redirect:/plantillas";
    }

    @ExceptionHandler(PlantillaService.NoEsTuya.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrada(Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not Found");
        model.addAttribute("message", "La plantilla que buscas no existe.");
        return "error";
    }
}
