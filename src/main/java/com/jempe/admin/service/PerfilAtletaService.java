package com.jempe.admin.service;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.entity.MedicionBiometrica;
import com.jempe.admin.entity.PerfilDeportista;
import com.jempe.admin.entity.Sesion;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.MedicionBiometricaRepository;
import com.jempe.admin.repository.PerfilDeportistaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Perfil del deportista y su historial de mediciones.
 *  - El DEPORTISTA llena su autorreporte (y su talla/peso) al activar la cuenta.
 *  - El ENTRENADOR registra mediciones con datos sensibles y decide si el atleta los ve.
 *  - Nadie sobreescribe una medicion: cada cambio es una fila nueva con fecha.
 */
@Service
@RequiredArgsConstructor
public class PerfilAtletaService {

    private final AtletaRepository atletaRepo;
    private final PerfilDeportistaRepository perfilRepo;
    private final MedicionBiometricaRepository medicionRepo;
    private final PruebaService pruebaService;
    private final ArquetipoService arquetipoService;

    /** Fila del listado de Seguimiento (ENTRENADOR). */
    public record FilaSeguimiento(Long atletaId, String nombre, String categoria, String estado,
                                  LocalDate ultimaMedicion, boolean perfilCompleto) { }

    // ── Ficha (lectura) ──────────────────────────────────────────────────────

    /**
     * @param vista quien mira. El DEPORTISTA no ve sus datos sensibles hasta que el
     *              entrenador lo habilite; DEPORTISTA y PADRE no ven el arquetipo
     *              hasta que el entrenador lo apruebe.
     */
    @Transactional(readOnly = true)
    public FichaAtleta ficha(Atleta a, FichaAtleta.Vista vista) {
        boolean visibles = vista != FichaAtleta.Vista.DEPORTISTA || Boolean.TRUE.equals(a.getMostrarDatosSensibles());
        boolean verArquetipo = vista == FichaAtleta.Vista.ENTRENADOR || Boolean.TRUE.equals(a.getMostrarArquetipo());

        FichaAtleta.Perfil perfil = perfilRepo.findByAtletaId(a.getId()).map(p -> new FichaAtleta.Perfil(
                p.getRama() != null ? p.getRama().getEtiqueta() : null,
                p.getModalidadPreferida() != null ? p.getModalidadPreferida().getEtiqueta() : null,
                p.getEstadoActual() != null ? p.getEstadoActual().getEtiqueta() : null,
                p.getEstadoNota(), p.getObjetivoCorto(), p.getObjetivoLargo(), p.getCompetenciaObjetivo(),
                p.getAniosPracticando(), p.getHorasSemanales(), p.getActualizadoEn())).orElse(null);

        List<FichaAtleta.Medicion> mediciones = medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(a.getId())
                .stream()
                .map(m -> new FichaAtleta.Medicion(m.getFecha(), m.getOrigen().getEtiqueta(),
                        m.getTallaCm(), m.getPesoKg(), m.getImc(), m.getEnvergaduraCm(),
                        visibles ? m.getMasaMuscularKg() : null,
                        visibles ? m.getGrasaPct() : null,
                        m.getMetodo() != null ? m.getMetodo().getEtiqueta() : null,
                        m.getNotas(), m.getRegistradoPor()))
                .toList();

        List<FichaAtleta.Sesion> sesiones = a.getSesiones() == null ? List.of() : a.getSesiones().stream()
                .sorted(Comparator.comparing(Sesion::getFechaInicio).reversed())
                .map(s -> new FichaAtleta.Sesion(s.getNombre(), s.getFechaInicio(), s.getUbicacion(), s.getEstado()))
                .toList();

        return new FichaAtleta(a.getId(), a.getNombre() + " " + a.getApellido(),
                a.getCategoria() != null ? a.getCategoria().getNombre() : "—",
                a.getEspecialidad(), a.getFechaNacimiento(), perfil, mediciones,
                visibles, Boolean.TRUE.equals(a.getMostrarDatosSensibles()), sesiones,
                pruebaService.pendientes(a.getId()).stream()
                        .map(p -> new FichaAtleta.Pendiente(p.getId(), p.getNombre(),
                                p.getCapacidad().getEtiqueta(), p.getProtocolo()))
                        .toList(),
                pruebaService.resultados(a.getId()),
                Boolean.TRUE.equals(a.getMostrarArquetipo()),
                verArquetipo ? arquetipoService.analizar(a, visibles) : null);
    }

    @Transactional(readOnly = true)
    public FichaAtleta fichaParaEntrenador(Long atletaId) {
        return ficha(atleta(atletaId), FichaAtleta.Vista.ENTRENADOR);
    }

    @Transactional(readOnly = true)
    public boolean perfilCompleto(Long atletaId) {
        return perfilRepo.findByAtletaId(atletaId).isPresent();
    }

    // ── Autorreporte (DEPORTISTA) ────────────────────────────────────────────

