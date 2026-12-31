package com.jempe.admin.service;

import com.jempe.admin.entity.Atleta;
import com.jempe.admin.entity.BienestarDiario;
import com.jempe.admin.repository.AtletaRepository;
import com.jempe.admin.repository.BienestarDiarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Bienestar diario (Hooper) de los atletas.
 *  - El DEPORTISTA registra una vez al dia; si vuelve a enviar el mismo dia, se
 *    actualiza la misma fila (nunca se duplica).
 *  - El ENTRENADOR ve el semaforo del dia de todo el club.
 *
 * Semaforo: se decide con el PROMEDIO de las cuatro estrellas, pero una sola
 * respuesta muy baja (<= 2) impide el verde (una pierna que duele arruina el dia
 * aunque lo demas este bien). El rojo manda por encima de esa regla.
 */
@Service
@RequiredArgsConstructor
public class BienestarService {

    private final BienestarDiarioRepository repo;
    private final AtletaRepository atletaRepo;

    /** Regla del semaforo. Es estatica y pura a proposito: facil de probar sola. */
    public static Semaforo semaforo(int sueno, int energia, int musculos, int animo) {
        double promedio = (sueno + energia + musculos + animo) / 4.0;
        int minimo = Math.min(Math.min(sueno, energia), Math.min(musculos, animo));
        if (promedio < 3.0) return Semaforo.ROJO;
        if (promedio < 4.0) return Semaforo.AMARILLO;
        return minimo <= 2 ? Semaforo.AMARILLO : Semaforo.VERDE;
    }

    // ── DEPORTISTA ───────────────────────────────────────────────────────────

    /** El bienestar de hoy de un atleta, si ya lo registro. */
    /** El bienestar de hoy del atleta, si ya lo reportó. */
    @Transactional(readOnly = true)
    public Optional<BienestarHoy> deHoy(Long atletaId) {
        return repo.findByAtletaIdAndFecha(atletaId, LocalDate.now()).map(BienestarService::aHoy);
    }

    /** Formulario precargado con lo de hoy (para editarlo) o vacio si aun no reporta. */
    /** Prepara el formulario con lo que el atleta ya puso hoy (para editar). */
    @Transactional(readOnly = true)
    public BienestarForm formularioDeHoy(Long atletaId) {
        BienestarForm f = new BienestarForm();
        repo.findByAtletaIdAndFecha(atletaId, LocalDate.now()).ifPresent(b -> {
            f.setSueno(b.getSueno());
            f.setEnergia(b.getEnergia());
            f.setMusculos(b.getMusculos());
            f.setAnimo(b.getAnimo());
            f.setNota(b.getNota());
        });
        return f;
    }

    /** Indica si el atleta ya envió su reporte de hoy. */
    @Transactional(readOnly = true)
    public boolean yaReportoHoy(Long atletaId) {
        return repo.findByAtletaIdAndFecha(atletaId, LocalDate.now()).isPresent();
    }

    /** Guarda el reporte de hoy: crea la fila o actualiza la del mismo dia. */
    /** Guarda o actualiza el reporte de bienestar del día. */
    @Transactional
    public void guardar(Long atletaId, BienestarForm f) {
        LocalDate hoy = LocalDate.now();
        BienestarDiario b = repo.findByAtletaIdAndFecha(atletaId, hoy).orElseGet(() -> {
            BienestarDiario nuevo = new BienestarDiario();
            nuevo.setAtleta(atletaRepo.getReferenceById(atletaId));
            nuevo.setFecha(hoy);
            nuevo.setCreadoEn(LocalDateTime.now());
            return nuevo;
        });
        b.setSueno(f.getSueno());
        b.setEnergia(f.getEnergia());
        b.setMusculos(f.getMusculos());
        b.setAnimo(f.getAnimo());
        b.setNota(limpio(f.getNota()));
        b.setActualizadoEn(LocalDateTime.now());
        repo.save(b);
    }

    // ── ENTRENADOR ───────────────────────────────────────────────────────────

    /** Semaforo del dia de todos los atletas activos (los que no reportaron van en null). */
    /** Resumen para el entrenador: todos los atletas con su semáforo de hoy. */
    @Transactional(readOnly = true)
    public ResumenDia resumenDelDia() {
        LocalDate hoy = LocalDate.now();
        List<FilaBienestar> filas = atletaRepo.findAll().stream()
                .filter(a -> Boolean.TRUE.equals(a.getActivo()))
                .sorted(Comparator.comparing(Atleta::getApellido).thenComparing(Atleta::getNombre))
                .map(a -> new FilaBienestar(a.getId(), a.getApellido() + " " + a.getNombre(),
                        a.getCategoria() != null ? a.getCategoria().getNombre() : "—",
                        repo.findByAtletaIdAndFecha(a.getId(), hoy).map(BienestarService::aHoy).orElse(null)))
                .toList();
        return new ResumenDia(hoy, filas);
    }

    // ── interno ────────────────────────────────────────────────────────────

    private static BienestarHoy aHoy(BienestarDiario b) {
        return new BienestarHoy(b.getFecha(), b.getSueno(), b.getEnergia(), b.getMusculos(), b.getAnimo(),
                b.getNota(), semaforo(b.getSueno(), b.getEnergia(), b.getMusculos(), b.getAnimo()));
    }

    private static String limpio(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public record FilaBienestar(Long atletaId, String nombre, String categoria, BienestarHoy hoy) { }

    public record ResumenDia(LocalDate fecha, List<FilaBienestar> filas) {
        public long verdes()     { return cuenta(Semaforo.VERDE); }
        public long amarillos()  { return cuenta(Semaforo.AMARILLO); }
        public long rojos()      { return cuenta(Semaforo.ROJO); }
        public long sinReporte() { return filas.stream().filter(f -> f.hoy() == null).count(); }
        private long cuenta(Semaforo s) {
            return filas.stream().filter(f -> f.hoy() != null && f.hoy().semaforo() == s).count();
        }
    }
}
