package com.jempe.admin.service;
import com.jempe.admin.entity.PadreTutor;
import com.jempe.admin.repository.PadreTutorRepository;
import com.jempe.admin.util.CedulaValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de negocio de los padres/tutores (incluye la validación de cédula).
 */
@Service @RequiredArgsConstructor
public class PadreTutorService {
    private final PadreTutorRepository repo;
    private final CedulaValidator cedulaValidator;

    public List<PadreTutor> findAll() { return repo.findAll(); }
    public Optional<PadreTutor> findById(Long id) { return repo.findById(id); }

    public PadreTutor save(PadreTutor p) {
        cedulaValidator.validarOLanzar(p.getCedula());
        if (p.getId() == null && repo.existsByCedula(p.getCedula()))
            throw new IllegalArgumentException("Ya existe un padre/tutor con esa cédula: " + p.getCedula());
        // El consentimiento solo lo da el propio padre al activar su cuenta:
        // el formulario del ADMIN no lo trae, asi que se conserva el valor guardado.
        if (p.getId() != null) {
            repo.findById(p.getId()).ifPresent(actual -> {
                p.setConsentimientoDatos(actual.getConsentimientoDatos());
                p.setConsentimientoFecha(actual.getConsentimientoFecha());
            });
        }
        return repo.save(p);
    }

    public void deleteById(Long id) { repo.deleteById(id); }
}
