package com.jempe.admin.service;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.entity.Usuario;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Datos que ven PADRE y DEPORTISTA, siempre filtrados por el usuario logueado.
 *
 * Proteccion contra IDOR: el padre nunca elige "de quien" ver datos con un id
 * libre. Si pide /mi-familia/atleta/{id}, aqui se verifica que ese atleta sea
 * su hijo; si no lo es, se responde "no encontrado" (no revela que existe).
 *
 * Datos sensibles: el PADRE los ve; el DEPORTISTA solo si el entrenador lo habilito.
 */
@Service
@RequiredArgsConstructor
public class MiEspacioService {

    private final UsuarioRepository usuarioRepo;
    private final AtletaRepository atletaRepo;
    private final PerfilAtletaService perfilAtletaService;

    /** Se lanza cuando alguien pide datos que no son suyos. El controlador responde 404. */
    public static class NoEsTuyo extends RuntimeException {
        public NoEsTuyo() { super("Recurso no encontrado"); }
    }

    /** Fichas de los hijos del padre/tutor con sesión iniciada. */
    @Transactional(readOnly = true)
    public List<FichaAtleta> hijosDe(String username) {
        Usuario u = usuario(username);
        if (u.getPadreTutor() == null) {
            return List.of();
        }
        return u.getPadreTutor().getAtletas().stream()
                .sorted(Comparator.comparing(Atleta::getNombre))
                .map(a -> perfilAtletaService.ficha(a, FichaAtleta.Vista.PADRE))
                .toList();
    }

    /** Ficha de un hijo concreto; verifica que pertenezca a ese padre. */
    @Transactional(readOnly = true)
    public FichaAtleta hijoDe(String username, Long atletaId) {
        Usuario u = usuario(username);
        Atleta a = atletaRepo.findById(atletaId).orElseThrow(NoEsTuyo::new);
        boolean esSuHijo = u.getPadreTutor() != null
                && a.getPadreTutor() != null
                && Objects.equals(a.getPadreTutor().getId(), u.getPadreTutor().getId());
        if (!esSuHijo) {
            throw new NoEsTuyo();
        }
        return perfilAtletaService.ficha(a, FichaAtleta.Vista.PADRE);
    }

    /** Ficha del propio deportista con sesión iniciada. */
    @Transactional(readOnly = true)
    public FichaAtleta perfilDe(String username) {
        return perfilAtletaService.ficha(atletaDe(username), FichaAtleta.Vista.DEPORTISTA);
    }

    /** El atleta vinculado a una cuenta DEPORTISTA. */
    /** Id del atleta asociado a la cuenta del deportista. */
    @Transactional(readOnly = true)
    public Long atletaIdDe(String username) {
        return atletaDe(username).getId();
    }

    private Atleta atletaDe(String username) {
        Usuario u = usuario(username);
        if (u.getAtleta() == null) {
            throw new NoEsTuyo();
        }
        return u.getAtleta();
    }

    private Usuario usuario(String username) {
        return usuarioRepo.findByUsernameIgnoreCase(username).orElseThrow(NoEsTuyo::new);
    }
}
