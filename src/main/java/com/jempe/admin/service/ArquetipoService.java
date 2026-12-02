package com.jempe.admin.service;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Motor de arquetipos MIDA.
 *
 * Como se calcula la afinidad (todo al consultar, nada guardado):
 *  1. Se toman los valores mas recientes del atleta: % grasa, % masa muscular
 *     (masa muscular / peso), el resultado de cada prueba y el indice elastico
 *     (CMJ / SJ: cuanto aprovecha el rebote de la fase excentrica).
 *  2. Para cada arquetipo se mide cuantas "tolerancias" se aleja el atleta del
 *     valor tipico en cada variable:  z = (valor - tipico) / tolerancia.
 *  3. Parecido = exp(-promedio(z^2) / 2): 1 si coincide, tiende a 0 si se aleja.
 *  4. Afinidad % = parecido de ese arquetipo / suma de parecidos (suman 100).
 *  5. Definicion = parecido del arquetipo mas cercano (0-100). Si es bajo, el
 *     atleta no se parece claramente a ninguno, aunque los % sumen 100.
 * Solo se compara contra los perfiles de su misma RAMA.
 */
@Service
@RequiredArgsConstructor
public class ArquetipoService {

    public static final int MIN_VARIABLES = 3;
    public static final int DEFINICION_MINIMA = 30;
    /** Comparacion anonima solo con grupos de al menos 3 atletas (no identificables). */
    public static final int GRUPO_MINIMO = 3;

    public static final String GRASA = "GRASA_PCT";
    public static final String MASA = "MASA_MUSCULAR_PCT";
    public static final String INDICE_ELASTICO = "INDICE_ELASTICO";
    /** Nombres de las pruebas de salto en el catalogo (V9). */
    public static final String PRUEBA_SJ = "Squat Jump (SJ)";
    public static final String PRUEBA_CMJ = "Salto con contramovimiento (CMJ)";
    public static final String PRUEBA = "PRUEBA_";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ArquetipoRepository arquetipoRepo;
    private final PerfilReferenciaRepository referenciaRepo;
    private final PerfilDeportistaRepository perfilRepo;
    private final MedicionBiometricaRepository medicionRepo;
    private final ResultadoPruebaRepository resultadoRepo;
    private final PruebaFisicaRepository pruebaRepo;
    private final AtletaRepository atletaRepo;

    /** Variable que entra en la comparacion. */
    public record Variable(String clave, String etiqueta, String unidad, boolean sensible) { }

