package es.uclm.esi.iso2.cliente;

import static es.uclm.esi.iso2.cliente.SwingCu12.componentes;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Container;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import javax.swing.JLabel;
import javax.swing.JTable;

import org.junit.jupiter.params.provider.Arguments;

import es.uclm.esi.iso2.contratos.*;

/** Datos y acceso a componentes y matrices compartidos por las pruebas Swing de CU05. */
public final class DatosCu05Cliente {

    public static final LocalDate FECHA = LocalDate.of(2026, 3, 7);
    public static final LocalDateTime HORA = FECHA.atTime(9, 5);
    public static final SeguimientoPacienteDto P = plan("P", "RX", 12);
    public static final SeguimientoPacienteDto Q = plan("Q", "RX", 8);
    public static final SeguimientoPacienteDto R = plan("R", "ECO", 9);
    public static final String VOLVER = "Volver al área del paciente";

    private DatosCu05Cliente() { }

    public static SeguimientoPacienteDto plan(String id, String codigo, int total) {
        return new SeguimientoPacienteDto(id, codigo, FECHA, 1, UnidadPeriodicidadDto.DIAS, total);
    }

    public static PaginaOcurrenciasSeguimientoDto pagina(int desde, int maximo, int total) {
        long fin = Math.min((long) desde + maximo - 1, total);
        return new PaginaOcurrenciasSeguimientoDto(LongStream.rangeClosed(desde, fin)
                .mapToObj(n -> ocurrencia((int) n, null, null, false)).toList(),
                fin < total ? OptionalInt.of((int) (fin + 1)) : OptionalInt.empty());
    }

    public static OcurrenciaSeguimientoDto ocurrencia(int ordinal, EstadoSolicitudSeguimientoDto solicitud,
            EstadoCitaDto cita, boolean realizada) {
        return new OcurrenciaSeguimientoDto(ordinal, FECHA,
                Optional.ofNullable(solicitud).map(estado -> new SolicitudSeguimientoDto("S" + ordinal, estado)),
                Optional.ofNullable(cita).map(estado -> new CitaPacienteDto("C" + ordinal, HORA, "RX", estado)),
                realizada ? Optional.of(HORA) : Optional.empty());
    }

    public static JTable planes(Container raiz) {
        return tabla(raiz, "Código del tipo de prueba");
    }

    public static JTable ocurrencias(Container raiz) {
        return tabla(raiz, "N.º de ocurrencia");
    }

    private static JTable tabla(Container raiz, String columna) {
        return componentes(raiz).filter(JTable.class::isInstance).map(JTable.class::cast)
                .filter(tabla -> columna.equals(tabla.getColumnName(0))).findFirst().orElseThrow();
    }

    public static boolean texto(Container raiz, String fragmento) {
        return componentes(raiz).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .anyMatch(etiqueta -> etiqueta.getText() != null && etiqueta.getText().contains(fragmento));
    }

    public static List<Integer> ordinales(Container raiz) {
        JTable tabla = ocurrencias(raiz);
        var ordinales = new ArrayList<Integer>();
        for (int i = 0; i < tabla.getRowCount(); i++) {
            ordinales.add((Integer) tabla.getValueAt(i, 0));
        }
        return ordinales;
    }

    public static Stream<Arguments> matriz(String modelo, int cantidad, int totalPares,
            List<List<String>> niveles, Predicate<List<String>> factible) throws IOException {
        var archivo = Path.of("docs/pruebas/CU05-casos-prueba-cliente.md");
        Path raiz = Path.of("").toAbsolutePath();
        while (raiz != null && !Files.isRegularFile(raiz.resolve(archivo))) {
            raiz = raiz.getParent();
        }
        if (raiz == null) {
            throw new IOException("No se encontró el diseño de pruebas de CU05 cliente.");
        }
        var filas = Files.readAllLines(raiz.resolve(archivo)).stream()
                .filter(linea -> linea.startsWith("| " + modelo + "-"))
                .map(linea -> Arrays.stream(linea.split("\\|")).skip(1).map(String::strip).toList())
                .map(celdas -> celdas.subList(0, celdas.size() - 1)).toList();
        assertEquals(cantidad, filas.size());
        var ids = new HashSet<String>();
        var cubiertos = new HashSet<Par>();
        for (var fila : filas) {
            assertTrue(ids.add(fila.getFirst()), fila.toString());
            assertEquals(niveles.size() + 1, fila.size());
            var combinacion = fila.subList(1, fila.size());
            for (int i = 0; i < combinacion.size(); i++) {
                assertTrue(niveles.get(i).contains(combinacion.get(i)), fila.toString());
            }
            assertTrue(factible.test(combinacion), fila.toString());
            agregarPares(combinacion, cubiertos);
        }
        List<List<String>> universo = List.of(List.of());
        for (var valores : niveles) {
            universo = universo.stream().flatMap(previa -> valores.stream().<List<String>>map(valor -> {
                var tupla = new ArrayList<>(previa);
                tupla.add(valor);
                return tupla;
            })).toList();
        }
        var validos = new HashSet<Par>();
        universo.stream().filter(factible).forEach(fila -> agregarPares(fila, validos));
        assertEquals(totalPares, validos.size());
        assertEquals(validos, cubiertos);
        return filas.stream().map(fila -> Arguments.of(fila.toArray()));
    }

    private static void agregarPares(List<String> fila, Set<Par> pares) {
        for (int i = 0; i < fila.size(); i++) {
            for (int j = i + 1; j < fila.size(); j++) {
                pares.add(new Par(i, j, fila.get(i), fila.get(j)));
            }
        }
    }

    private record Par(int primera, int segunda, String valorPrimero, String valorSegundo) { }
}
