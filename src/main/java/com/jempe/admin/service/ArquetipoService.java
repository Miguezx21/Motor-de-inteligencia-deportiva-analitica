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
 * Motor de perfiles de patinador (MIDA).
 *
 * El catalogo (8 perfiles, sus valores de referencia por rama y categoria y un
 * referente real por rama) viene precargado en la migracion V10. Nadie lo edita
 * desde la aplicacion; el entrenador solo decide si el atleta y su padre lo ven.
 *
 * Como se calcula la afinidad (todo al consultar, nada guardado):
 *  1. Se toman los valores mas recientes del atleta: % grasa, % masa muscular
 *     (masa muscular / peso), talla, resultado de cada prueba del catalogo e
 *     indice elastico (CMJ / SJ).
 *  2. Se compara contra los perfiles de SU rama y SU categoria de edad: cuantas
 *     "tolerancias" se aleja de cada valor tipico:  z = (valor - tipico) / tolerancia.
 *  3. Parecido = exp(-promedio(z^2) / 2): 1 si coincide, tiende a 0 si se aleja.
 *  4. Afinidad % INVERTIDA: lejania = 1 - parecido; % = lejania de ese perfil /
 *     suma de lejanias (suman 100). Cuanto menos se parece, mas porcentaje.
 *  5. Definicion = parecido del perfil mas cercano (0-100), sin invertir.
 *  6. Cambio = afinidad de hoy - afinidad del calculo anterior (acercarse / alejarse).
 */
@Service
@RequiredArgsConstructor
public class ArquetipoService {

    public static final int MIN_VARIABLES = 3;
    public static final int DEFINICION_MINIMA = 30;
    /** Comparacion anonima solo con grupos de al menos 3 atletas (no identificables). */
    public static final int GRUPO_MINIMO = 3;
    /** Cuantos perfiles se dibujan en el grafico de evolucion. */
    private static final int SERIES_GRAFICO = 3;

    public static final String GRASA = "GRASA_PCT";
    public static final String MASA = "MASA_MUSCULAR_PCT";
    public static final String TALLA = "TALLA_CM";
    public static final String INDICE_ELASTICO = "INDICE_ELASTICO";
    public static final String PRUEBA = "PRUEBA_";

    /** Codigos estables de las pruebas del catalogo (columna prueba_fisica.codigo, V10). */
    public static final String COOPER = "COOPER";
    public static final String T200 = "T200";
    public static final String SJ = "SJ";
    public static final String CMJ = "CMJ";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ArquetipoRepository arquetipoRepo;
    private final ArquetipoReferenteRepository referenteRepo;
    private final PerfilReferenciaRepository referenciaRepo;
    private final PerfilDeportistaRepository perfilRepo;
    private final MedicionBiometricaRepository medicionRepo;
    private final ResultadoPruebaRepository resultadoRepo;
    private final PruebaFisicaRepository pruebaRepo;
    private final AtletaRepository atletaRepo;

    /**
     * Variable que entra en la comparacion.
     * @param mayorEsMejor solo informativo para las pruebas (en el 200 m, menos es mejor).
     */
    public record Variable(String clave, String etiqueta, String unidad, boolean sensible, boolean mayorEsMejor) { }

