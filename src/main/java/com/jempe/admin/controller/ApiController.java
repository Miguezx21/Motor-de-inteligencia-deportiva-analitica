package com.jempe.admin.controller;

import com.jempe.admin.entity.Sesion;
import com.jempe.admin.repository.SesionRepository;
import com.jempe.admin.repository.PadreTutorRepository;
import com.jempe.admin.service.AtletaService;
import com.jempe.admin.util.CedulaValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints auxiliares.
 * GET /api/sesiones-por-entrenador?entrenadorId=X
 * GET /api/atletas-por-sesion?sesionId=X
 * GET /api/atletas-activos
 * GET /api/padres                     (lista para el formulario de atleta)
 * GET /api/validar-cedula?cedula=X    (validacion en vivo del formulario)
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final SesionRepository sesionRepo;
    private final AtletaService atletaService;
    private final PadreTutorRepository padreRepo;
    private final CedulaValidator cedulaValidator;

    /** GET /api/sesiones-por-entrenador → sesiones de un entrenador (JSON). */
    @GetMapping("/sesiones-por-entrenador")
    public List<Map<String, Object>> sesionesPorEntrenador(@RequestParam Long entrenadorId) {
        return sesionRepo.findByEntrenadorId(entrenadorId).stream()
                .map(s -> Map.<String, Object>of("id", s.getId(), "nombre", s.getNombre()))
                .toList();
    }

    /** GET /api/atletas-por-sesion → atletas de una sesión (JSON). */
    @GetMapping("/atletas-por-sesion")
    public List<Map<String, Object>> atletasPorSesion(@RequestParam Long sesionId) {
        return sesionRepo.findById(sesionId)
                .map(Sesion::getAtletas)
                .orElse(List.of())
                .stream()
                .map(a -> Map.<String, Object>of(
                        "id", a.getId(),
                        "nombre", a.getNombre() + " " + a.getApellido()))
                .toList();
    }

    /** GET /api/padres → lista de padres (JSON para formularios). */
    @GetMapping("/padres")
    public List<Map<String, Object>> padres() {
        return padreRepo.findAll().stream()
                .map(p -> Map.<String, Object>of(
                        "id", p.getId(),
                        "texto", p.getNombre() + " " + p.getApellido() + " (" + p.getCedula() + ")"))
                .toList();
    }

    /** GET /api/validar-cedula → valida una cédula en vivo (JSON). */
    @GetMapping("/validar-cedula")
    public Map<String, Object> validarCedula(@RequestParam String cedula) {
        return Map.of("valida", cedulaValidator.validar(cedula));
    }

    /** GET /api/atletas-activos → atletas activos (JSON). */
    @GetMapping("/atletas-activos")
    public List<Map<String, Object>> atletasActivos() {
        return atletaService.findAllActivos().stream()
                .map(a -> Map.<String, Object>of(
                        "id", a.getId(),
                        "nombre", a.getNombre() + " " + a.getApellido()))
                .toList();
    }
}
