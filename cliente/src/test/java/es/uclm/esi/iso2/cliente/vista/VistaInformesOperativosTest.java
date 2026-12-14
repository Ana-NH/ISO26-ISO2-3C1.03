package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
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

import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.ResumenCancelacionesDto;
import es.uclm.esi.iso2.contratos.ResumenOcupacionAgendaDto;
import es.uclm.esi.iso2.contratos.ResumenTiemposEsperaDto;

class VistaInformesOperativosTest {
    private static final String OCUPACION_VACIA = "No hay datos de ocupación";
    private static final String ESPERA_VACIA = "No hay datos de disponibilidad de fechas";
    private static final String CANCELACIONES_VACIAS = "No hay cancelaciones registradas";

    @ParameterizedTest
    @CsvSource({"false,false,false", "false,false,true", "false,true,false", "false,true,true",
            "true,false,false", "true,false,true", "true,true,false", "true,true,true"})
    void presentaCadaSeccionSegunSusFilas(boolean conOcupacion, boolean conEspera, boolean conCancelaciones)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaInformesOperativos();
            vista.mostrarInforme(informe(true, true, true));

            // Ejecutar
            vista.mostrarInforme(informe(conOcupacion, conEspera, conCancelaciones));

            // Comprobar
            assertEquals(3, componentes(vista).filter(JTable.class::isInstance).count());
            comprobarSeccion(vista, "Ocupación de agendas", OCUPACION_VACIA, conOcupacion, 2);
            comprobarSeccion(vista, "Disponibilidad de fechas para medir esperas", ESPERA_VACIA, conEspera, 4);
            comprobarSeccion(vista, "Cancelaciones", CANCELACIONES_VACIAS, conCancelaciones, 1);
            assertEquals(" ", estado(vista));
            assertTrue(boton(vista, "Actualizar").isEnabled());
        });
    }

    @ParameterizedTest
    @CsvSource({"CARGA,true", "CARGA,false", "ERROR,true", "ERROR,false",
            "DENEGADO,true", "DENEGADO,false", "LIMPIO,true", "LIMPIO,false"})
    void limpiaDatosYConfiguraAccionesEnEstadosGlobales(Estado esperado, boolean completo) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaInformesOperativos();
            vista.mostrarInforme(informe(completo, true, completo));
            var tablas = componentes(vista).filter(JTable.class::isInstance).map(JTable.class::cast).toList();
            assertEquals(3, tablas.size());
            assertEquals(completo ? 3 : 1, tablas.stream().filter(tabla -> tabla.getRowCount() == 1).count());
            assertEquals(!completo, etiqueta(vista, OCUPACION_VACIA).isVisible());
            assertEquals(!completo, etiqueta(vista, CANCELACIONES_VACIAS).isVisible());

            // Ejecutar
            switch (esperado) {
                case CARGA -> vista.mostrarCarga();
                case ERROR -> vista.mostrarError();
                case DENEGADO -> vista.mostrarAccesoDenegado();
                case LIMPIO -> vista.limpiar();
            }

            // Comprobar
            assertEquals(esperado.mensaje, estado(vista));
            assertEquals(esperado.permitirActualizar, boton(vista, "Actualizar").isEnabled());
            assertTrue(boton(vista, "Volver").isEnabled());
            assertTrue(boton(vista, "Cerrar sesión").isEnabled());
            for (JTable tabla : tablas) {
                assertEquals(0, tabla.getRowCount(), tabla.getAccessibleContext().getAccessibleName());
            }
            for (String aviso : List.of(OCUPACION_VACIA, ESPERA_VACIA, CANCELACIONES_VACIAS)) {
                assertFalse(etiqueta(vista, aviso).isVisible());
            }
        });
    }

    @Test
    void delegaLasAccionesYBloqueaActualizarDuranteLaCarga() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaInformesOperativos();
            var actualizaciones = new AtomicInteger();
            var vueltas = new AtomicInteger();
            var cierres = new AtomicInteger();
            vista.alActualizar(actualizaciones::incrementAndGet);
            vista.alVolver(vueltas::incrementAndGet);
            vista.alCerrarSesion(cierres::incrementAndGet);
            assertFalse(boton(vista, "Actualizar").isEnabled());

            // Ejecutar
            vista.mostrarInforme(informe(true, true, true));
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
    void reemplazaLosCallbacksAlRegistrarlosDeNuevo() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var vista = new VistaInformesOperativos();
            vista.mostrarInforme(informe(true, true, true));
            var sustituidos = new AtomicInteger();
            var actualizaciones = new AtomicInteger();
            var vueltas = new AtomicInteger();
            var cierres = new AtomicInteger();
            vista.alActualizar(sustituidos::incrementAndGet);
            vista.alVolver(sustituidos::incrementAndGet);
            vista.alCerrarSesion(sustituidos::incrementAndGet);
            Runnable actualizar = actualizaciones::incrementAndGet;
            Runnable volver = vueltas::incrementAndGet;
            Runnable cerrar = cierres::incrementAndGet;

            // Ejecutar
            vista.alActualizar(actualizar);
            vista.alVolver(volver);
            vista.alCerrarSesion(cerrar);
            vista.alActualizar(actualizar);
            vista.alVolver(volver);
            vista.alCerrarSesion(cerrar);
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

    private static InformeOperativoDto informe(boolean ocupacion, boolean espera, boolean cancelaciones) {
        return new InformeOperativoDto(
                new ResumenOcupacionAgendaDto(ocupacion
                        ? List.of(new DetalleOcupacionMedicoDto("MED-001", 5, 0, 1)) : List.of()),
                new ResumenTiemposEsperaDto(espera
                        ? List.of(new DetalleEsperaPrioridadDto(PrioridadDto.ORDINARIO, 2, 2, 1, 0)) : List.of()),
                new ResumenCancelacionesDto(cancelaciones
                        ? List.of(new DetalleCancelacionTipoPruebaDto("TAC", 0)) : List.of()));
    }

    private static void comprobarSeccion(VistaInformesOperativos vista, String nombre, String aviso,
            boolean conFilas, int columnaConCero) {
        var tabla = componentes(vista).filter(JTable.class::isInstance).map(JTable.class::cast)
                .filter(t -> nombre.equals(t.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
        assertEquals(conFilas ? 1 : 0, tabla.getRowCount());
        assertEquals(!conFilas, etiqueta(vista, aviso).isVisible());
        if (conFilas) {
            assertEquals(0L, tabla.getValueAt(0, columnaConCero));
            assertFalse(tabla.isCellEditable(0, columnaConCero));
        }
    }

    private static JLabel etiqueta(VistaInformesOperativos vista, String texto) {
        return componentes(vista).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> texto.equals(etiqueta.getText())).findFirst().orElseThrow();
    }

    private static JButton boton(VistaInformesOperativos vista, String texto) {
        return componentes(vista).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> texto.equals(boton.getText())).findFirst().orElseThrow();
    }

    private static String estado(VistaInformesOperativos vista) {
        return componentes(vista).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(e -> "Estado de los informes operativos".equals(e.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow().getText();
    }

    private static Stream<Component> componentes(Component raiz) {
        return Stream.concat(Stream.of(raiz), raiz instanceof Container contenedor
                ? Arrays.stream(contenedor.getComponents()).flatMap(VistaInformesOperativosTest::componentes)
                : Stream.empty());
    }

    private enum Estado {
        CARGA("Consultando informes operativos…", false),
        ERROR("No se han podido consultar los informes operativos", true),
        DENEGADO("No tienes acceso a los informes operativos", false),
        LIMPIO(" ", false);

        private final String mensaje;
        private final boolean permitirActualizar;

        Estado(String mensaje, boolean permitirActualizar) {
            this.mensaje = mensaje;
            this.permitirActualizar = permitirActualizar;
        }
    }
}
