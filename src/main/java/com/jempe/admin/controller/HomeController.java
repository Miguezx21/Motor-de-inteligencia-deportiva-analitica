package com.jempe.admin.controller;

import com.jempe.admin.repository.*;
import com.jempe.admin.service.BienestarService;
import com.jempe.admin.service.MiEspacioService;
import com.jempe.admin.service.PerfilAtletaService;
import org.springframework.security.core.Authentication;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Raíz y panel: '/' redirige al dashboard y '/dashboard' lo muestra según el rol.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final AtletaRepository atletaRepo;
    private final EntrenadorRepository entrenadorRepo;
    private final SesionRepository sesionRepo;
    private final CategoriaRepository categoriaRepo;
    private final MiEspacioService miEspacioService;
    private final BienestarService bienestarService;
    private final PerfilAtletaService perfilAtletaService;

    /** GET / → redirige al dashboard. */
    @GetMapping("/")
    public String root() { return "redirect:/dashboard"; }

    /** GET /dashboard → panel principal según el rol. */
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        model.addAttribute("totalAtletas",     atletaRepo.count());
        model.addAttribute("totalEntrenadores", entrenadorRepo.count());
        model.addAttribute("totalSesiones",    sesionRepo.count());
        model.addAttribute("totalCategorias",  categoriaRepo.count());
        boolean esDeportista = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_DEPORTISTA".equals(a.getAuthority()));
        if (esDeportista) {
            try {
                Long atletaId = miEspacioService.atletaIdDe(auth.getName());
                model.addAttribute("bienestarHoy", bienestarService.deHoy(atletaId).orElse(null));
            } catch (MiEspacioService.NoEsTuyo sinAtleta) {
                // Cuenta DEPORTISTA sin atleta vinculado (p. ej. un usuario de prueba):
                // el dashboard no debe romperse, simplemente no muestra la tarjeta de hoy.
            }
        }
        boolean esEntrenador = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ENTRENADOR".equals(a.getAuthority()));
        if (esEntrenador) {
            model.addAttribute("seguimiento", perfilAtletaService.listaSeguimiento());
        }
        return "dashboard";
    }
}
