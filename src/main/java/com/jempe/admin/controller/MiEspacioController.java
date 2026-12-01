package com.jempe.admin.controller;

import com.jempe.admin.service.MiEspacioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.security.Principal;

/**
 * Espacio propio de PADRE (/mi-familia) y DEPORTISTA (/mi-perfil).
 * El usuario sale SIEMPRE de la sesion (Principal), nunca de un parametro.
 */
@Controller
@RequiredArgsConstructor
public class MiEspacioController {

    private final MiEspacioService miEspacioService;

    @GetMapping("/mi-familia")
    public String miFamilia(Principal principal, Model model) {
        model.addAttribute("hijos", miEspacioService.hijosDe(principal.getName()));
        return "mi/familia";
    }

    @GetMapping("/mi-familia/atleta/{id}")
    public String hijo(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("atleta", miEspacioService.hijoDe(principal.getName(), id));
        model.addAttribute("volver", "/mi-familia");
        return "mi/atleta";
    }

    @GetMapping("/mi-perfil")
    public String miPerfil(Principal principal, Model model) {
        model.addAttribute("atleta", miEspacioService.perfilDe(principal.getName()));
        return "mi/atleta";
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
