package es.uclm.esi.iso2.integracion.cu20;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Arrays;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.controlador.ControladorGestionIntegraciones;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.contratos.ConfiguracionIntegracionDto;
import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;
import es.uclm.esi.iso2.controlador.GestionIntegracionesAdaptador;
import es.uclm.esi.iso2.integracion.IntegracionHospitalaria;
import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;
import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstadoIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;
import es.uclm.esi.iso2.modelo.TipoSistemaHospitalario;
import es.uclm.esi.iso2.modelo.EstandarInteroperabilidad;
import es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria;

class GestionIntegracionesCu20IntegracionTest {

    private static final long LIMITE_SEGUNDOS = 5;
    private static final String ENDPOINT = "https://hospital.example.test/cu20";

    private static void enEdt(Runnable accion) throws Exception {
        enEdt(() -> {
            accion.run();
            return null;
        });
    }

    private static <T> T enEdt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        try {
            return tarea.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
        } catch (ExecutionException excepcion) {
            if (excepcion.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }
            throw excepcion;
        } finally {
            tarea.cancel(false);
        }
    }

    private static void esperarEnEdt(BooleanSupplier condicion) throws Exception {
        var completa = new CompletableFuture<Boolean>();
        Timer reloj = enEdt(() -> {
            Timer temporizador = new Timer(10, evento -> {
                if (condicion.getAsBoolean()) {
                    completa.complete(true);
                }
            });
            temporizador.start();
            return temporizador;
        });
        try {
            assertTrue(completa.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
        } finally {
            enEdt(reloj::stop);
        }
    }

    private static Stream<Component> componentes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(componente -> componente instanceof Container hijo
                ? Stream.concat(Stream.of(componente), componentes(hijo)) : Stream.of(componente));
    }

    private static JButton boton(Container panel, String texto) {
        return componentes(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> texto.equals(boton.getText())).findFirst().orElseThrow();
    }

    private static JTextField campo(Container panel, String texto) {
        return componentes(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> texto.equals(etiqueta.getText()))
                .map(etiqueta -> (JTextField) etiqueta.getLabelFor()).findFirst().orElseThrow();
    }

    private static JTextArea mensajes(Container panel) {
        return componentes(panel).filter(JTextArea.class::isInstance)
                .map(JTextArea.class::cast).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("INT-01")
    void recorreLasCuatroOperacionesConServicioYAdaptadorReales() throws Exception {
        var externo = new IntegracionHospitalariaDoble();
        var entorno = abrir(externo);
        esperarMensaje(entorno.vista, "No hay integraciones registradas.");

        registrarDesdeVista(entorno, "INT-01");
        esperarEstado(entorno.vista, EstadoIntegracionDto.PENDIENTE);

        enEdt(() -> boton(entorno.vista, "Consultar").doClick(0));
        esperarMensaje(entorno.vista, "Listado de integraciones actualizado.");

        enEdt(() -> {
            seleccionarFila(entorno.vista, 0);
            boton(entorno.vista, "Activar / verificar").doClick(0);
        });
        esperarEstado(entorno.vista, EstadoIntegracionDto.ACTIVA);

        enEdt(() -> boton(entorno.vista, "Deshabilitar").doClick(0));
        esperarEstado(entorno.vista, EstadoIntegracionDto.DESHABILITADA);

        var almacenadas = entorno.servicio.consultarIntegraciones(Rol.ADMINISTRADOR);
        assertEquals(EstadoIntegracion.DESHABILITADA, almacenadas.getFirst().getEstado());
        assertEquals(1, externo.getVerificaciones());
        assertEquals(0, externo.getSincronizaciones());
    }

    @Test
    @DisplayName("INT-02")
    void integraLaVerificacionNegativaComoErrorDeConexion() throws Exception {
        var externo = new IntegracionHospitalariaDoble();
        externo.configurarResultadoVerificacion(
                new ResultadoIntegracion(false, EstadoIntegracion.ERROR_CONEXION, "No disponible"));
        var entorno = abrir(externo);
        esperarMensaje(entorno.vista, "No hay integraciones registradas.");

        registrarDesdeVista(entorno, "INT-02");
        esperarEstado(entorno.vista, EstadoIntegracionDto.PENDIENTE);
        enEdt(() -> {
            seleccionarFila(entorno.vista, 0);
            boton(entorno.vista, "Activar / verificar").doClick(0);
        });
        esperarEstado(entorno.vista, EstadoIntegracionDto.ERROR_CONEXION);

        enEdt(() -> assertEquals(
                "No se pudo verificar la conexión. El listado refleja el estado actualizado.",
                mensajes(entorno.vista).getText()));
        assertEquals(EstadoIntegracion.ERROR_CONEXION,
                entorno.servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        assertEquals(1, externo.getVerificaciones());
        assertEquals(0, externo.getSincronizaciones());
    }

    @Test
    @DisplayName("INT-03")
    void conservaValidacionYAutorizacionSinLlamarAlSistemaExterno() throws Exception {
        var externo = new IntegracionHospitalariaDoble();
        var entorno = abrir(externo);
        esperarMensaje(entorno.vista, "No hay integraciones registradas.");
        registrarDesdeVista(entorno, "INT-03");
        esperarEstado(entorno.vista, EstadoIntegracionDto.PENDIENTE);

        enEdt(() -> {
            rellenar(entorno.vista, "INT-03", ENDPOINT);
            boton(entorno.vista, "Registrar").doClick(0);
        });
        esperarMensaje(entorno.vista,
                "El registro fue rechazado. Revise los datos y si el identificador ya existe.");

        assertThrows(
                IllegalArgumentException.class,
                () -> entorno.adaptador.activarYVerificar(Rol.ADMINISTRADOR, "NO-EXISTE"));
        assertThrows(
                SecurityException.class,
                () -> entorno.adaptador.activarYVerificar(Rol.MEDICO, "INT-03"));

        var estado = entorno.servicio.consultarIntegraciones(Rol.ADMINISTRADOR);
        assertEquals(1, estado.size());
        assertEquals(EstadoIntegracion.PENDIENTE, estado.getFirst().getEstado());
        assertEquals(0, externo.getVerificaciones());
    }

    @Test
    @DisplayName("INT-04")
    void distingueExcepcionYResultadoExternoNuloDeLaVerificacionNegativa() throws Exception {
        for (boolean devuelveNulo : new boolean[] {false, true}) {
            var externo = new IntegracionControlada();
            if (devuelveNulo) {
                externo.resultado = null;
            } else {
                externo.fallo = new IllegalStateException("detalle técnico reservado");
            }
            var entorno = abrir(externo);
            esperarMensaje(entorno.vista, "No hay integraciones registradas.");
            registrarDesdeVista(entorno, "INT-04-" + devuelveNulo);
            esperarEstado(entorno.vista, EstadoIntegracionDto.PENDIENTE);
            enEdt(() -> {
                seleccionarFila(entorno.vista, 0);
                boton(entorno.vista, "Activar / verificar").doClick(0);
            });
            esperarMensaje(
                    entorno.vista,
                    "No se pudo completar la operación. Consulte el estado antes de volver a actuar.");

            enEdt(() -> {
                assertEquals(1, tabla(entorno.vista).getRowCount());
                assertEquals("PENDIENTE", tabla(entorno.vista).getValueAt(0, 4));
                assertFalse(mensajes(entorno.vista).getText().contains("detalle técnico reservado"));
            });
            assertEquals(EstadoIntegracion.PENDIENTE,
                    entorno.servicio.consultarIntegraciones(Rol.ADMINISTRADOR).getFirst().getEstado());
        }
    }

    @Test
    @DisplayName("INT-05")
    void noBloqueaEdtNiDuplicaVerificacionDuranteSalidaYReentrada() throws Exception {
        var externo = new IntegracionControlada();
        externo.bloquearVerificacion = true;
        var entorno = abrir(externo);
        esperarMensaje(entorno.vista, "No hay integraciones registradas.");
        registrarDesdeVista(entorno, "INT-05");
        esperarEstado(entorno.vista, EstadoIntegracionDto.PENDIENTE);

        try {
            enEdt(() -> {
                seleccionarFila(entorno.vista, 0);
                boton(entorno.vista, "Activar / verificar").doClick(0);
            });
            assertTrue(externo.verificacionIniciada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));

            enEdt(() -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                assertFalse(boton(entorno.vista, "Activar / verificar").isEnabled());
                entorno.controlador.desactivar();
                entorno.controlador.activar();
                assertEquals(0, tabla(entorno.vista).getRowCount());
                assertEquals(1, externo.verificaciones.get());
            });
        } finally {
            externo.liberarVerificacion.countDown();
        }

        esperarEstado(entorno.vista, EstadoIntegracionDto.ACTIVA);
        enEdt(() -> {
            assertEquals(1, tabla(entorno.vista).getRowCount());
            assertEquals("INT-05", tabla(entorno.vista).getValueAt(0, 0));
            assertEquals(EstadoIntegracionDto.ACTIVA.name(), tabla(entorno.vista).getValueAt(0, 4));
        });
        assertEquals(1, externo.verificaciones.get());
    }

    private static Entorno abrir(IntegracionHospitalaria externo) throws Exception {
        var servicio = new ServicioIntegracionHospitalaria(externo);
        var adaptador = new GestionIntegracionesAdaptador(servicio);
        return enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            var sesion = new SesionUsuario(Rol.ADMINISTRADOR);
            var controlador = new ControladorGestionIntegraciones(
                    vista, adaptador, () -> Optional.of(sesion));
            controlador.iniciar();
            controlador.activar();
            return new Entorno(vista, controlador, servicio, adaptador);
        });
    }

    private static void registrarDesdeVista(Entorno entorno, String id) throws Exception {
        enEdt(() -> {
            rellenar(entorno.vista, id, ENDPOINT);
            boton(entorno.vista, "Registrar").doClick(0);
        });
    }

    private static void rellenar(VistaGestionIntegraciones vista, String id, String endpoint) {
        campo(vista, "Identificador").setText(id);
        campo(vista, "URL del endpoint").setText(endpoint);
        combo(vista, 0).setSelectedItem(TipoSistemaHospitalarioDto.HCE);
        combo(vista, 1).setSelectedItem(EstandarInteroperabilidadDto.FHIR);
    }

    private static JComboBox<?> combo(VistaGestionIntegraciones vista, int indice) {
        return componentes(vista).filter(JComboBox.class::isInstance)
                .map(JComboBox.class::cast).toList().get(indice);
    }

    private static JTable tabla(VistaGestionIntegraciones vista) {
        return componentes(vista).filter(JTable.class::isInstance)
                .map(JTable.class::cast).findFirst().orElseThrow();
    }

    private static void seleccionarFila(VistaGestionIntegraciones vista, int indice) {
        tabla(vista).setRowSelectionInterval(indice, indice);
    }

    private static void esperarMensaje(VistaGestionIntegraciones vista, String esperado) throws Exception {
        esperarEnEdt(() -> esperado.equals(mensajes(vista).getText()));
    }

    private static void esperarEstado(VistaGestionIntegraciones vista, EstadoIntegracionDto estado)
            throws Exception {
        esperarEnEdt(() -> {
            JTable tabla = tabla(vista);
            for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                if (estado.name().equals(tabla.getValueAt(fila, 4))) {
                    return true;
                }
            }
            return false;
        });
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS)) {
                throw new AssertionError("La llamada externa no se liberó a tiempo");
            }
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(excepcion);
        }
    }

    private record Entorno(
            VistaGestionIntegraciones vista,
            ControladorGestionIntegraciones controlador,
            ServicioIntegracionHospitalaria servicio,
            GestionIntegracionesAdaptador adaptador) {
    }

    private static final class IntegracionControlada implements IntegracionHospitalaria {
        private final CountDownLatch verificacionIniciada = new CountDownLatch(1);
        private final CountDownLatch liberarVerificacion = new CountDownLatch(1);
        private final AtomicInteger verificaciones = new AtomicInteger();
        private volatile ResultadoIntegracion resultado =
                new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Conexión disponible");
        private volatile RuntimeException fallo;
        private volatile boolean bloquearVerificacion;

        @Override
        public ResultadoIntegracion verificarConexion(ConfiguracionIntegracion config) {
            verificaciones.incrementAndGet();
            verificacionIniciada.countDown();
            if (bloquearVerificacion) {
                await(liberarVerificacion);
            }
            if (fallo != null) {
                throw fallo;
            }
            return resultado;
        }

        @Override
        public ResultadoIntegracion sincronizarDatos(ConfiguracionIntegracion config, String referenciaDatos) {
            throw new AssertionError("La sincronización no forma parte de las operaciones del cliente CU20");
        }
    }
}
