package com.jempe.admin.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Muestra la pantalla de inicio de sesión. El POST del login lo procesa
 * Spring Security, no este controlador.
 */
@Controller
public class LoginController {
    /** GET /login → muestra el formulario de inicio de sesión. */
    @GetMapping("/login")
    public String login() { return "login"; }
}
