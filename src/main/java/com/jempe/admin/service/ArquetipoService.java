package com.jempe.admin.service;

import com.jempe.admin.entity.*;
import com.jempe.admin.repository.*;
import com.jempe.admin.service.arquetipo.CalculadoraAfinidad;
import com.jempe.admin.service.arquetipo.CalculadoraAfinidad.Calculo;
import com.jempe.admin.service.arquetipo.ComparadorCohorte;
import com.jempe.admin.service.arquetipo.ValoresAtleta;
import com.jempe.admin.service.arquetipo.VariableDerivada;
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
 *  4. Afinidad % = parecido de ese perfil / suma de parecidos (suman 100).
 *  5. Definicion = parecido del perfil mas cercano (0-100).
 *  6. Cambio = afinidad de hoy - afinidad del calculo anterior (acercarse / alejarse).
 *
 * Patron Facade: el resto de la aplicacion solo conoce esta clase. Aqui se
 * coordina el trabajo, que hacen las clases del paquete service.arquetipo.
 */
// >>> MEJORA [PATRON Facade]: unica puerta de entrada al motor de perfiles.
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
    private final PruebaFisicaRepository pruebaRepo;
    // >>> MEJORA [PATRON Facade]: clases que la fachada coordina.
    private final ValoresAtleta valoresAtleta;
    private final CalculadoraAfinidad calculadora;
    private final ComparadorCohorte comparador;
    private final List<VariableDerivada> derivadas;

    /**
     * Variable que entra en la comparacion.
     * @param mayorEsMejor solo informativo para las pruebas (en el 200 m, menos es mejor).
     */
    public record Variable(String clave, String etiqueta, String unidad, boolean sensible, boolean mayorEsMejor) { }

    // ── Catalogo ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Variable> variables() {
        List<Variable> vs = new ArrayList<>();
        vs.add(new Variable(GRASA, "% grasa", "%", true, false));
        derivadas.stream().filter(VariableDerivada::antesDeLasPruebas).forEach(d -> vs.add(d.variable()));
        vs.add(new Variable(TALLA, "Talla", "cm", false, true));
        pruebaRepo.findByActivaTrueOrderByCapacidadAscNombreAsc().stream()
                .filter(p -> p.getCodigo() != null)
                .forEach(p -> vs.add(new Variable(PRUEBA + p.getCodigo(), p.getNombre(), p.getUnidad(), false,
                        Boolean.TRUE.equals(p.getMayorEsMejor()))));
        derivadas.stream().filter(d -> !d.antesDeLasPruebas()).forEach(d -> vs.add(d.variable()));
        return vs;
    }

    public List<Arquetipo> arquetipos() {
        return arquetipoRepo.findAllByOrderByOrdenAsc();
    }

    // ── Analisis de un atleta ────────────────────────────────────────────────

    /**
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

        ValoresAtleta.Historial datos = valoresAtleta.historial(atleta.getId());
        Map<String, Double> actuales = valoresAtleta.hasta(datos, LocalDate.MAX);

        // Un calculo por cada fecha con datos: sirve para el grafico y para el "cambio".
        TreeMap<LocalDate, Map<String, Double>> historial = new TreeMap<>();
        for (LocalDate f : datos.fechas()) {
            calculadora.calcular(valoresAtleta.hasta(datos, f), refs)
                    .ifPresent(c -> historial.put(f, c.porCodigo()));
        }
        Optional<Calculo> hoy = calculadora.calcular(actuales, refs);
        if (hoy.isEmpty()) {
            return sinDatos(AnalisisArquetipo.Estado.DATOS_INSUFICIENTES,
                    "Faltan datos: se necesitan al menos " + MIN_VARIABLES + " de estas mediciones o pruebas: "
                    + faltantes(actuales, refs) + ".");
        }
        Map<String, Integer> pctHoy = calculadora.porcentajes(hoy.get().porCodigo());
        Map.Entry<LocalDate, Map<String, Double>> anterior = historial.size() >= 2
                ? historial.lowerEntry(historial.lastKey()) : null;
        Map<String, Integer> pctAntes = anterior == null ? null : calculadora.porcentajes(anterior.getValue());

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
                ? "Perfil más cercano: " + principal.nombre() + "."
                : "Perfil aún no definido: todavía no se parece claramente a ninguno.";

        Arquetipo arqPrincipal = refs.keySet().stream()
                .filter(a -> a.getCodigo().equals(principal.codigo())).findFirst().orElseThrow();
        return new AnalisisArquetipo(AnalisisArquetipo.Estado.OK, mensaje, afinidades, definicion,
                evolucion(historial, afinidades),
                comparador.comparar(atleta, rama, actuales, variables(), incluirSensibles),
                numeros(actuales, refs.get(arqPrincipal), incluirSensibles),
                anterior == null ? null : anterior.getKey().format(FECHA));
    }

    /** Valores actuales del atleta que entran en la comparacion (clave de variable -> valor). */
    @Transactional(readOnly = true)
    public Map<String, Double> valoresActuales(Long atletaId) {
        return valoresAtleta.actuales(atletaId);
    }

    // ── Armado del resultado ─────────────────────────────────────────────────

    private AnalisisArquetipo.Evolucion evolucion(TreeMap<LocalDate, Map<String, Double>> historial,
                                                  List<AnalisisArquetipo.Afinidad> afinidades) {
        List<AnalisisArquetipo.Afinidad> top = afinidades.stream().limit(SERIES_GRAFICO).toList();
        List<String> etiquetas = new ArrayList<>();
        Map<String, List<Integer>> series = new LinkedHashMap<>();
        top.forEach(a -> series.put(a.codigo(), new ArrayList<>()));
        historial.forEach((fecha, parecidos) -> {
            etiquetas.add(fecha.format(FECHA));
            Map<String, Integer> pct = calculadora.porcentajes(parecidos);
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
}
