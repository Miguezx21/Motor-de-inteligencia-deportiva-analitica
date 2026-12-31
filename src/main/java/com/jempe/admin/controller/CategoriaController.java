package com.jempe.admin.controller;

import com.jempe.admin.entity.Categoria;
import com.jempe.admin.service.CategoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

/**
 * Categorias: catalogo fijo, solo lectura (ADMIN y ENTRENADOR).
 * Se ve cada categoria con los atletas que pertenecen a ella.
 */
@Controller @RequiredArgsConstructor
@RequestMapping("/categorias")
public class CategoriaController {
    private final CategoriaService service;

    /** GET /categorias → listado de categorías. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("categorias", service.resumen());
        return "categoria/list";
    }

    /** GET /categorias/{id} → atletas de la categoría. */
    @GetMapping("/{id}")
    public String atletas(@PathVariable Long id, Model model) {
        Categoria c = service.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("categoria", c);
        model.addAttribute("atletas", service.atletasDe(id));
        return "categoria/atletas";
    }
}
