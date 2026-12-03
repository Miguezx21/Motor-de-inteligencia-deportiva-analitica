package com.jempe.admin.service;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Plantillas de sesion PRIVADAS: cada entrenador solo ve y edita las suyas.
 * Toda operacion verifica que la plantilla pertenezca al entrenador del usuario.
 */
@Service
@RequiredArgsConstructor
public class PlantillaService {

    private final PlantillaSesionRepository plantillaRepo;
    private final BloquePlantillaRepository bloqueRepo;
    private final UsuarioRepository usuarioRepo;

    /** La plantilla no existe o no es del entrenador que mira: se trata como 404. */
    public static class NoEsTuya extends RuntimeException {
        public NoEsTuya() { super("Plantilla no encontrada"); }
    }

    @Transactional(readOnly = true)
    public List<PlantillaSesion> misPlantillas(String username) {
        return plantillaRepo.findByEntrenadorIdOrderByNombreAsc(entrenadorDe(username).getId());
    }

    @Transactional
    public Long crear(String username, String nombre, String descripcion) {
        PlantillaSesion p = new PlantillaSesion();
        p.setEntrenador(entrenadorDe(username));
        p.setNombre(nombre);
        p.setDescripcion(limpio(descripcion));
        p.setCreadoEn(LocalDateTime.now());
        return plantillaRepo.save(p).getId();
    }

    @Transactional(readOnly = true)
    public PlantillaSesion mia(String username, Long id) {
        Entrenador e = entrenadorDe(username);
        PlantillaSesion p = plantillaRepo.findById(id).orElseThrow(NoEsTuya::new);
        if (!p.getEntrenador().getId().equals(e.getId())) throw new NoEsTuya();
        return p;
    }

    @Transactional(readOnly = true)
    public List<BloquePlantilla> bloquesDe(String username, Long plantillaId) {
        mia(username, plantillaId);
        return bloqueRepo.findByPlantillaIdOrderByOrdenAsc(plantillaId);
    }

    @Transactional
    public void agregarBloque(String username, Long plantillaId, BloqueForm f) {
        PlantillaSesion p = mia(username, plantillaId);
        BloquePlantilla b = new BloquePlantilla();
        b.setPlantilla(p);
        BloqueSesionService.aplicar(f, b);
        List<BloquePlantilla> l = bloqueRepo.findByPlantillaIdOrderByOrdenAsc(plantillaId);
        b.setOrden(l.isEmpty() ? 1 : l.get(l.size() - 1).getOrden() + 1);
        bloqueRepo.save(b);
    }

    @Transactional
    public void eliminarBloque(String username, Long plantillaId, Long bloqueId) {
        mia(username, plantillaId);
        BloquePlantilla b = bloqueRepo.findById(bloqueId).orElse(null);
        if (b == null || !b.getPlantilla().getId().equals(plantillaId)) return;
        bloqueRepo.delete(b);
        int o = 1;
        for (BloquePlantilla x : bloqueRepo.findByPlantillaIdOrderByOrdenAsc(plantillaId)) x.setOrden(o++);
    }

    @Transactional
    public void moverBloque(String username, Long plantillaId, Long bloqueId, int dir) {
        mia(username, plantillaId);
        List<BloquePlantilla> l = bloqueRepo.findByPlantillaIdOrderByOrdenAsc(plantillaId);
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).getId().equals(bloqueId)) {
                int j = i + dir;
                if (j >= 0 && j < l.size()) {
                    int t = l.get(i).getOrden();
                    l.get(i).setOrden(l.get(j).getOrden());
                    l.get(j).setOrden(t);
                }
                return;
            }
        }
    }

    @Transactional
    public void eliminar(String username, Long plantillaId) {
        plantillaRepo.delete(mia(username, plantillaId));
    }

    private Entrenador entrenadorDe(String username) {
        Usuario u = usuarioRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (u.getEntrenador() == null) {
            throw new IllegalStateException("La cuenta no está vinculada a un entrenador");
        }
        return u.getEntrenador();
    }

    private static String limpio(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
