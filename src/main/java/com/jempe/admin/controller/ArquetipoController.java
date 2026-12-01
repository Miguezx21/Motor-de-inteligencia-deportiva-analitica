package com.jempe.admin.controller;

import com.jempe.admin.entity.Arquetipo;
import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.entity.PerfilReferencia;
import com.jempe.admin.service.ArquetipoService;
import com.jempe.admin.service.ReferenciasForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * Perfiles de referencia de los arquetipos: solo ENTRENADOR (regla en SecurityConfig).
 * Una tabla por rama: filas = variables, columnas = arquetipos,
 * cada celda = valor tipico y tolerancia.
 */
@Controller
@RequiredArgsConstructor
@RequestMapping("/arquetipos")
public class ArquetipoController {

    private final ArquetipoService arquetipoService;

    @GetMapping
    public String tabla(@RequestParam(defaultValue = "DAMAS") PerfilDeportista.Rama rama, Model model) {
        ReferenciasForm form = new ReferenciasForm();
        form.setRama(rama);
        Map<String, PerfilReferencia> actuales = arquetipoService.referencias(rama);
        for (ArquetipoService.Variable v : arquetipoService.variables()) {
            for (Arquetipo a : arquetipoService.arquetipos()) {
                ReferenciasForm.Celda c = new ReferenciasForm.Celda();
                c.setArquetipoId(a.getId());
                c.setVariable(v.clave());
                PerfilReferencia r = actuales.get(a.getId() + "|" + v.clave());
                if (r != null) {
                    c.setValorTipico(r.getValorTipico());
                    c.setTolerancia(r.getTolerancia());
                }
                form.getCeldas().add(c);
            }
        }
        return vista(model, form, List.of());
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("form") ReferenciasForm form, Model model, RedirectAttributes ra) {
        List<String> errores = arquetipoService.guardarReferencias(form.getRama(), form.getCeldas());
        if (!errores.isEmpty()) {
            return vista(model, form, errores);
        }
        ra.addFlashAttribute("exito", "Perfiles de referencia guardados para la rama " + form.getRama().getEtiqueta() + ".");
        return "redirect:/arquetipos?rama=" + form.getRama();
    }

    private String vista(Model model, ReferenciasForm form, List<String> errores) {
        model.addAttribute("form", form);
        model.addAttribute("errores", errores);
        model.addAttribute("ramas", PerfilDeportista.Rama.values());
        model.addAttribute("arquetipos", arquetipoService.arquetipos());
        model.addAttribute("variables", arquetipoService.variables());
        return "arquetipos/referencias";
    }
}