    // ── Variables ────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Variable> variables() {
        List<Variable> vs = new ArrayList<>(List.of(
                new Variable(GRASA, "% grasa", "%", true),
                new Variable(MASA, "% masa muscular", "% del peso", true),
                new Variable(INDICE_ELASTICO, "Índice elástico (CMJ ÷ SJ)", "razón", false)));
        pruebaRepo.findByActivaTrueOrderByCapacidadAscNombreAsc().forEach(p ->
                vs.add(new Variable(PRUEBA + p.getId(), p.getNombre(), p.getUnidad(), false)));
        return vs;
    }

    public List<Arquetipo> arquetipos() {
        return arquetipoRepo.findAllByOrderByIdAsc();
    }

    // ── Analisis de un atleta ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AnalisisArquetipo analizar(Atleta atleta, boolean incluirSensibles) {
        PerfilDeportista.Rama rama = perfilRepo.findByAtletaId(atleta.getId())
                .map(PerfilDeportista::getRama).orElse(null);
        if (rama == null) {
            return sinDatos(AnalisisArquetipo.Estado.SIN_RAMA, "El atleta aún no indicó su rama en su perfil.");
        }
        Map<Arquetipo, List<PerfilReferencia>> refs = referenciaRepo.findByRama(rama).stream()
                .collect(Collectors.groupingBy(PerfilReferencia::getArquetipo, LinkedHashMap::new, Collectors.toList()));
        if (refs.isEmpty()) {
            return sinDatos(AnalisisArquetipo.Estado.SIN_CALIBRAR,
                    "Sin calibrar: el entrenador aún no cargó los perfiles de referencia de la rama "
                    + rama.getEtiqueta() + ".");
        }

        List<MedicionBiometrica> mediciones = medicionesAsc(atleta.getId());
        List<ResultadoPrueba> resultados = resultadosAsc(atleta.getId());
        Map<String, Double> actuales = valores(mediciones, resultados, LocalDate.MAX);

        Optional<Calculo> hoy = calcular(actuales, refs);
        if (hoy.isEmpty()) {
            return sinDatos(AnalisisArquetipo.Estado.DATOS_INSUFICIENTES,
                    "Faltan datos: se necesitan al menos " + MIN_VARIABLES + " de estas mediciones o pruebas: "
                    + faltantes(actuales, refs) + ".");
        }
        Calculo c = hoy.get();
        String mensaje = c.definicion() >= DEFINICION_MINIMA
                ? "Perfil más cercano: " + c.afinidades().get(0).nombre() + "."
                : "Perfil aún no definido: no se parece claramente a ningún arquetipo.";

        return new AnalisisArquetipo(AnalisisArquetipo.Estado.OK, mensaje, c.afinidades(), c.definicion(),
                evolucion(mediciones, resultados, refs), cohorte(atleta, rama, actuales, incluirSensibles));
    }

    /** Valores actuales del atleta que entran en la comparacion (clave de variable -> valor). */
    @Transactional(readOnly = true)
    public Map<String, Double> valoresActuales(Long atletaId) {
        return valores(medicionesAsc(atletaId), resultadosAsc(atletaId), LocalDate.MAX);
    }

    // ── Perfiles de referencia (ENTRENADOR) ──────────────────────────────────

    /** Tabla de referencias de una rama: clave "arquetipoId|variable" -> referencia. */
    @Transactional(readOnly = true)
    public Map<String, PerfilReferencia> referencias(PerfilDeportista.Rama rama) {
        Map<String, PerfilReferencia> m = new HashMap<>();
        referenciaRepo.findByRama(rama).forEach(r -> m.put(r.getArquetipo().getId() + "|" + r.getVariable(), r));
        return m;
    }

    /**
     * Guarda la tabla de una rama. Una celda vacia (sin tipico ni tolerancia) se borra.
     * @return errores encontrados (lista vacia = todo guardado)
     */
    @Transactional
    public List<String> guardarReferencias(PerfilDeportista.Rama rama, List<ReferenciasForm.Celda> celdas) {
        Map<Long, Arquetipo> arquetipos = arquetipoRepo.findAll().stream()
                .collect(Collectors.toMap(Arquetipo::getId, a -> a));
        Set<String> clavesValidas = variables().stream().map(Variable::clave).collect(Collectors.toSet());

        List<String> errores = new ArrayList<>();
        for (ReferenciasForm.Celda c : celdas) {
            Arquetipo a = arquetipos.get(c.getArquetipoId());
            if (a == null || !clavesValidas.contains(c.getVariable())) {
                continue;
            }
            boolean vacia = c.getValorTipico() == null && c.getTolerancia() == null;
            if (!vacia && (c.getValorTipico() == null || c.getTolerancia() == null || c.getTolerancia() <= 0)) {
                errores.add(a.getNombre() + ": cada valor típico necesita una tolerancia mayor que 0.");
            }
        }
        if (!errores.isEmpty()) {
            return errores.stream().distinct().toList();
        }

        for (ReferenciasForm.Celda c : celdas) {
            Arquetipo a = arquetipos.get(c.getArquetipoId());
            if (a == null || !clavesValidas.contains(c.getVariable())) {
                continue;
            }
            Optional<PerfilReferencia> actual =
                    referenciaRepo.findByArquetipoIdAndRamaAndVariable(a.getId(), rama, c.getVariable());
            if (c.getValorTipico() == null) {
                actual.ifPresent(referenciaRepo::delete);
                continue;
            }
            PerfilReferencia r = actual.orElseGet(PerfilReferencia::new);
            r.setArquetipo(a);
            r.setRama(rama);
            r.setVariable(c.getVariable());
            r.setValorTipico(c.getValorTipico());
            r.setTolerancia(c.getTolerancia());
            referenciaRepo.save(r);
        }
        return List.of();
    }

    // ── Calculo ──────────────────────────────────────────────────────────────

    private record Calculo(List<AnalisisArquetipo.Afinidad> afinidades, int definicion) { }

    private Optional<Calculo> calcular(Map<String, Double> valores, Map<Arquetipo, List<PerfilReferencia>> refs) {
        Map<Arquetipo, Double> parecido = new LinkedHashMap<>();
        refs.forEach((arq, lista) -> {
            double sumaZ2 = 0;
            int n = 0;
            for (PerfilReferencia r : lista) {
                Double x = valores.get(r.getVariable());
                if (x != null) {
                    double z = (x - r.getValorTipico()) / r.getTolerancia();
                    sumaZ2 += z * z;
                    n++;
                }
            }
            if (n >= MIN_VARIABLES) {
                parecido.put(arq, Math.exp(-0.5 * sumaZ2 / n));
            }
        });
        if (parecido.isEmpty()) {
            return Optional.empty();
        }
        double total = parecido.values().stream().mapToDouble(Double::doubleValue).sum();
        double maximo = parecido.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);

        List<AnalisisArquetipo.Afinidad> afinidades = new ArrayList<>();
        parecido.forEach((arq, s) -> afinidades.add(new AnalisisArquetipo.Afinidad(arq.getCodigo(), arq.getNombre(),
                arq.getDescripcion(), total > 0 ? (int) Math.round(s / total * 100) : 0)));
        afinidades.sort(Comparator.comparingInt(AnalisisArquetipo.Afinidad::porcentaje).reversed());

        // Que sumen exactamente 100 tras redondear
        int sumaRedondeada = afinidades.stream().mapToInt(AnalisisArquetipo.Afinidad::porcentaje).sum();
        if (sumaRedondeada != 100 && total > 0) {
            AnalisisArquetipo.Afinidad primera = afinidades.get(0);
            afinidades.set(0, new AnalisisArquetipo.Afinidad(primera.codigo(), primera.nombre(),
                    primera.descripcion(), primera.porcentaje() + (100 - sumaRedondeada)));
        }
        return Optional.of(new Calculo(afinidades, (int) Math.round(maximo * 100)));
    }

    /** Valores del atleta conocidos hasta una fecha (los mas recientes de cada variable). */
    private Map<String, Double> valores(List<MedicionBiometrica> mediciones, List<ResultadoPrueba> resultados,
                                        LocalDate hasta) {
        Map<String, Double> v = new HashMap<>();
        Double ultimoPeso = null;
        for (MedicionBiometrica m : mediciones) {
            if (m.getFecha().isAfter(hasta)) {
                continue;
            }
            if (m.getPesoKg() != null) ultimoPeso = m.getPesoKg();
            if (m.getGrasaPct() != null) v.put(GRASA, m.getGrasaPct());
            if (m.getMasaMuscularKg() != null && ultimoPeso != null && ultimoPeso > 0) {
                v.put(MASA, redondear(m.getMasaMuscularKg() / ultimoPeso * 100, 1));
            }
        }
        Double sj = null;
        Double cmj = null;
        for (ResultadoPrueba r : resultados) {
            if (!r.getFecha().isAfter(hasta)) {
                v.put(PRUEBA + r.getPrueba().getId(), r.getValor());
                if (PRUEBA_SJ.equals(r.getPrueba().getNombre())) sj = r.getValor();
                if (PRUEBA_CMJ.equals(r.getPrueba().getNombre())) cmj = r.getValor();
            }
        }
        if (sj != null && cmj != null && sj > 0) {
            v.put(INDICE_ELASTICO, redondear(cmj / sj, 2));
        }
        return v;
    }

    private AnalisisArquetipo.Evolucion evolucion(List<MedicionBiometrica> mediciones, List<ResultadoPrueba> resultados,
                                                  Map<Arquetipo, List<PerfilReferencia>> refs) {
        TreeSet<LocalDate> fechas = new TreeSet<>();
        mediciones.forEach(m -> fechas.add(m.getFecha()));
        resultados.forEach(r -> fechas.add(r.getFecha()));

        List<String> etiquetas = new ArrayList<>();
        Map<String, List<Integer>> series = new LinkedHashMap<>();
        refs.keySet().forEach(a -> series.put(a.getNombre(), new ArrayList<>()));
        for (LocalDate f : fechas) {
            Optional<Calculo> c = calcular(valores(mediciones, resultados, f), refs);
            if (c.isEmpty()) {
                continue;
            }
            etiquetas.add(f.format(FECHA));
            Map<String, Integer> porNombre = c.get().afinidades().stream()
                    .collect(Collectors.toMap(AnalisisArquetipo.Afinidad::nombre, AnalisisArquetipo.Afinidad::porcentaje));
            series.forEach((nombre, lista) -> lista.add(porNombre.getOrDefault(nombre, 0)));
        }
        List<AnalisisArquetipo.Serie> lista = new ArrayList<>();
        series.forEach((nombre, valores) -> lista.add(new AnalisisArquetipo.Serie(nombre, valores)));
        return new AnalisisArquetipo.Evolucion(etiquetas, lista);
    }

    /** Comparacion con el grupo anonimo: misma categoria y rama, sin el propio atleta. */
    private List<AnalisisArquetipo.Comparacion> cohorte(Atleta atleta, PerfilDeportista.Rama rama,
                                                        Map<String, Double> propios, boolean incluirSensibles) {
        if (atleta.getCategoria() == null) {
            return List.of();
        }
        List<Map<String, Double>> grupo = atletaRepo
                .findByCategoriaIdOrderByApellidoAscNombreAsc(atleta.getCategoria().getId()).stream()
                .filter(o -> !o.getId().equals(atleta.getId()) && Boolean.TRUE.equals(o.getActivo()))
                .filter(o -> perfilRepo.findByAtletaId(o.getId()).map(p -> p.getRama() == rama).orElse(false))
                .map(o -> valores(medicionesAsc(o.getId()), resultadosAsc(o.getId()), LocalDate.MAX))
                .toList();

        List<AnalisisArquetipo.Comparacion> out = new ArrayList<>();
        for (Variable var : variables()) {
            if (var.sensible() && !incluirSensibles) {
                continue;
            }
            DoubleSummaryStatistics st = grupo.stream()
                    .map(v -> v.get(var.clave())).filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue).summaryStatistics();
            if (st.getCount() < GRUPO_MINIMO) {
                continue;
            }
            out.add(new AnalisisArquetipo.Comparacion(var.etiqueta(), var.unidad(), propios.get(var.clave()),
                    redondear(st.getAverage(), 2), st.getMin(), st.getMax(), (int) st.getCount()));
        }
        return out;
    }

    // ── Auxiliares ───────────────────────────────────────────────────────────

    private List<MedicionBiometrica> medicionesAsc(Long atletaId) {
        List<MedicionBiometrica> l = new ArrayList<>(medicionRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId));
        Collections.reverse(l);
        return l;
    }

    private List<ResultadoPrueba> resultadosAsc(Long atletaId) {
        List<ResultadoPrueba> l = new ArrayList<>(resultadoRepo.findByAtletaIdOrderByFechaDescCreadoEnDesc(atletaId));
        Collections.reverse(l);
        return l;
    }

    private String faltantes(Map<String, Double> valores, Map<Arquetipo, List<PerfilReferencia>> refs) {
        Set<String> usadas = refs.values().stream().flatMap(List::stream)
                .map(PerfilReferencia::getVariable).collect(Collectors.toSet());
        return variables().stream()
                .filter(v -> usadas.contains(v.clave()) && !valores.containsKey(v.clave()))
                .map(Variable::etiqueta)
                .collect(Collectors.joining(", "));
    }

    private static AnalisisArquetipo sinDatos(AnalisisArquetipo.Estado estado, String mensaje) {
        return new AnalisisArquetipo(estado, mensaje, List.of(), null,
                new AnalisisArquetipo.Evolucion(List.of(), List.of()), List.of());
    }

    private static double redondear(double v, int decimales) {
        double f = Math.pow(10, decimales);
        return Math.round(v * f) / f;
    }
}
