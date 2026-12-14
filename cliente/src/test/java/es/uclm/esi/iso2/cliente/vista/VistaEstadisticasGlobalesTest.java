package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.Map;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;

class VistaEstadisticasGlobalesTest {

    private static final String RESUMEN_VACIO =
            "No hay datos registrados";

    private static final String PRIORIDADES_VACIAS =
            "No hay solicitudes registradas";

    private static final String TIPOS_VACIOS =
            "No hay pruebas realizadas";

    @Test
    void presentaTodosLosIndicadoresGlobales() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();

            // Ejecutar
            vista.mostrarEstadisticas(estadisticas(true, true, true));

            // Comprobar
            var resumen = tabla(vista, "Resumen global");

            assertEquals(12, resumen.getRowCount());
            assertEquals(2, resumen.getColumnCount());

            assertEquals("Total de solicitudes",
                    resumen.getValueAt(0, 0));
            assertEquals(4L, resumen.getValueAt(0, 1));
            assertEquals(2L, resumen.getValueAt(1, 1));
            assertEquals(1L, resumen.getValueAt(2, 1));
            assertEquals(1L, resumen.getValueAt(3, 1));
            assertEquals(3L, resumen.getValueAt(4, 1));
            assertEquals(1L, resumen.getValueAt(5, 1));
            assertEquals(1L, resumen.getValueAt(6, 1));
            assertEquals(1L, resumen.getValueAt(7, 1));
            assertEquals(2L, resumen.getValueAt(8, 1));
            assertEquals(1L, resumen.getValueAt(9, 1));
            assertEquals("66,67 %", resumen.getValueAt(10, 1));
            assertEquals("33,33 %", resumen.getValueAt(11, 1));

