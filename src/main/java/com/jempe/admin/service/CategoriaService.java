package com.jempe.admin.service;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.entity.Categoria;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.CategoriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Las categorias son un CATALOGO FIJO (migracion V6): la app solo las consulta.
 * No hay crear, editar ni borrar.
 */
@Service @RequiredArgsConstructor
public class CategoriaService {
    private final CategoriaRepository repo;
    private final AtletaRepository atletaRepo;

    /** Fila del listado de categorias con cuantos atletas tiene cada una. */
    public record CategoriaResumen(Long id, String nombre, String rangoEdad, String descripcion, long atletas) { }

    /** Atleta dentro de una categoria (solo datos de ficha: nada de salud). */
    public record AtletaEnCategoria(Long id, String nombreCompleto, java.time.LocalDate fechaNacimiento,
                                    String especialidad, boolean activo) { }

    public List<Categoria> findAll() { return repo.findAll(); }
    public Optional<Categoria> findById(Long id) { return repo.findById(id); }

    @Transactional(readOnly = true)
    public List<CategoriaResumen> resumen() {
        return repo.findAll().stream()
                .map(c -> new CategoriaResumen(c.getId(), c.getNombre(), c.getRangoEdad(), c.getDescripcion(),
                        atletaRepo.countByCategoriaId(c.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AtletaEnCategoria> atletasDe(Long categoriaId) {
        return atletaRepo.findByCategoriaIdOrderByApellidoAscNombreAsc(categoriaId).stream()
                .map((Atleta a) -> new AtletaEnCategoria(a.getId(), a.getApellido() + " " + a.getNombre(),
                        a.getFechaNacimiento(), a.getEspecialidad(), Boolean.TRUE.equals(a.getActivo())))
                .toList();
    }
}
