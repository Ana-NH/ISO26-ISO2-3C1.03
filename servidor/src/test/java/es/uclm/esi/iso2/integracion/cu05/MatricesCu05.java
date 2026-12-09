package es.uclm.esi.iso2.integracion.cu05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.params.provider.Arguments;

/** Fuente compartida para ejecutar y auditar las filas del diseño versionado. */
public final class MatricesCu05 {

    private MatricesCu05() {
    }

    public static Stream<Arguments> filas(String modelo, int cantidad, int totalPares,
            List<List<String>> niveles, Predicate<List<String>> factible) throws IOException {
        Path raiz = Path.of("").toAbsolutePath();
        while (raiz != null && !Files.isRegularFile(raiz.resolve("docs/pruebas/CU05-casos-prueba.md"))) {
            raiz = raiz.getParent();
        }
        if (raiz == null) {
            throw new IOException("No se encontró el diseño de pruebas de CU05.");
        }
        List<List<String>> filas = Files.readAllLines(raiz.resolve("docs/pruebas/CU05-casos-prueba.md")).stream()
                .filter(linea -> linea.startsWith("| " + modelo + "-"))
                .map(linea -> Arrays.stream(linea.split("\\|")).skip(1).map(String::strip).toList())
                .map(celdas -> celdas.subList(0, celdas.size() - 1))
                .toList();
        assertEquals(cantidad, filas.size());
        Set<String> ids = new HashSet<>();
        Set<Par> cubiertos = new HashSet<>();
        for (List<String> fila : filas) {
            assertTrue(ids.add(fila.getFirst()), "Identificador repetido");
            assertEquals(niveles.size() + 1, fila.size());
            var valores = fila.subList(1, fila.size());
            for (int i = 0; i < niveles.size(); i++) {
                assertTrue(niveles.get(i).contains(valores.get(i)), fila.toString());
            }
            assertTrue(factible.test(valores), fila.toString());
            agregarPares(valores, cubiertos);
        }

        List<List<String>> universo = List.of(List.of());
        for (var valores : niveles) {
            universo = universo.stream().flatMap(anterior -> valores.stream().map(valor -> {
                var tupla = new ArrayList<>(anterior);
                tupla.add(valor);
                return (List<String>) tupla;
            })).toList();
        }
        Set<Par> validos = new HashSet<>();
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

    private record Par(int primeraColumna, int segundaColumna, String primero, String segundo) {
    }
}
