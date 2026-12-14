package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.iniciar;
import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.pulsar;
import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.visible;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.boton;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.componentes;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.edt;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.esperar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelListener;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.Rol;

@Timeout(20)
class AplicacionClienteEstadisticasGlobalesTest {

    private static final String ABRIR =
            "Estadísticas globales";

    private static final String AREA =
            "Área inicial: ADMINISTRADOR";

    @ParameterizedTest
    @EnumSource(Rol.class)
    void limitaElAccesoALaSesionDelAdministrador(Rol rol)
            throws Exception {

        // Preparar
        var sesiones = new AccesoCu19Prueba(rol);

        var estadisticas = new FachadaPrueba(
                referencia -> datos(4));

        var interfaz = montar(
                AplicacionCliente.conEstadisticasGlobales(
                        sesiones, estadisticas::vincular));

        boolean administrador = rol == Rol.ADMINISTRADOR;

        edt(() -> {
            assertFalse(visible(
                    boton(interfaz.panel(), ABRIR),
                    interfaz.panel()));

            boton(interfaz.panel(), ABRIR).doClick(0);

            assertFalse(interfaz.vista().isVisible());

            assertTrue(componentes(
                    interfaz.panel(),
                    VistaInicioSesion.class)
                    .getFirst().isVisible());
        });

        assertTrue(estadisticas.vinculadas.isEmpty());
        assertTrue(estadisticas.consultas.isEmpty());

        // Ejecutar
        iniciar(interfaz.panel());

        // Comprobar
        edt(() -> {
            var opcion = boton(interfaz.panel(), ABRIR);

            assertEquals(administrador,
                    visible(opcion, interfaz.panel()));

            if (!administrador) {
                opcion.doClick(0);

                assertFalse(interfaz.vista().isVisible());

                assertTrue(areaVisible(
                        interfaz.panel(),
                        "Área inicial: " + rol));
            }
        });

        if (administrador) {
            interfaz.abrirYEsperar(4L);

            estadisticas.comprobarConsultas(
                    sesiones.referencia(1));

            assertEquals(
                    List.of(sesiones.referencia(1)),
                    List.copyOf(estadisticas.vinculadas));

        } else {
            assertTrue(estadisticas.consultas.isEmpty());
            assertTrue(estadisticas.vinculadas.isEmpty());
        }

        assertEquals(1, sesiones.aperturas.get());
    }

    @Test
    void omiteCu21CuandoNoEstaConfigurado()
            throws Exception {

        // Preparar
        var aplicacion = new AplicacionCliente(
                (dni, contrasena) -> Rol.ADMINISTRADOR);

        var panel = edt(() ->
                aplicacion.crearNavegador().getPanelPrincipal());

        // Ejecutar
        iniciar(panel);

        // Comprobar
        edt(() -> {
            assertTrue(areaVisible(panel, AREA));

            assertTrue(componentes(
                    panel, VistaEstadisticasGlobales.class)
                    .isEmpty());

            assertTrue(componentes(panel, JButton.class)
                    .stream()
                    .noneMatch(b -> ABRIR.equals(b.getText())));
        });
    }

    @Test
    void permiteVolverYReentrarSinDuplicarLaVista()
            throws Exception {

        // Preparar
        var sesiones = new AccesoCu19Prueba(
                Rol.ADMINISTRADOR);

        var estadisticas = new FachadaPrueba(
                referencia -> datos(4));

        var interfaz = montar(
                AplicacionCliente.conEstadisticasGlobales(
                        sesiones, estadisticas::vincular));

        iniciar(interfaz.panel());

        interfaz.abrirYEsperar(4L);

        // Ejecutar
        edt(() -> {
            pulsar(interfaz.panel(), "Volver");

            assertTrue(areaVisible(interfaz.panel(), AREA));
            assertFalse(interfaz.vista().isVisible());

            comprobarPanelLimpio(interfaz.vista());
        });

        interfaz.abrirYEsperar(4L);

        // Comprobar
        edt(() -> {
            var vistas = componentes(
                    interfaz.panel(),
                    VistaEstadisticasGlobales.class);

            assertEquals(1, vistas.size());
            assertSame(interfaz.vista(), vistas.getFirst());
        });

        assertEquals(1, sesiones.aperturas.get());
        assertTrue(sesiones.cierres.isEmpty());

        assertEquals(
                List.of(sesiones.referencia(1)),
                List.copyOf(estadisticas.vinculadas));

        estadisticas.comprobarConsultas(
                sesiones.referencia(1),
                sesiones.referencia(1));
    }

