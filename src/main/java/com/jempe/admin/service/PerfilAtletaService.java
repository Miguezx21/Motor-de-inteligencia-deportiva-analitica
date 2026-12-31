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
 *  - El DEPORTISTA llena su autorreporte (rama, metas, como esta) al activar la cuenta.
 *  - Las MEDICIONES las registra solo el ENTRENADOR, que decide si el atleta ve los
 *    datos sensibles (% grasa y masa muscular).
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
    private final BienestarService bienestarService;

    /** Fila del listado de Seguimiento (ENTRENADOR). */
    public record FilaSeguimiento(Long atletaId, String nombre, String categoria, Semaforo semaforoHoy,
                                  LocalDate ultimaMedicion, boolean perfilCompleto) { }

    // ── Ficha (lectura) ──────────────────────────────────────────────────────

    /**
     * @param vista quien mira. El DEPORTISTA no ve sus datos sensibles hasta que el
     *              entrenador lo habilite; DEPORTISTA y PADRE no ven el arquetipo
     *              hasta que el entrenador lo apruebe.
     */
    /** Arma la ficha completa del atleta ajustada a quién la mira (oculta datos sensibles y arquetipo según el permiso). */
    @Transactional(readOnly = true)
    public FichaAtleta ficha(Atleta a, FichaAtleta.Vista vista) {
        boolean visibles = vista != FichaAtleta.Vista.DEPORTISTA || Boolean.TRUE.equals(a.getMostrarDatosSensibles());
        boolean verArquetipo = vista == FichaAtleta.Vista.ENTRENADOR || Boolean.TRUE.equals(a.getMostrarArquetipo());

        FichaAtleta.Perfil perfil = perfilRepo.findByAtletaId(a.getId()).map(p -> new FichaAtleta.Perfil(
                p.getRama() != null ? p.getRama().getEtiqueta() : null,
                p.getModalidadPreferida() != null ? p.getModalidadPreferida().getEtiqueta() : null,
                p.getObjetivoCorto(), p.getObjetivoLargo(), p.getCompetenciaObjetivo(),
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
                verArquetipo ? arquetipoService.analizar(a, visibles) : null,
                bienestarService.deHoy(a.getId()).orElse(null),
                a.getMejorVueltaSeg());
    }

    /** Ficha de un atleta para la vista del entrenador (ve todo). */
    @Transactional(readOnly = true)
    public FichaAtleta fichaParaEntrenador(Long atletaId) {
        return ficha(atleta(atletaId), FichaAtleta.Vista.ENTRENADOR);
    }

    /** Indica si el deportista ya completó su perfil (rama y modalidad). */
    @Transactional(readOnly = true)
    public boolean perfilCompleto(Long atletaId) {
        return perfilRepo.findByAtletaId(atletaId).isPresent();
    }

    // ── Autorreporte (DEPORTISTA) ────────────────────────────────────────────

    /** Formulario precargado con lo ultimo que reporto el atleta. */
    /** Prepara el formulario 'Mi perfil' con los datos actuales del deportista. */
    @Transactional(readOnly = true)
    public AutorreporteForm formulario(Long atletaId) {
        AutorreporteForm f = new AutorreporteForm();
        perfilRepo.findByAtletaId(atletaId).ifPresent(p -> {
            f.setRama(p.getRama());
            f.setModalidadPreferida(p.getModalidadPreferida());
            f.setObjetivoCorto(p.getObjetivoCorto());
            f.setObjetivoLargo(p.getObjetivoLargo());
            f.setCompetenciaObjetivo(p.getCompetenciaObjetivo());
            f.setAniosPracticando(p.getAniosPracticando());
            f.setHorasSemanales(p.getHorasSemanales());
        });
        return f;
    }

    /** Guarda lo que el deportista reporta de su perfil y una medición de autoreporte. */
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
        p.setObjetivoCorto(limpio(f.getObjetivoCorto()));
        p.setObjetivoLargo(limpio(f.getObjetivoLargo()));
        p.setCompetenciaObjetivo(limpio(f.getCompetenciaObjetivo()));
        p.setAniosPracticando(f.getAniosPracticando());
        p.setHorasSemanales(f.getHorasSemanales());
        p.setActualizadoEn(LocalDateTime.now());
        perfilRepo.save(p);
    }

    // ── Seguimiento (ENTRENADOR) ─────────────────────────────────────────────

    /** Lista de Seguimiento del entrenador: cada atleta con su semáforo de bienestar. */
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
                            bienestarService.deHoy(a.getId()).map(BienestarHoy::semaforo).orElse(null),
                            ms.isEmpty() ? null : ms.get(0).getFecha(),
                            p != null);
                })
                .toList();
    }

    /** Registra una medición biométrica hecha por el entrenador (incluye datos sensibles). */
    @Transactional
    public void registrarMedicion(Long atletaId, MedicionForm f, String entrenador) {
        MedicionBiometrica m = new MedicionBiometrica();
        m.setAtleta(atleta(atletaId));
        m.setFecha(f.getFecha());
        m.setOrigen(MedicionBiometrica.Origen.ENTRENADOR);
        m.setMetodo(f.getMetodo());
        m.setTallaCm(f.getTallaCm());
        m.setPesoKg(f.getPesoKg());
        m.setMasaMuscularKg(f.getMasaMuscularKg());
        m.setGrasaPct(f.getGrasaPct());
        m.setNotas(limpio(f.getNotas()));
        m.setRegistradoPor(entrenador);
        medicionRepo.save(m);
    }

    /** El entrenador habilita o no que el atleta vea su arquetipo. */
    @Transactional
    public void cambiarVisibilidadArquetipo(Long atletaId, boolean visible) {
        atleta(atletaId).setMostrarArquetipo(visible);
    }

    /** El entrenador habilita o no que el atleta vea sus datos sensibles. */
    @Transactional
    public void cambiarVisibilidadSensibles(Long atletaId, boolean visible) {
        atleta(atletaId).setMostrarDatosSensibles(visible);
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    /** Registra el mejor tiempo de vuelta del atleta (base del ritmo objetivo). */
    @Transactional
    public void guardarMejorVuelta(Long atletaId, Double seg) {
        Atleta a = atleta(atletaId);
        a.setMejorVueltaSeg(seg != null && seg > 0 ? seg : null);
        atletaRepo.save(a);
    }

    private Atleta atleta(Long id) {
        return atletaRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Atleta no encontrado."));
    }

    private static String limpio(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