            assertFalse(etiqueta(vista, RESUMEN_VACIO).isVisible());
            assertTrue(boton(vista, "Actualizar").isEnabled());
            assertEquals(" ", estado(vista));
        });
    }

    @ParameterizedTest
    @CsvSource({
        "false,false,false",
        "false,false,true",
        "false,true,false",
        "false,true,true",
        "true,false,false",
        "true,false,true",
        "true,true,false",
        "true,true,true"
    })
    void presentaCadaSeccionSegunSusDatos(
            boolean conResumen,
            boolean conPrioridades,
            boolean conTipos) throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();
            vista.mostrarEstadisticas(
                    estadisticas(true, true, true));

            // Ejecutar
            vista.mostrarEstadisticas(
                    estadisticas(conResumen, conPrioridades, conTipos));

            // Comprobar
            assertEquals(3, componentes(vista)
                    .filter(JTable.class::isInstance).count());

            assertEquals(12,
                    tabla(vista, "Resumen global").getRowCount());

            assertEquals(conPrioridades ? 3 : 0,
                    tabla(vista, "Solicitudes por prioridad")
                            .getRowCount());

            assertEquals(conTipos ? 1 : 0,
                    tabla(vista, "Pruebas realizadas por tipo")
                            .getRowCount());

            assertEquals(!conResumen,
                    etiqueta(vista, RESUMEN_VACIO).isVisible());

            assertEquals(!conPrioridades,
                    etiqueta(vista, PRIORIDADES_VACIAS).isVisible());

            assertEquals(!conTipos,
                    etiqueta(vista, TIPOS_VACIOS).isVisible());

            assertTrue(boton(vista, "Actualizar").isEnabled());
            assertEquals(" ", estado(vista));
        });
    }

    @Test
    void presentaLasAgrupacionesOrdenadas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();

            // Ejecutar
            vista.mostrarEstadisticas(
                    estadisticas(true, true, true));

            // Comprobar
            var prioridades = tabla(vista,
                    "Solicitudes por prioridad");

            assertEquals("ORDINARIO", prioridades.getValueAt(0, 0));
            assertEquals(1L, prioridades.getValueAt(0, 1));

            assertEquals("PREFERENTE", prioridades.getValueAt(1, 0));
            assertEquals(1L, prioridades.getValueAt(1, 1));

            assertEquals("URGENTE", prioridades.getValueAt(2, 0));
            assertEquals(2L, prioridades.getValueAt(2, 1));

            var tipos = tabla(vista, "Pruebas realizadas por tipo");

            assertEquals("TAC", tipos.getValueAt(0, 0));
            assertEquals(1L, tipos.getValueAt(0, 1));
        });
    }

    @Test
    void presentaCerosCuandoNoExistenDatos() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();

            // Ejecutar
            vista.mostrarEstadisticas(
                    estadisticas(false, false, false));

            // Comprobar
            var resumen = tabla(vista, "Resumen global");

            for (int fila = 0; fila < 10; fila++) {
                assertEquals(0L, resumen.getValueAt(fila, 1));
            }

            assertEquals("0,00 %", resumen.getValueAt(10, 1));
            assertEquals("0,00 %", resumen.getValueAt(11, 1));

            assertTrue(etiqueta(vista, RESUMEN_VACIO).isVisible());
            assertTrue(etiqueta(vista, PRIORIDADES_VACIAS).isVisible());
            assertTrue(etiqueta(vista, TIPOS_VACIOS).isVisible());
        });
    }

    @Test
    void impideModificarLasTablas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();
            vista.mostrarEstadisticas(
                    estadisticas(true, true, true));

            // Comprobar
            var tablas = componentes(vista)
                    .filter(JTable.class::isInstance)
                    .map(JTable.class::cast)
                    .toList();

            for (JTable tabla : tablas) {
                assertFalse(tabla.getTableHeader()
                        .getReorderingAllowed());

                for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                    for (int columna = 0;
                            columna < tabla.getColumnCount();
                            columna++) {

                        assertFalse(tabla.isCellEditable(fila, columna));
                    }
                }
            }
        });
    }

    @ParameterizedTest
    @CsvSource({
        "CARGA,true",
        "CARGA,false",
        "ERROR,true",
        "ERROR,false",
        "DENEGADO,true",
        "DENEGADO,false",
        "LIMPIO,true",
        "LIMPIO,false"
    })
    void limpiaDatosYConfiguraAcciones(
            Estado esperado, boolean completo) throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();

            vista.mostrarEstadisticas(
                    estadisticas(completo, completo, completo));

            // Ejecutar
            switch (esperado) {
                case CARGA -> vista.mostrarCarga();
                case ERROR -> vista.mostrarError();
                case DENEGADO -> vista.mostrarAccesoDenegado();
                case LIMPIO -> vista.limpiar();
            }

            // Comprobar
            assertEquals(esperado.mensaje, estado(vista));

            assertEquals(esperado.permitirActualizar,
                    boton(vista, "Actualizar").isEnabled());

            assertTrue(boton(vista, "Volver").isEnabled());
            assertTrue(boton(vista, "Cerrar sesión").isEnabled());

            var tablas = componentes(vista)
                    .filter(JTable.class::isInstance)
                    .map(JTable.class::cast)
                    .toList();

            for (JTable tabla : tablas) {
                assertEquals(0, tabla.getRowCount());
            }

            for (String aviso : List.of(
                    RESUMEN_VACIO, PRIORIDADES_VACIAS, TIPOS_VACIOS)) {

                assertFalse(etiqueta(vista, aviso).isVisible());
            }
        });
    }

    @Test
    void delegaLasAccionesYBloqueaActualizarDuranteLaCarga()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();

            var actualizaciones = new AtomicInteger();
            var vueltas = new AtomicInteger();
            var cierres = new AtomicInteger();

            vista.alActualizar(actualizaciones::incrementAndGet);
            vista.alVolver(vueltas::incrementAndGet);
            vista.alCerrarSesion(cierres::incrementAndGet);

            assertFalse(boton(vista, "Actualizar").isEnabled());

            // Ejecutar
            vista.mostrarEstadisticas(
                    estadisticas(true, true, true));

            boton(vista, "Actualizar").doClick(0);

            vista.mostrarCarga();

            boton(vista, "Actualizar").doClick(0);
            boton(vista, "Volver").doClick(0);
            boton(vista, "Cerrar sesión").doClick(0);

            // Comprobar
            assertEquals(1, actualizaciones.get());
            assertEquals(1, vueltas.get());
            assertEquals(1, cierres.get());
        });
    }

    @Test
    void permiteReintentarDespuesDeUnError() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();
            var actualizaciones = new AtomicInteger();

            vista.alActualizar(actualizaciones::incrementAndGet);

            // Ejecutar
            vista.mostrarError();
            boton(vista, "Actualizar").doClick(0);

            // Comprobar
            assertEquals(1, actualizaciones.get());

            vista.mostrarAccesoDenegado();
            boton(vista, "Actualizar").doClick(0);

            assertEquals(1, actualizaciones.get());
        });
    }

    @Test
    void reemplazaLosCallbacksAlRegistrarlosDeNuevo()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaEstadisticasGlobales();

            var sustituidos = new AtomicInteger();
            var actualizaciones = new AtomicInteger();
            var vueltas = new AtomicInteger();
            var cierres = new AtomicInteger();

            vista.alActualizar(sustituidos::incrementAndGet);
            vista.alVolver(sustituidos::incrementAndGet);
            vista.alCerrarSesion(sustituidos::incrementAndGet);

            // Ejecutar
            vista.alActualizar(actualizaciones::incrementAndGet);
            vista.alVolver(vueltas::incrementAndGet);
            vista.alCerrarSesion(cierres::incrementAndGet);

            vista.mostrarEstadisticas(
                    estadisticas(true, true, true));

            boton(vista, "Actualizar").doClick(0);
            boton(vista, "Volver").doClick(0);
            boton(vista, "Cerrar sesión").doClick(0);

            // Comprobar
            assertEquals(0, sustituidos.get());
            assertEquals(1, actualizaciones.get());
            assertEquals(1, vueltas.get());
            assertEquals(1, cierres.get());
        });
    }

    @Test
    void rechazaDatosYAccionesNulas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaEstadisticasGlobales();

            assertThrows(NullPointerException.class,
                    () -> vista.mostrarEstadisticas(null));

            assertThrows(NullPointerException.class,
                    () -> vista.alActualizar(null));

            assertThrows(NullPointerException.class,
                    () -> vista.alVolver(null));

            assertThrows(NullPointerException.class,
                    () -> vista.alCerrarSesion(null));
        });
    }

    private static EstadisticasGlobalesDto estadisticas(
            boolean resumen,
            boolean prioridades,
            boolean tipos) {

        return new EstadisticasGlobalesDto(
                resumen ? 4 : 0,
                resumen ? 2 : 0,
                resumen ? 1 : 0,
                resumen ? 1 : 0,
                resumen ? 3 : 0,
                resumen ? 1 : 0,
                resumen ? 1 : 0,
                resumen ? 1 : 0,
                resumen ? 2 : 0,
                resumen ? 1 : 0,
                resumen ? 200.0 / 3 : 0,
                resumen ? 100.0 / 3 : 0,
                prioridades
                        ? Map.of("URGENTE", 2L,
                                "PREFERENTE", 1L,
                                "ORDINARIO", 1L)
                        : Map.of(),
                tipos ? Map.of("TAC", 1L) : Map.of());
    }

    private static JTable tabla(
            VistaEstadisticasGlobales vista, String nombre) {

        return componentes(vista)
                .filter(JTable.class::isInstance)
                .map(JTable.class::cast)
                .filter(t -> nombre.equals(
                        t.getAccessibleContext().getAccessibleName()))
                .findFirst()
                .orElseThrow();
    }

    private static JLabel etiqueta(
            VistaEstadisticasGlobales vista, String texto) {

        return componentes(vista)
                .filter(JLabel.class::isInstance)
                .map(JLabel.class::cast)
                .filter(e -> texto.equals(e.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static JButton boton(
            VistaEstadisticasGlobales vista, String texto) {

        return componentes(vista)
                .filter(JButton.class::isInstance)
                .map(JButton.class::cast)
                .filter(b -> texto.equals(b.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static String estado(VistaEstadisticasGlobales vista) {
        return componentes(vista)
                .filter(JLabel.class::isInstance)
                .map(JLabel.class::cast)
                .filter(e -> "Estado de las estadísticas globales"
                        .equals(e.getAccessibleContext()
                                .getAccessibleName()))
                .findFirst()
                .orElseThrow()
                .getText();
    }

    private static Stream<Component> componentes(Component raiz) {
        return Stream.concat(
                Stream.of(raiz),
                raiz instanceof Container contenedor
                        ? Arrays.stream(contenedor.getComponents())
                                .flatMap(VistaEstadisticasGlobalesTest::componentes)
                        : Stream.empty());
    }

    private enum Estado {

        CARGA("Consultando estadísticas globales…", false),
        ERROR("No se han podido consultar las estadísticas globales", true),
        DENEGADO("No tienes acceso a las estadísticas globales", false),
        LIMPIO(" ", false);

        private final String mensaje;
        private final boolean permitirActualizar;

        Estado(String mensaje, boolean permitirActualizar) {
            this.mensaje = mensaje;
            this.permitirActualizar = permitirActualizar;
        }
    }
}