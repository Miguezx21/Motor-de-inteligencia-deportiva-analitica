package com.jempe.admin.service;
import com.jempe.admin.entity.Categoria;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.CategoriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service @RequiredArgsConstructor
public class CategoriaService {
    private final CategoriaRepository repo;
    private final AtletaRepository atletaRepo;
    public List<Categoria> findAll() { return repo.findAll(); }
    public Optional<Categoria> findById(Long id) { return repo.findById(id); }
    public Categoria save(Categoria c) { return repo.save(c); }
    /** Solo se elimina una categoria vacia: nunca se borran atletas en cascada. */
    public void deleteById(Long id) {
        long atletas = atletaRepo.countByCategoriaId(id);
        if (atletas > 0) {
            throw new IllegalStateException("No se puede eliminar: la categoría tiene " + atletas
                    + " atleta(s). Cámbialos de categoría primero.");
        }
        repo.deleteById(id);
    }
}