    /** Formulario precargado con lo ultimo que reporto el atleta. */
    @Transactional(readOnly = true)
    public AutorreporteForm formulario(Long atletaId) {
        AutorreporteForm f = new AutorreporteForm();
        perfilRepo.findByAtletaId(atletaId).ifPresent(p -> {
            f.setRama(p.getRama());
            f.setModalidadPreferida(p.getModalidadPreferida());
            f.setEstadoActual(p.getEstadoActual());
            f.setEstadoNota(p.getEstadoNota());
            f.setObjetivoCorto(p.getObjetivoCorto());
            f.setObjetivoLargo(p.getObjetivoLargo());
            f.setCompetenciaObjetivo(p.getCompetenciaObjetivo());
            f.setAniosPracticando(p.getAniosPracticando());
            f.setHorasSemanales(p.getHorasSemanales());
        });
        ultimoAutorreporte(atletaId).ifPresent(m -> {
            f.setTallaCm(m.getTallaCm());
            f.setPesoKg(m.getPesoKg());
            f.setEnvergaduraCm(m.getEnvergaduraCm());
        });
        return f;
    }

    @Transactional
    public void guardarAutorreporte(Long atletaId, AutorreporteForm f, String username) {
        Atleta a = atleta(atletaId);

        PerfilDeportista p = perfilRepo.findByAtletaId(atletaId).orElseGet(() -> {
            PerfilDeportista nuevo = new PerfilDeportista();
            nuevo.setAtleta(a);
            return nuevo;
        });
        p.setRama(f.getRama());
        p.setModalidadPreferida(f.getModalidadPreferida());
        p.setEstadoActual(f.getEstadoActual());
        p.setEstadoNota(limpio(f.getEstadoNota()));
        p.setObjetivoCorto(limpio(f.getObjetivoCorto()));
        p.setObjetivoLargo(limpio(f.getObjetivoLargo()));
        p.setCompetenciaObjetivo(limpio(f.getCompetenciaObjetivo()));
        p.setAniosPracticando(f.getAniosPracticando());
        p.setHorasSemanales(f.getHorasSemanales());
        p.setActualizadoEn(LocalDateTime.now());
        perfilRepo.save(p);

        // Talla/peso/envergadura: solo se guarda una medicion nueva si cambiaron.
        MedicionBiometrica ultima = ultimoAutorreporte(atletaId).orElse(null);
        boolean cambio = ultima == null
                || !Objects.equals(ultima.getTallaCm(), f.getTallaCm())
                || !Objects.equals(ultima.getPesoKg(), f.getPesoKg())
                || !Objects.equals(ultima.getEnvergaduraCm(), f.getEnvergaduraCm());
        if (!cambio) {
            return;
        }
        // Si ya reporto hoy, se corrige esa misma fila en vez de duplicarla.
        MedicionBiometrica m = (ultima != null && LocalDate.now().equals(ultima.getFecha()))
                ? ultima : new MedicionBiometrica();
        m.setAtleta(a);
        m.setFecha(LocalDate.now());
        m.setOrigen(MedicionBiometrica.Origen.AUTOREPORTE);
        m.setMetodo(MedicionBiometrica.Metodo.CINTA_BASCULA);
        m.setTallaCm(f.getTallaCm());
        m.setPesoKg(f.getPesoKg());
        m.setEnvergaduraCm(f.getEnvergaduraCm());
        m.setRegistradoPor(username);
        medicionRepo.save(m);
    }

    // ── Seguimiento (ENTRENADOR) ─────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<FilaSeguimiento> listaSeguimiento() {
        return atletaRepo.findAll().stream()
                .filter(a -> Boolean.TRUE.equals(a.getActivo()))
                .sorted(Comparator.comparing(Atleta::getApellido).thenComparing(Atleta::getNombre))
                .map(a -> {
                    PerfilDeportista p = perfilRepo.findByAtletaId(a.getId()).orElse(null);
                    List<MedicionBiometrica> ms = medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(a.getId());
                    return new FilaSeguimiento(a.getId(), a.getApellido() + " " + a.getNombre(),
                            a.getCategoria() != null ? a.getCategoria().getNombre() : "—",
                            p != null && p.getEstadoActual() != null ? p.getEstadoActual().getEtiqueta() : null,
                            ms.isEmpty() ? null : ms.get(0).getFecha(),
                            p != null);
                })
                .toList();
    }

    @Transactional
    public void registrarMedicion(Long atletaId, MedicionForm f, String entrenador) {
        MedicionBiometrica m = new MedicionBiometrica();
        m.setAtleta(atleta(atletaId));
        m.setFecha(f.getFecha());
        m.setOrigen(MedicionBiometrica.Origen.ENTRENADOR);
        m.setMetodo(f.getMetodo());
        m.setTallaCm(f.getTallaCm());
        m.setPesoKg(f.getPesoKg());
        m.setEnvergaduraCm(f.getEnvergaduraCm());
        m.setMasaMuscularKg(f.getMasaMuscularKg());
        m.setGrasaPct(f.getGrasaPct());
        m.setNotas(limpio(f.getNotas()));
        m.setRegistradoPor(entrenador);
        medicionRepo.save(m);
    }

    @Transactional
    public void cambiarVisibilidadArquetipo(Long atletaId, boolean visible) {
        atleta(atletaId).setMostrarArquetipo(visible);
    }

    @Transactional
    public void cambiarVisibilidadSensibles(Long atletaId, boolean visible) {
        atleta(atletaId).setMostrarDatosSensibles(visible);
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private Atleta atleta(Long id) {
        return atletaRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Atleta no encontrado."));
    }

    private java.util.Optional<MedicionBiometrica> ultimoAutorreporte(Long atletaId) {
        return medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId).stream()
                .filter(m -> m.getOrigen() == MedicionBiometrica.Origen.AUTOREPORTE)
                .findFirst();
    }

    private static String limpio(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
