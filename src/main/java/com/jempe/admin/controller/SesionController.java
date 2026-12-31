package com.jempe.admin.controller;

import com.jempe.admin.entity.BloqueBase;
import com.jempe.admin.entity.PlantillaSesion;
import com.jempe.admin.entity.Sesion;
import com.jempe.admin.repository.SesionRepository;
import com.jempe.admin.service.AtletaService;
import com.jempe.admin.service.BloqueForm;
import com.jempe.admin.service.BloqueSesionService;
import com.jempe.admin.service.PlantillaService;
import com.jempe.admin.service.EntrenadorService;
import com.jempe.admin.service.SesionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/**
 * Rutas /sesiones: CRUD de sesiones y edición de sus bloques.
 * Las gestiona el ENTRENADOR; el ADMIN solo consulta el listado.
 */
@Controller @RequiredArgsConstructor
@RequestMapping("/sesiones")
public class SesionController {
    private final SesionService service;
    private final EntrenadorService entrenadorService;
    private final AtletaService atletaService;
    private final SesionRepository sesionRepository;
    private final BloqueSesionService bloqueSesionService;
    private final PlantillaService plantillaService;

    private void populateForm(Model model) {
        model.addAttribute("entrenadores", entrenadorService.findAll());
        model.addAttribute("atletasActivos", atletaService.findAllActivos());
    }

    /** GET /sesiones → listado de sesiones. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("sesiones", service.findAllConRelaciones());
        return "sesion/list";
    }

    /** GET /sesiones/nueva → formulario vacío. */
    @GetMapping("/nueva")
    public String form(Model model) {
        model.addAttribute("sesion", new Sesion());
        populateForm(model);
        return "sesion/form";
    }

    /** GET /sesiones/editar/{id} → formulario con los datos. */
    @GetMapping("/editar/{id}")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return sesionRepository.findByIdConAtletas(id).map(s -> {
            model.addAttribute("sesion", s);
            populateForm(model);
            return "sesion/form";
        }).orElseGet(() -> { ra.addFlashAttribute("error","Sesión no encontrada"); return "redirect:/sesiones"; });
    }

    /** POST /sesiones/guardar → crea/actualiza la sesión con su lista de atletas. */
    @PostMapping("/guardar")
    public String save(@Valid @ModelAttribute("sesion") Sesion sesion, BindingResult br,
                       @RequestParam(value = "atletaIds", required = false) List<Long> atletaIds,
                       Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            populateForm(model);
            return "sesion/form";
        }
        service.save(sesion, atletaIds);
        ra.addFlashAttribute("exito", "Sesión guardada correctamente.");
        return "redirect:/sesiones";
    }

    /** GET /sesiones/{id} → detalle de la sesión con sus bloques. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Principal principal, Model model, RedirectAttributes ra) {
        return sesionRepository.findByIdConAtletas(id).map(s -> {
            model.addAttribute("sesion", s);
            model.addAttribute("bloques", bloqueSesionService.bloquesDe(id));
            model.addAttribute("tipos", BloqueBase.Tipo.values());
            List<PlantillaSesion> mis;
            try { mis = plantillaService.misPlantillas(principal.getName()); }
            catch (RuntimeException ex) { mis = List.of(); }
            model.addAttribute("misPlantillas", mis);
            model.addAttribute("ritmos", bloqueSesionService.ritmos(id));
            return "sesion/detalle";
        }).orElseGet(() -> { ra.addFlashAttribute("error","Sesión no encontrada"); return "redirect:/sesiones"; });
    }

    /** POST /sesiones/{id}/bloques → añade un bloque. */
    @PostMapping("/{id}/bloques")
    public String agregarBloque(@PathVariable Long id, @Valid @ModelAttribute BloqueForm form, BindingResult br,
                                RedirectAttributes ra) {
        if (br.hasErrors()) { ra.addFlashAttribute("error","Revisa los datos del bloque."); return "redirect:/sesiones/" + id; }
        bloqueSesionService.agregar(id, form);
        ra.addFlashAttribute("exito","Bloque agregado.");
        return "redirect:/sesiones/" + id;
    }

    /** POST .../bloques/{bid}/eliminar → elimina un bloque. */
    @PostMapping("/{id}/bloques/{bid}/eliminar")
    public String eliminarBloque(@PathVariable Long id, @PathVariable Long bid, RedirectAttributes ra) {
        bloqueSesionService.eliminar(id, bid);
        ra.addFlashAttribute("exito","Bloque eliminado.");
        return "redirect:/sesiones/" + id;
    }

    /** POST .../bloques/{bid}/mover → sube o baja un bloque. */
    @PostMapping("/{id}/bloques/{bid}/mover")
    public String moverBloque(@PathVariable Long id, @PathVariable Long bid, @RequestParam int dir) {
        bloqueSesionService.mover(id, bid, dir);
        return "redirect:/sesiones/" + id;
    }

    /** POST .../copiar-plantilla → copia los bloques de una plantilla. */
    @PostMapping("/{id}/copiar-plantilla")
    public String copiar(@PathVariable Long id, @RequestParam Long plantillaId, Principal principal, RedirectAttributes ra) {
        try {
            bloqueSesionService.copiarDesdePlantilla(id, plantillaId, principal.getName());
            ra.addFlashAttribute("exito","Bloques copiados desde la plantilla.");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error","No se pudo copiar la plantilla.");
        }
        return "redirect:/sesiones/" + id;
    }

    /** POST .../guardar-plantilla → guarda la sesión como plantilla. */
    @PostMapping("/{id}/guardar-plantilla")
    public String guardarPlantilla(@PathVariable Long id, @RequestParam String nombre, Principal principal, RedirectAttributes ra) {
        if (nombre == null || nombre.isBlank()) { ra.addFlashAttribute("error","Ponle un nombre a la plantilla."); return "redirect:/sesiones/" + id; }
        Long pid = bloqueSesionService.guardarComoPlantilla(id, nombre.trim(), principal.getName());
        ra.addFlashAttribute("exito","Plantilla guardada.");
        return "redirect:/plantillas/" + pid;
    }

    /** POST /sesiones/eliminar/{id} → elimina la sesión. */
    @PostMapping("/eliminar/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        service.deleteById(id);
        ra.addFlashAttribute("exito", "Sesión eliminada.");
        return "redirect:/sesiones";
    }
}
