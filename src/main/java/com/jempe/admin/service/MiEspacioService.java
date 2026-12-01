package com.jempe.admin.service;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.entity.Sesion;
import com.jempe.admin.entity.Usuario;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Datos que ven PADRE y DEPORTISTA, siempre filtrados por el usuario logueado.
 *
 * Proteccion contra IDOR: el padre nunca elige "de quien" ver datos con un id
 * libre. Si pide /mi-familia/atleta/{id}, aqui se verifica que ese atleta sea
 * su hijo; si no lo es, se responde "no encontrado" (no revela que existe).
 */
@Service
@RequiredArgsConstructor
public class MiEspacioService {

    private final UsuarioRepository usuarioRepo;
    private final AtletaRepository atletaRepo;

    public record SesionVista(String nombre, LocalDateTime fechaInicio, String ubicacion, String estado) { }

    public record AtletaVista(Long id, String nombreCompleto, String categoria, String especialidad,
                              LocalDate fechaNacimiento, List<SesionVista> sesiones) { }

    /** Se lanza cuando alguien pide datos que no son suyos. El controlador responde 404. */
    public static class NoEsTuyo extends RuntimeException {
        public NoEsTuyo() { super("Recurso no encontrado"); }
    }

    @Transactional(readOnly = true)
    public List<AtletaVista> hijosDe(String username) {
        Usuario u = usuario(username);
        if (u.getPadreTutor() == null) {
            return List.of();
        }
        return u.getPadreTutor().getAtletas().stream()
                .sorted(Comparator.comparing(Atleta::getNombre))
                .map(this::vista)
                .toList();
    }

    @Transactional(readOnly = true)
    public AtletaVista hijoDe(String username, Long atletaId) {
        Usuario u = usuario(username);
        Atleta a = atletaRepo.findById(atletaId).orElseThrow(NoEsTuyo::new);
        boolean esSuHijo = u.getPadreTutor() != null
                && a.getPadreTutor() != null
                && Objects.equals(a.getPadreTutor().getId(), u.getPadreTutor().getId());
        if (!esSuHijo) {
            throw new NoEsTuyo();
        }
        return vista(a);
    }

    @Transactional(readOnly = true)
    public AtletaVista perfilDe(String username) {
        Usuario u = usuario(username);
        if (u.getAtleta() == null) {
            throw new NoEsTuyo();
        }
        return vista(u.getAtleta());
    }

    private Usuario usuario(String username) {
        return usuarioRepo.findByUsernameIgnoreCase(username).orElseThrow(NoEsTuyo::new);
    }

    private AtletaVista vista(Atleta a) {
        List<SesionVista> sesiones = a.getSesiones() == null ? List.of() : a.getSesiones().stream()
                .sorted(Comparator.comparing(Sesion::getFechaInicio).reversed())
                .map(s -> new SesionVista(s.getNombre(), s.getFechaInicio(), s.getUbicacion(), s.getEstado()))
                .toList();
        return new AtletaVista(a.getId(), a.getNombre() + " " + a.getApellido(),
                a.getCategoria() != null ? a.getCategoria().getNombre() : "—",
                a.getEspecialidad(), a.getFechaNacimiento(), sesiones);
    }
}