    // ── Catalogo ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Variable> variables() {
        List<Variable> vs = new ArrayList<>(List.of(
                new Variable(GRASA, "% grasa", "%", true, false),
                new Variable(MASA, "% masa muscular", "% del peso", true, true),
                new Variable(TALLA, "Talla", "cm", false, true)));
        pruebaRepo.findByActivaTrueOrderByCapacidadAscNombreAsc().stream()
                .filter(p -> p.getCodigo() != null)
                .forEach(p -> vs.add(new Variable(PRUEBA + p.getCodigo(), p.getNombre(), p.getUnidad(), false,
                        Boolean.TRUE.equals(p.getMayorEsMejor()))));
        vs.add(new Variable(INDICE_ELASTICO, "Índice elástico (CMJ ÷ SJ)", "razón", false, true));
        return vs;
    }

    public List<Arquetipo> arquetipos() {
        return arquetipoRepo.findAllByOrderByOrdenAsc();
    }

    // ── Analisis de un atleta ────────────────────────────────────────────────

    /**|
     * @param incluirSensibles si false, los numeros sensibles (% grasa, masa muscular)
     *                         no se muestran; igual cuentan para la afinidad.
     */
    @Transactional(readOnly = true)
    public AnalisisArquetipo analizar(Atleta atleta, boolean incluirSensibles) {
        PerfilDeportista.Rama rama = perfilRepo.findByAtletaId(atleta.getId())
                .map(PerfilDeportista::getRama).orElse(null);
        if (rama == null) {
            return sinDatos(AnalisisArquetipo.Estado.SIN_RAMA, "El atleta aún no indicó su rama en su perfil.");
        }
        if (atleta.getCategoria() == null) {
            return sinDatos(AnalisisArquetipo.Estado.SIN_CATEGORIA, "El atleta no tiene categoría asignada.");
        }
        Map<Arquetipo, List<PerfilReferencia>> refs = referencias(rama, atleta.getCategoria().getId());
        if (refs.isEmpty()) {
            return sinDatos(AnalisisArquetipo.Estado.SIN_CALIBRAR,
                    "No hay valores de referencia para la categoría " + atleta.getCategoria().getNombre()
                    + " en la rama " + rama.getEtiqueta() + ".");
        }
        Map<String, ArquetipoReferente> referentes = referenteRepo.findByRama(rama).stream()
                .collect(Collectors.toMap(r -> r.getArquetipo().getCodigo(), r -> r, (a, b) -> a));

        List<MedicionBiometrica> mediciones = medicionesAsc(atleta.getId());
        List<ResultadoPrueba> resultados = resultadosAsc(atleta.getId());
        Map<String, Double> actuales = valores(mediciones, resultados, LocalDate.MAX);

        // Un calculo por cada fecha con datos: sirve para el grafico y para el "cambio".
        TreeMap<LocalDate, Map<String, Double>> historial = new TreeMap<>();
        for (LocalDate f : fechas(mediciones, resultados)) {
            calcular(valores(mediciones, resultados, f), refs)
                    .ifPresent(c -> historial.put(f, porCodigoRaw(c.lejanias())));
        }
        Optional<Calculo> hoy = calcular(actuales, refs);
        if (hoy.isEmpty()) {
            return sinDatos(AnalisisArquetipo.Estado.DATOS_INSUFICIENTES,
                    "Faltan datos: se necesitan al menos " + MIN_VARIABLES + " de estas mediciones o pruebas: "
                    + faltantes(actuales, refs) + ".");
        }
        Map<String, Integer> pctHoy = porCodigo(hoy.get().lejanias());
        Map.Entry<LocalDate, Map<String, Double>> anterior = historial.size() >= 2
                ? historial.lowerEntry(historial.lastKey()) : null;
        Map<String, Integer> pctAntes = anterior == null ? null : porcentajes(anterior.getValue());

        List<AnalisisArquetipo.Afinidad> afinidades = new ArrayList<>();
        for (Arquetipo a : refs.keySet()) {
            ArquetipoReferente r = referentes.get(a.getCodigo());
            Integer cambio = pctAntes == null ? null : pctHoy.getOrDefault(a.getCodigo(), 0)
                    - pctAntes.getOrDefault(a.getCodigo(), 0);
            afinidades.add(new AnalisisArquetipo.Afinidad(a.getCodigo(), a.getNombre(), a.getDescripcion(),
                    pctHoy.getOrDefault(a.getCodigo(), 0), cambio,
                    r != null ? r.getNombre() : null, r != null ? r.getPais() : null, r != null ? r.getLogro() : null));
        }
        afinidades.sort(Comparator.comparingInt(AnalisisArquetipo.Afinidad::porcentaje).reversed());

        int definicion = hoy.get().definicion();
        AnalisisArquetipo.Afinidad principal = afinidades.get(0);
        String mensaje = definicion >= DEFINICION_MINIMA
                ? "Perfil más lejano: " + principal.nombre() + "."
                : "Perfil aún no definido: todavía no se parece claramente a ninguno.";

        Arquetipo arqPrincipal = refs.keySet().stream()
                .filter(a -> a.getCodigo().equals(principal.codigo())).findFirst().orElseThrow();
        return new AnalisisArquetipo(AnalisisArquetipo.Estado.OK, mensaje, afinidades, definicion,
                evolucion(historial, afinidades),
                cohorte(atleta, rama, actuales, incluirSensibles),
                numeros(actuales, refs.get(arqPrincipal), incluirSensibles),
                anterior == null ? null : anterior.getKey().format(FECHA));
    }

    /** Valores actuales del atleta que entran en la comparacion (clave de variable -> valor). */
    @Transactional(readOnly = true)
    public Map<String, Double> valoresActuales(Long atletaId) {
        return valores(medicionesAsc(atletaId), resultadosAsc(atletaId), LocalDate.MAX);
    }

    // ── Calculo ──────────────────────────────────────────────────────────────

   
    private record Calculo(Map<Arquetipo, Double> lejanias, int definicion) { }

    private Optional<Calculo> calcular(Map<String, Double> valores, Map<Arquetipo, List<PerfilReferencia>> refs) {
        Map<Arquetipo, Double> lejania = new LinkedHashMap<>();
        refs.forEach((arq, lista) -> {
            double sumaZ2 = 0;
            int n = 0;
            for (PerfilReferencia r : lista) {
                Double x = valores.get(r.getVariable());
                if (x != null) {
                    double tolerancia = r.getTolerancia();
                    if (tolerancia <= 0) {
                        continue;
                    }
                    double z = (x - r.getValorTipico()) / tolerancia;
                    sumaZ2 += z * z;
                    n++;
                }
            }
            if (n >= MIN_VARIABLES) {
                // Invertido
                lejania.put(arq, 1 - Math.exp(-0.5 * sumaZ2 / n));
            }
        });
        if (lejania.isEmpty()) {
            return Optional.empty();
        }
        // 
        double minimaLejania = lejania.values().stream().mapToDouble(Double::doubleValue).min().orElse(1);
        return Optional.of(new Calculo(lejania, (int) Math.round((1 - minimaLejania) * 100)));
    }

    private static Map<String, Double> porCodigoRaw(Map<Arquetipo, Double> pesos) {
        Map<String, Double> m = new LinkedHashMap<>();
        pesos.forEach((a, v) -> m.put(a.getCodigo(), v));
        return m;
    }

    private static Map<String, Integer> porCodigo(Map<Arquetipo, Double> pesos) {
        return porcentajes(porCodigoRaw(pesos));
    }

    /** Convierte pesos (lejanias) en porcentajes enteros que suman exactamente 100. */
    static Map<String, Integer> porcentajes(Map<String, Double> pesos) {
        double total = pesos.values().stream().mapToDouble(Double::doubleValue).sum();
        Map<String, Integer> pct = new LinkedHashMap<>();
        if (total <= 0) {
            pesos.keySet().forEach(k -> pct.put(k, 0));
            return pct;
        }
        pesos.forEach((k, v) -> pct.put(k, (int) Math.round(v / total * 100)));
        int suma = pct.values().stream().mapToInt(Integer::intValue).sum();
        if (suma != 100) {
            String mayor = Collections.max(pesos.entrySet(), Map.Entry.comparingByValue()).getKey();
            pct.put(mayor, pct.get(mayor) + (100 - suma));
        }
        return pct;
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
            if (m.getTallaCm() != null) v.put(TALLA, m.getTallaCm());
            if (m.getGrasaPct() != null) v.put(GRASA, m.getGrasaPct());
            if (m.getMasaMuscularKg() != null && ultimoPeso != null && ultimoPeso > 0) {
                v.put(MASA, redondear(m.getMasaMuscularKg() / ultimoPeso * 100, 1));
            }
        }
        for (ResultadoPrueba r : resultados) {
            String codigo = r.getPrueba().getCodigo();
            if (codigo != null && !r.getFecha().isAfter(hasta)) {
                v.put(PRUEBA + codigo, r.getValor());
            }
        }
        Double sj = v.get(PRUEBA + SJ);
        Double cmj = v.get(PRUEBA + CMJ);
        if (sj != null && cmj != null && sj > 0) {
            v.put(INDICE_ELASTICO, redondear(cmj / sj, 2));
        }
        return v;
    }

    private AnalisisArquetipo.Evolucion evolucion(TreeMap<LocalDate, Map<String, Double>> historial,
                                                  List<AnalisisArquetipo.Afinidad> afinidades) {
        List<AnalisisArquetipo.Afinidad> top = afinidades.stream().limit(SERIES_GRAFICO).toList();
        List<String> etiquetas = new ArrayList<>();
        Map<String, List<Integer>> series = new LinkedHashMap<>();
        top.forEach(a -> series.put(a.codigo(), new ArrayList<>()));
        historial.forEach((fecha, parecidos) -> {
            etiquetas.add(fecha.format(FECHA));
            Map<String, Integer> pct = porcentajes(parecidos);
            series.forEach((codigo, lista) -> lista.add(pct.getOrDefault(codigo, 0)));
        });
        List<AnalisisArquetipo.Serie> lista = new ArrayList<>();
        top.forEach(a -> lista.add(new AnalisisArquetipo.Serie(a.nombre(), series.get(a.codigo()))));
        return new AnalisisArquetipo.Evolucion(etiquetas, lista);
    }

    /** Numeros actuales del atleta junto al valor tipico de su perfil principal. */
    private List<AnalisisArquetipo.Numero> numeros(Map<String, Double> actuales, List<PerfilReferencia> refsPrincipal,
                                                   boolean incluirSensibles) {
        Map<String, Double> tipicos = refsPrincipal.stream()
                .collect(Collectors.toMap(PerfilReferencia::getVariable, PerfilReferencia::getValorTipico, (a, b) -> a));
        List<AnalisisArquetipo.Numero> out = new ArrayList<>();
        for (Variable var : variables()) {
            if (var.sensible() && !incluirSensibles) {
                continue;
            }
            Double valor = actuales.get(var.clave());
            Double tipico = tipicos.get(var.clave());
            if (valor == null && tipico == null) {
                continue;
            }
            Boolean haciaArriba = valor == null || tipico == null ? null : tipico > valor;
            out.add(new AnalisisArquetipo.Numero(var.etiqueta(), var.unidad(), valor, tipico, haciaArriba));
        }
        return out;
    }

    /** Comparacion con el grupo anonimo: misma categoria y rama, sin el propio atleta. */
    private List<AnalisisArquetipo.Comparacion> cohorte(Atleta atleta, PerfilDeportista.Rama rama,
                                                        Map<String, Double> propios, boolean incluirSensibles) {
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

    private Map<Arquetipo, List<PerfilReferencia>> referencias(PerfilDeportista.Rama rama, Long categoriaId) {
        Map<Long, List<PerfilReferencia>> porArquetipo = referenciaRepo.findByRamaAndCategoriaId(rama, categoriaId)
                .stream().collect(Collectors.groupingBy(r -> r.getArquetipo().getId()));
        Map<Arquetipo, List<PerfilReferencia>> refs = new LinkedHashMap<>();
        for (Arquetipo a : arquetipoRepo.findAllByOrderByOrdenAsc()) {
            List<PerfilReferencia> l = porArquetipo.get(a.getId());
            if (l != null && !l.isEmpty()) {
                refs.put(a, l);
            }
        }
        return refs;
    }

    private static TreeSet<LocalDate> fechas(List<MedicionBiometrica> mediciones, List<ResultadoPrueba> resultados) {
        TreeSet<LocalDate> fechas = new TreeSet<>();
        mediciones.forEach(m -> fechas.add(m.getFecha()));
        resultados.forEach(r -> fechas.add(r.getFecha()));
        return fechas;
    }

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
                new AnalisisArquetipo.Evolucion(List.of(), List.of()), List.of(), List.of(), null);
    }

    private static double redondear(double v, int decimales) {
        double f = Math.pow(10, decimales);
        return Math.round(v * f) / f;
    }
}
