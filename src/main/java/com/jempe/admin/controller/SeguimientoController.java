package com.jempe.admin.controller;

import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.service.MedicionForm;
import com.jempe.admin.service.PerfilAtletaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Seguimiento de atletas: solo ENTRENADOR (regla en SecurityConfig). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/seguimiento")
public class SeguimientoController {

    private final PerfilAtletaService perfilAtletaService;

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("filas", perfilAtletaService.listaSeguimiento());
        return "seguimiento/list";
    }

    @GetMapping("/atleta/{id}")
    public String atleta(@PathVariable Long id, Model model) {
        return vista(id, new MedicionForm(), model);
    }

    @PostMapping("/atleta/{id}/medicion")
    public String registrarMedicion(@PathVariable Long id,
                                    @Valid @ModelAttribute("medicion") MedicionForm form, BindingResult br,
                                    Principal principal, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return vista(id, form, model);
        }
        perfilAtletaService.registrarMedicion(id, form, principal.getName());
        ra.addFlashAttribute("exito", "Medición registrada.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    @PostMapping("/atleta/{id}/visibilidad")
    public String visibilidad(@PathVariable Long id, @RequestParam boolean visible, RedirectAttributes ra) {
        perfilAtletaService.cambiarVisibilidadSensibles(id, visible);
        ra.addFlashAttribute("exito", visible
                ? "El atleta ahora ve su % de grasa y masa muscular."
                : "El atleta ya no ve su % de grasa ni su masa muscular.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    /** Atleta inexistente: 404. */
    @ExceptionHandler(IllegalArgumentException.class)
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NOT_FOUND)
    public String noEncontrado(Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not Found");
        model.addAttribute("message", "La página que buscas no existe.");
        return "error";
    }

    private String vista(Long id, MedicionForm form, Model model) {
        model.addAttribute("atleta", perfilAtletaService.fichaParaEntrenador(id));
        model.addAttribute("medicion", form);
        model.addAttribute("metodos", MedicionBiometrica.Metodo.values());
        return "seguimiento/atleta";
    }
}
