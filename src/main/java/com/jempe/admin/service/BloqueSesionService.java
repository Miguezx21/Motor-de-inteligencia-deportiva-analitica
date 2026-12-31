package com.jempe.admin.service;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bloques de una SESION: agregar, eliminar, reordenar, copiar desde una plantilla
 * del propio entrenador y guardar la sesion actual como plantilla privada.
 */
@Service
@RequiredArgsConstructor
public class BloqueSesionService {

    private final SesionRepository sesionRepo;
    private final BloqueSesionRepository bloqueRepo;
    private final PlantillaSesionRepository plantillaRepo;
    private final BloquePlantillaRepository bloquePlantillaRepo;
    private final UsuarioRepository usuarioRepo;

    /** Bloques de una sesión, en orden. */
    @Transactional(readOnly = true)
    public List<BloqueSesion> bloquesDe(Long sesionId) {
        return bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId);
    }

    /** Añade un bloque al final de la sesión. */
    @Transactional
    public void agregar(Long sesionId, BloqueForm f) {
        Sesion s = sesionRepo.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión no encontrada"));
        BloqueSesion b = new BloqueSesion();
        b.setSesion(s);
        aplicar(f, b);
        b.setOrden(siguienteOrden(bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId)));
        bloqueRepo.save(b);
    }

    /** Elimina un bloque y reordena los restantes. */
    @Transactional
    public void eliminar(Long sesionId, Long bloqueId) {
        BloqueSesion b = bloqueRepo.findById(bloqueId).orElse(null);
        if (b == null || !b.getSesion().getId().equals(sesionId)) return;
        bloqueRepo.delete(b);
        resecuenciar(bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId));
    }

    /** Sube o baja un bloque (cambia su orden). */
    @Transactional
    public void mover(Long sesionId, Long bloqueId, int dir) {
        List<BloqueSesion> l = bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId);
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).getId().equals(bloqueId)) {
                int j = i + dir;
                if (j >= 0 && j < l.size()) {
                    int tmp = l.get(i).getOrden();
                    l.get(i).setOrden(l.get(j).getOrden());
                    l.get(j).setOrden(tmp);
                }
                return;
            }
        }
    }

    /** Copia los bloques de una plantilla del propio entrenador al final de la sesion. */
    /** Copia los bloques de una plantilla del entrenador a la sesión. */
    @Transactional
    public void copiarDesdePlantilla(Long sesionId, Long plantillaId, String username) {
        Entrenador e = entrenadorDe(username);
        PlantillaSesion p = plantillaRepo.findById(plantillaId).orElse(null);
        if (p == null || !p.getEntrenador().getId().equals(e.getId())) {
            throw new IllegalArgumentException("Plantilla no encontrada");
        }
        Sesion s = sesionRepo.findById(sesionId)
                .orElseThrow(() -> new IllegalArgumentException("Sesión no encontrada"));
        int orden = siguienteOrden(bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId));
        for (BloquePlantilla bp : bloquePlantillaRepo.findByPlantillaIdOrderByOrdenAsc(plantillaId)) {
            BloqueSesion b = new BloqueSesion();
            b.setSesion(s);
            copiar(bp, b);
            b.setOrden(orden++);
            bloqueRepo.save(b);
        }
    }

    /** Guarda los bloques de la sesion como una plantilla privada del entrenador. */
    /** Guarda los bloques actuales de la sesión como una plantilla reutilizable. */
    @Transactional
    public Long guardarComoPlantilla(Long sesionId, String nombre, String username) {
        Entrenador e = entrenadorDe(username);
        List<BloqueSesion> bloques = bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId);
        PlantillaSesion p = new PlantillaSesion();
        p.setEntrenador(e);
        p.setNombre(nombre);
        p.setCreadoEn(LocalDateTime.now());
        plantillaRepo.save(p);
        int orden = 1;
        for (BloqueSesion b : bloques) {
            BloquePlantilla bp = new BloquePlantilla();
            bp.setPlantilla(p);
            copiar(b, bp);
            bp.setOrden(orden++);
            bloquePlantillaRepo.save(bp);
        }
        return p.getId();
    }

    /** Un atleta con su ritmo objetivo en un bloque: mejor vuelta y objetivo calculado. */
    public record RitmoAtleta(String nombre, Double mejorVuelta, Double objetivo) { }

    /**
     * Ritmo objetivo por bloque de la sesion. Por cada bloque con % de esfuerzo,
     * y por cada atleta asignado: objetivo = mejor_vuelta / (esfuerzo/100).
     * Clave del mapa = id del bloque. Solo incluye bloques con atletas.
     */
    /** Calcula el ritmo objetivo de cada atleta en cada bloque (según su mejor vuelta y el esfuerzo %). */
    @Transactional(readOnly = true)
    public Map<Long, List<RitmoAtleta>> ritmos(Long sesionId) {
        Sesion s = sesionRepo.findByIdConAtletas(sesionId).orElse(null);
        if (s == null) return Map.of();
        List<Atleta> atletas = s.getAtletas() == null ? List.of() : s.getAtletas();
        if (atletas.isEmpty()) return Map.of();
        Map<Long, List<RitmoAtleta>> out = new LinkedHashMap<>();
        for (BloqueSesion b : bloqueRepo.findBySesionIdOrderByOrdenAsc(sesionId)) {
            if (b.getEsfuerzoPct() == null || b.getEsfuerzoPct() <= 0) continue;
            double factor = b.getEsfuerzoPct() / 100.0;
            List<RitmoAtleta> rit = new ArrayList<>();
            for (Atleta a : atletas) {
                Double mejor = a.getMejorVueltaSeg();
                Double obj = mejor != null ? Math.round(mejor / factor * 10.0) / 10.0 : null;
                rit.add(new RitmoAtleta(a.getNombre() + " " + a.getApellido(), mejor, obj));
            }
            out.put(b.getId(), rit);
        }
        return out;
    }

    private Entrenador entrenadorDe(String username) {
        Usuario u = usuarioRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (u.getEntrenador() == null) {
            throw new IllegalStateException("La cuenta no está vinculada a un entrenador");
        }
        return u.getEntrenador();
    }

    private static int siguienteOrden(List<? extends BloqueBase> l) {
        return l.isEmpty() ? 1 : l.get(l.size() - 1).getOrden() + 1;
    }

    private static void resecuenciar(List<? extends BloqueBase> l) {
        int o = 1;
        for (BloqueBase b : l) b.setOrden(o++);
    }

    /** Vuelca un formulario sobre un bloque (de sesion o de plantilla). */
    static void aplicar(BloqueForm f, BloqueBase b) {
        b.setTipo(f.getTipo());
        b.setNombre(f.getNombre());
        b.setSeries(f.getSeries());
        b.setRepeticiones(f.getRepeticiones());
        b.setDistanciaM(f.getDistanciaM());
        b.setDuracionMin(f.getDuracionMin());
        b.setEsfuerzoPct(f.getEsfuerzoPct());
        b.setDescripcion(f.getDescripcion());
    }

    /** Copia los datos de un bloque a otro (p. ej. plantilla -> sesion). */
    static void copiar(BloqueBase src, BloqueBase dst) {
        dst.setTipo(src.getTipo());
        dst.setNombre(src.getNombre());
        dst.setSeries(src.getSeries());
        dst.setRepeticiones(src.getRepeticiones());
        dst.setDistanciaM(src.getDistanciaM());
        dst.setDuracionMin(src.getDuracionMin());
        dst.setEsfuerzoPct(src.getEsfuerzoPct());
        dst.setDescripcion(src.getDescripcion());
    }
}
