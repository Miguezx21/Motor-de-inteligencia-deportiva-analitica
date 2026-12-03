package com.jempe.admin.service;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Pruebas fisicas.
 * Una prueba esta PENDIENTE para un atleta si:
 *  - es obligatoria y el atleta nunca la ha hecho, o
 *  - el entrenador pidio repetirla y aun no hay un resultado posterior a ese pedido.
 */
@Service
@RequiredArgsConstructor
public class PruebaService {

    private final PruebaFisicaRepository pruebaRepo;
    private final ResultadoPruebaRepository resultadoRepo;
    private final SolicitudPruebaRepository solicitudRepo;
    private final AtletaRepository atletaRepo;

    // ── Catalogo (ENTRENADOR) ────────────────────────────────────────────────

    public List<PruebaFisica> catalogo() {
        return pruebaRepo.findAllByOrderByCapacidadAscNombreAsc();
    }

    public List<PruebaFisica> activas() {
        return pruebaRepo.findByActivaTrueOrderByCapacidadAscNombreAsc();
    }

    public Optional<PruebaFisica> buscar(Long id) {
        return pruebaRepo.findById(id);
    }

    @Transactional
    public PruebaFisica guardar(PruebaFisica p) {
        boolean repetido = p.getId() == null
                ? pruebaRepo.existsByNombreIgnoreCase(p.getNombre())
                : pruebaRepo.existsByNombreIgnoreCaseAndIdNot(p.getNombre(), p.getId());
        if (repetido) {
            throw new IllegalArgumentException("Ya existe una prueba con ese nombre.");
        }
        // El formulario no envia el codigo: al editar se conserva el que ya tenia.
        if (p.getId() != null) {
            pruebaRepo.findById(p.getId()).ifPresent(actual -> p.setCodigo(actual.getCodigo()));
        }
        return pruebaRepo.save(p);
    }

    // ── Resultados y pendientes ──────────────────────────────────────────────

    @Transactional
    public void registrarResultado(Long atletaId, ResultadoForm f, String entrenador) {
        PruebaFisica prueba = pruebaRepo.findById(f.getPruebaId())
                .filter(p -> Boolean.TRUE.equals(p.getActiva()))
                .orElseThrow(() -> new IllegalArgumentException("Prueba no disponible."));
        ResultadoPrueba r = new ResultadoPrueba();
        r.setAtleta(atleta(atletaId));
        r.setPrueba(prueba);
        r.setFecha(f.getFecha());
        r.setValor(f.getValor());
        r.setFcMedia(f.getFcMedia());
        r.setFcMax(f.getFcMax());
        r.setCondiciones(f.getCondiciones() == null || f.getCondiciones().isBlank() ? null : f.getCondiciones().trim());
        r.setRegistradoPor(entrenador);
        resultadoRepo.save(r);
    }

    @Transactional
    public void pedirRepetir(Long atletaId, Long pruebaId, String entrenador) {
        PruebaFisica prueba = pruebaRepo.findById(pruebaId)
                .orElseThrow(() -> new IllegalArgumentException("Prueba no encontrada."));
        SolicitudPrueba s = new SolicitudPrueba();
        s.setAtleta(atleta(atletaId));
        s.setPrueba(prueba);
        s.setSolicitadaPor(entrenador);
        solicitudRepo.save(s);
    }

    @Transactional(readOnly = true)
    public List<PruebaFisica> pendientes(Long atletaId) {
        List<ResultadoPrueba> resultados = resultadoRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId);
        List<SolicitudPrueba> solicitudes = solicitudRepo.findByAtletaId(atletaId);
        return activas().stream().filter(p -> {
            LocalDateTime ultimoResultado = resultados.stream()
                    .filter(r -> r.getPrueba().getId().equals(p.getId()))
                    .map(ResultadoPrueba::getCreadoEn)
                    .max(LocalDateTime::compareTo).orElse(null);
            if (ultimoResultado == null && Boolean.TRUE.equals(p.getObligatoria())) {
                return true;
            }
            return solicitudes.stream()
                    .filter(s -> s.getPrueba().getId().equals(p.getId()))
                    .anyMatch(s -> ultimoResultado == null || s.getSolicitadaEn().isAfter(ultimoResultado));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<FichaAtleta.Resultado> resultados(Long atletaId) {
        return resultadoRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId).stream()
                .map(r -> new FichaAtleta.Resultado(r.getFecha(), r.getPrueba().getNombre(),
                        r.getPrueba().getCapacidad().getEtiqueta(), r.getValor(), r.getPrueba().getUnidad(),
                        r.getFcMedia(), r.getFcMax(), r.getCondiciones()))
                .toList();
    }

    private Atleta atleta(Long id) {
        return atletaRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Atleta no encontrado."));
    }
}
