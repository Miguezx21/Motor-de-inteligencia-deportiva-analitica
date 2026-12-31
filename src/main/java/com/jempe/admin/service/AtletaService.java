package com.jempe.admin.service;
import com.jempe.admin.entity.Atleta;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.CategoriaRepository;
import com.jempe.admin.repository.PadreTutorRepository;
import com.jempe.admin.util.CedulaValidator;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de negocio de los atletas: valida la cédula (Módulo 10), exige padre/tutor
 * si el atleta es menor y protege los campos de privacidad al editar.
 */
@Service @RequiredArgsConstructor
public class AtletaService {
    private final AtletaRepository repo;
    private final CedulaValidator cedulaValidator;
    private final CategoriaRepository categoriaRepo;
    private final PadreTutorRepository padreRepo;

    public static final String MENSAJE_MENOR_SIN_PADRE =
            "Este atleta es menor de edad: asígnale un padre o tutor. Si aún no está registrado, "
            + "usa «Registrar padre/tutor» y luego vuelve a esta pestaña.";

    public List<Atleta> findAll() { return repo.findAll(); }
    public Optional<Atleta> findById(Long id) { return repo.findById(id); }
    public List<Atleta> findAllActivos() { return repo.findAllActivos(); }
    public List<Atleta> findAllConRelaciones() { return repo.findAllConRelaciones(); }

    public Atleta save(Atleta atleta) {
        cedulaValidator.validarOLanzar(atleta.getCedula());
        if (atleta.getId() == null && repo.existsByCedula(atleta.getCedula()))
            throw new IllegalArgumentException("Ya existe un atleta registrado con la cédula: " + atleta.getCedula());
        resolverRelaciones(atleta);
        // La visibilidad de datos sensibles la decide el ENTRENADOR, no el formulario del ADMIN.
        if (atleta.getId() != null) {
            repo.findById(atleta.getId()).ifPresent(actual -> {
                atleta.setMostrarDatosSensibles(actual.getMostrarDatosSensibles());
                atleta.setMostrarArquetipo(actual.getMostrarArquetipo());
            });
        }
        return repo.save(atleta);
    }

    /**
     * El formulario envia solo los ids de categoria y padre. Si el select queda en
     * "Sin asignar", Spring igual crea un PadreTutor vacio (id null) y Hibernate
     * falla al guardar con un error 500. Aqui se cargan las entidades reales:
     * la categoria es obligatoria y el padre es opcional (un atleta mayor de edad
     * puede no tenerlo). Un MENOR de edad si necesita padre/tutor: sin el no se
     * podria dar el consentimiento de datos ni invitarlo a tener cuenta.
     */
    private void resolverRelaciones(Atleta atleta) {
        Long categoriaId = atleta.getCategoria() != null ? atleta.getCategoria().getId() : null;
        if (categoriaId == null) {
            throw new IllegalArgumentException("Elige una categoría.");
        }
        atleta.setCategoria(categoriaRepo.findById(categoriaId)
                .orElseThrow(() -> new IllegalArgumentException("La categoría elegida no existe.")));

        Long padreId = atleta.getPadreTutor() != null ? atleta.getPadreTutor().getId() : null;
        atleta.setPadreTutor(padreId == null ? null : padreRepo.findById(padreId)
                .orElseThrow(() -> new IllegalArgumentException("El padre/tutor elegido no existe.")));

        if (atleta.getPadreTutor() == null && ReglasCuenta.esMenorDeEdad(atleta.getFechaNacimiento())) {
            throw new IllegalArgumentException(MENSAJE_MENOR_SIN_PADRE);
        }
    }

    public void deleteById(Long id) { 
        try {
            repo.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("No se puede eliminar: el atleta tiene datos asociados (mediciones, cuenta, etc.)");
        }   
    }
}