    @Test
    void actualizaLosDatosConLaMismaSesion()
            throws Exception {

        // Preparar
        var sesiones = new AccesoCu19Prueba(
                Rol.ADMINISTRADOR);

        var total = new AtomicInteger(4);

        var estadisticas = new FachadaPrueba(
                referencia -> datos(total.get()));

        var interfaz = montar(
                AplicacionCliente.conEstadisticasGlobales(
                        sesiones, estadisticas::vincular));

        iniciar(interfaz.panel());

        interfaz.abrirYEsperar(4L);

        // Ejecutar
        total.set(8);

        interfaz.actualizarYEsperar(8L);

        // Comprobar
        assertEquals(1, sesiones.aperturas.get());

        assertEquals(
                List.of(sesiones.referencia(1)),
                List.copyOf(estadisticas.vinculadas));

        estadisticas.comprobarConsultas(
                sesiones.referencia(1),
                sesiones.referencia(1));
    }

    @Test
    void cerrarSesionLimpiaLosDatosYRevocaElAcceso()
            throws Exception {

        // Preparar
        var sesiones = new AccesoCu19Prueba(
                Rol.ADMINISTRADOR);

        var estadisticas = new FachadaPrueba(
                referencia -> datos(4));

        var interfaz = montar(
                AplicacionCliente.conEstadisticasGlobales(
                        sesiones, estadisticas::vincular));

        iniciar(interfaz.panel());

        interfaz.abrirYEsperar(4L);

        // Ejecutar
        edt(() -> {
            pulsar(interfaz.panel(), "Cerrar sesión");

            // Comprobar
            assertFalse(interfaz.vista().isVisible());

            assertTrue(componentes(
                    interfaz.panel(),
                    VistaInicioSesion.class)
                    .getFirst().isVisible());

            assertFalse(visible(
                    boton(interfaz.panel(), ABRIR),
                    interfaz.panel()));

            comprobarPanelLimpio(interfaz.vista());
        });

        assertEquals(
                sesiones.referencia(1),
                sesiones.cierre());

        estadisticas.comprobarConsultas(
                sesiones.referencia(1));
    }

    @Test
    void nuevaSesionObtieneUnaFachadaIndependiente()
            throws Exception {

        // Preparar
        var sesiones = new AccesoCu19Prueba(
                Rol.ADMINISTRADOR);

        var estadisticas = new FachadaPrueba(
                referencia -> datos(
                        referencia.equals(sesiones.referencia(1))
                                ? 4 : 8));

        var interfaz = montar(
                AplicacionCliente.conEstadisticasGlobales(
                        sesiones, estadisticas::vincular));

        iniciar(interfaz.panel());

        interfaz.abrirYEsperar(4L);

        // Ejecutar
        edt(() -> {
            pulsar(interfaz.panel(), "Cerrar sesión");
            comprobarPanelLimpio(interfaz.vista());
        });

        assertEquals(
                sesiones.referencia(1),
                sesiones.cierre());

        esperarEntradaHabilitada(interfaz.panel());

        iniciar(interfaz.panel());

        interfaz.abrirYEsperar(8L);

        // Comprobar
        assertEquals(2, sesiones.aperturas.get());

        assertEquals(
                List.of(
                        sesiones.referencia(1),
                        sesiones.referencia(2)),
                List.copyOf(estadisticas.vinculadas));

        estadisticas.comprobarConsultas(
                sesiones.referencia(1),
                sesiones.referencia(2));
    }

    @Test
    void rechazaDependenciasNulas() {
        var sesiones = new AccesoCu19Prueba(
                Rol.ADMINISTRADOR);

        assertThrows(NullPointerException.class,
                () -> AplicacionCliente.conEstadisticasGlobales(
                        null, referencia -> () -> datos(4)));

        assertThrows(NullPointerException.class,
                () -> AplicacionCliente.conEstadisticasGlobales(
                        sesiones, null));
    }

