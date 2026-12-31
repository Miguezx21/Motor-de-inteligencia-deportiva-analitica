package com.jempe.admin.controller;

import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.service.MedicionForm;
import com.jempe.admin.service.PerfilAtletaService;
import com.jempe.admin.service.PruebaService;
import com.jempe.admin.service.ResultadoForm;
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
    private final PruebaService pruebaService;

    /** GET /seguimiento → atletas con su semáforo de bienestar. */
    @GetMapping
    public String lista(Model model) {
        model.addAttribute("filas", perfilAtletaService.listaSeguimiento());
        return "seguimiento/list";
    }

    /** GET /seguimiento/atleta/{id} → ficha completa del atleta para el entrenador. */
    @GetMapping("/atleta/{id}")
    public String atleta(@PathVariable Long id, Model model) {
        return vista(id, new MedicionForm(), new ResultadoForm(), model);
    }

    /** POST .../medicion → registra una medición biométrica. */
    @PostMapping("/atleta/{id}/medicion")
    public String registrarMedicion(@PathVariable Long id,
                                    @Valid @ModelAttribute("medicion") MedicionForm form, BindingResult br,
                                    Principal principal, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return vista(id, form, new ResultadoForm(), model);
        }
        perfilAtletaService.registrarMedicion(id, form, principal.getName());
        ra.addFlashAttribute("exito", "Medición registrada.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    /** POST .../resultado → registra el resultado de una prueba. */
    @PostMapping("/atleta/{id}/resultado")
    public String registrarResultado(@PathVariable Long id,
                                     @Valid @ModelAttribute("resultado") ResultadoForm form, BindingResult br,
                                     Principal principal, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return vista(id, new MedicionForm(), form, model);
        }
        pruebaService.registrarResultado(id, form, principal.getName());
        ra.addFlashAttribute("exito", "Resultado registrado.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    /** POST .../repetir → marca una prueba para repetir. */
    @PostMapping("/atleta/{id}/repetir")
    public String pedirRepetir(@PathVariable Long id, @RequestParam Long pruebaId,
                               Principal principal, RedirectAttributes ra) {
        pruebaService.pedirRepetir(id, pruebaId, principal.getName());
        ra.addFlashAttribute("exito", "Prueba marcada como pendiente para el atleta.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    /** POST .../mejor-vuelta → guarda el mejor tiempo de vuelta. */
    @PostMapping("/atleta/{id}/mejor-vuelta")
    public String mejorVuelta(@PathVariable Long id, @RequestParam(required = false) Double mejorVueltaSeg,
                              RedirectAttributes ra) {
        perfilAtletaService.guardarMejorVuelta(id, mejorVueltaSeg);
        ra.addFlashAttribute("exito", "Mejor tiempo de vuelta actualizado.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    /** POST .../arquetipo-visible → habilita que el atleta vea su arquetipo. */
    @PostMapping("/atleta/{id}/arquetipo-visible")
    public String visibilidadArquetipo(@PathVariable Long id, @RequestParam boolean visible, RedirectAttributes ra) {
        perfilAtletaService.cambiarVisibilidadArquetipo(id, visible);
        ra.addFlashAttribute("exito", visible
                ? "El atleta y su padre ahora ven su perfil de patinador."
                : "El atleta y su padre ya no ven su perfil de patinador.");
        return "redirect:/seguimiento/atleta/" + id;
    }

    /** POST .../visibilidad → habilita que el atleta vea sus datos sensibles. */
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

    private String vista(Long id, MedicionForm form, ResultadoForm resultado, Model model) {
        model.addAttribute("atleta", perfilAtletaService.fichaParaEntrenador(id));
        model.addAttribute("medicion", form);
        model.addAttribute("resultado", resultado);
        model.addAttribute("pruebas", pruebaService.activas());
        model.addAttribute("metodos", MedicionBiometrica.Metodo.values());
        return "seguimiento/atleta";
    }
}