    private static Interfaz montar(
            AplicacionCliente aplicacion) throws Exception {

        return edt(() -> {
            var panel = aplicacion.crearNavegador()
                    .getPanelPrincipal();

            var vista = componentes(
                    panel, VistaEstadisticasGlobales.class)
                    .getFirst();

            var resumen = componentes(vista, JTable.class)
                    .stream()
                    .filter(tabla -> "Resumen global".equals(
                            tabla.getAccessibleContext()
                                    .getAccessibleName()))
                    .findFirst()
                    .orElseThrow();

            return new Interfaz(panel, vista, resumen);
        });
    }

    private static boolean areaVisible(
            JPanel panel, String titulo) {

        return componentes(panel, JLabel.class)
                .stream()
                .anyMatch(etiqueta ->
                        titulo.equals(etiqueta.getText())
                                && visible(etiqueta, panel));
    }

    private static void comprobarPanelLimpio(
            VistaEstadisticasGlobales vista) {

        assertTrue(componentes(vista, JTable.class)
                .stream()
                .allMatch(tabla -> tabla.getRowCount() == 0));

        assertFalse(boton(vista, "Actualizar").isEnabled());
    }

    private static void esperarEntradaHabilitada(
            JPanel panel) throws Exception {

        var habilitado = new CountDownLatch(1);

        java.beans.PropertyChangeListener observar = evento -> {
            if (Boolean.TRUE.equals(evento.getNewValue())) {
                habilitado.countDown();
            }
        };

        var entrar = edt(() -> {
            var inicio = componentes(
                    panel, VistaInicioSesion.class).getFirst();

            var boton = boton(inicio, "Iniciar sesión");

            boton.addPropertyChangeListener(
                    "enabled", observar);

            if (boton.isEnabled()) {
                habilitado.countDown();
            }

            return boton;
        });

        try {
            esperar(habilitado);
        } finally {
            edt(() -> entrar.removePropertyChangeListener(
                    "enabled", observar));
        }
    }

    private static EstadisticasGlobalesDto datos(long total) {
        return new EstadisticasGlobalesDto(
                total,
                total,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                Map.of("ORDINARIO", total),
                Map.of());
    }

    private record Interfaz(
            JPanel panel,
            VistaEstadisticasGlobales vista,
            JTable resumen) {

        void abrirYEsperar(long total) throws Exception {
            ejecutarYEsperar(
                    () -> pulsar(panel, ABRIR), total);
        }

        void actualizarYEsperar(long total) throws Exception {
            ejecutarYEsperar(
                    () -> boton(vista, "Actualizar").doClick(0),
                    total);
        }

        private void ejecutarYEsperar(
                Runnable accion, long total) throws Exception {

            var actualizado = new CountDownLatch(1);

            TableModelListener observar = evento -> {
                if (resumen.getRowCount() == 12
                        && Long.valueOf(total).equals(
                                resumen.getValueAt(0, 1))) {

                    actualizado.countDown();
                }
            };

            edt(() -> resumen.getModel()
                    .addTableModelListener(observar));

            try {
                edt(accion);

                esperar(actualizado);

                edt(() -> {
                    assertTrue(vista.isVisible());

                    assertEquals(12, resumen.getRowCount());

                    assertEquals(total,
                            resumen.getValueAt(0, 1));

                    assertTrue(boton(
                            vista, "Actualizar").isEnabled());
                });

            } finally {
                edt(() -> resumen.getModel()
                        .removeTableModelListener(observar));
            }
        }
    }

    private record Consulta(
            String referencia,
            boolean enEdt) {
    }

    private static final class FachadaPrueba {

        private final Queue<String> vinculadas =
                new ConcurrentLinkedQueue<>();

        private final Queue<Consulta> consultas =
                new ConcurrentLinkedQueue<>();

        private final Function<String, EstadisticasGlobalesDto>
                respuesta;

        FachadaPrueba(
                Function<String, EstadisticasGlobalesDto>
                        respuesta) {

            this.respuesta = respuesta;
        }

        GestionEstadisticasGlobales vincular(
                String referencia) {

            vinculadas.add(referencia);

            return () -> {
                consultas.add(new Consulta(
                        referencia,
                        SwingUtilities.isEventDispatchThread()));

                return respuesta.apply(referencia);
            };
        }

        void comprobarConsultas(String... referencias) {
            var esperadas = List.of(referencias)
                    .stream()
                    .map(referencia ->
                            new Consulta(referencia, false))
                    .toList();

            assertEquals(
                    esperadas,
                    List.copyOf(consultas));
        }
    }
}