package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.boton;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.campo;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.componentes;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.edt;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.esperar;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.Rol;

@Timeout(20)
class ControladorEstadisticasGlobalesTest {

    private static final String CARGA =
            "Consultando estadísticas globales…";

    private static final String ERROR =
            "No se han podido consultar las estadísticas globales";

    private static final String DENEGADO =
            "No tienes acceso a las estadísticas globales";

    private static final EstadisticasGlobalesDto A =
            new EstadisticasGlobalesDto(
                    4, 2, 1, 1, 3, 1, 1,
                    1, 2, 1,
                    200.0 / 3, 100.0 / 3,
                    Map.of("URGENTE", 2L,
                            "PREFERENTE", 1L,
                            "ORDINARIO", 1L),
                    Map.of("TAC", 1L));

    private static final EstadisticasGlobalesDto B =
            new EstadisticasGlobalesDto(
                    8, 4, 2, 2, 6, 2, 2,
                    2, 4, 2,
                    200.0 / 3, 100.0 / 3,
                    Map.of("URGENTE", 4L,
                            "PREFERENTE", 2L,
                            "ORDINARIO", 2L),
                    Map.of("ECO", 2L));

    private static final EstadisticasGlobalesDto VACIO =
            new EstadisticasGlobalesDto(
                    0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0,
                    Map.of(), Map.of());

    @Test
    void disponibleParaAdministradorConFachada()
            throws Exception {

        try (var entorno = preparar()) {
            assertTrue(edt(entorno.controlador::disponible));
            assertEquals(0, entorno.llamadas.get());
        }
    }

    @Test
    void rechazaEntradaSinSesion() throws Exception {
        try (var entorno = preparar()) {
            edt(() -> {
                entorno.sesion = null;
            });

            comprobarEntradaDenegada(entorno);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class,
            names = "ADMINISTRADOR",
            mode = EnumSource.Mode.EXCLUDE)
    void rechazaEntradaDeOtroRol(Rol rol) throws Exception {
        try (var entorno = preparar()) {
            edt(() -> {
                entorno.sesion = new SesionUsuario(rol);
            });

            comprobarEntradaDenegada(entorno);
        }
    }

    @Test
    void rechazaEntradaSinFachada() throws Exception {
        try (var entorno = preparar()) {
            edt(() -> {
                entorno.fachada = null;
            });

            comprobarEntradaDenegada(entorno);
        }
    }

    @Test
    void consultaFueraDelEdtYPresentaLosResultados()
            throws Exception {

        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            var trabajo = entorno.lanzar(
                    entorno.controlador::activar, respuesta);

            assertEquals(CARGA, entorno.estado());
            assertFalse(edt(entorno.actualizar::isEnabled));

            entorno.completar(respuesta, trabajo);

            assertEquals(" ", entorno.estado());
            assertEquals(4L, entorno.totalSolicitudes());
            assertTrue(edt(entorno.actualizar::isEnabled));
            assertEquals(1, entorno.llamadas.get());
            assertFalse(entorno.consultaEnEdt.get());
            assertFalse(entorno.cambioFueraDelEdt.get());
        }
    }

    @Test
    void presentaEstadisticasVacias() throws Exception {
        try (var entorno = preparar()) {
            entorno.completarEntrada(VACIO);

            assertEquals(0L, entorno.totalSolicitudes());
            assertEquals(" ", entorno.estado());
            assertTrue(edt(entorno.actualizar::isEnabled));
        }
    }

    @Test
    void actualizarSustituyeLosDatosAnteriores()
            throws Exception {

        try (var entorno = preparar()) {
            entorno.completarEntrada(A);

            assertEquals(4L, entorno.totalSolicitudes());

            var respuesta = entorno.preparar(() -> B);

            var trabajo = entorno.lanzar(
                    () -> entorno.actualizar.doClick(0),
                    respuesta);

            entorno.completar(respuesta, trabajo);

            assertEquals(8L, entorno.totalSolicitudes());
            assertEquals(2, entorno.llamadas.get());
            assertEquals(" ", entorno.estado());
        }
    }

    @Test
    void impideConsultasSimultaneas() throws Exception {
        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            var trabajo = entorno.lanzar(
                    entorno.controlador::activar, respuesta);

            edt(() -> {
                entorno.actualizar.doClick(0);
                entorno.actualizar.doClick(0);
                entorno.controlador.activar();
            });

            assertEquals(1, entorno.llamadas.get());

            entorno.completar(respuesta, trabajo);

            assertEquals(4L, entorno.totalSolicitudes());
            assertEquals(1, entorno.llamadas.get());
        }
    }

    @Test
    void permiteReintentarTrasErrorTecnico()
            throws Exception {

        try (var entorno = preparar()) {
            var fallo = entorno.preparar(() -> {
                throw new IllegalStateException("Detalle interno");
            });

            entorno.completar(fallo, entorno.lanzar(
                    entorno.controlador::activar, fallo));

            assertEquals(ERROR, entorno.estado());
            assertTrue(edt(entorno.actualizar::isEnabled));
            entorno.comprobarTablasVacias();

            var respuesta = entorno.preparar(() -> B);

            entorno.completar(respuesta, entorno.lanzar(
                    () -> entorno.actualizar.doClick(0),
                    respuesta));

            assertEquals(8L, entorno.totalSolicitudes());
            assertEquals(2, entorno.llamadas.get());
        }
    }

    @Test
    void bloqueaActualizarTrasDenegacion()
            throws Exception {

        try (var entorno = preparar()) {
            var fallo = entorno.preparar(() -> {
                throw new SecurityException("Detalle interno");
            });

            entorno.completar(fallo, entorno.lanzar(
                    entorno.controlador::activar, fallo));

            assertEquals(DENEGADO, entorno.estado());
            assertFalse(edt(entorno.actualizar::isEnabled));
            entorno.comprobarTablasVacias();

            edt(() -> entorno.actualizar.doClick(0));

            assertEquals(1, entorno.llamadas.get());

            entorno.completarEntrada(B);

            assertEquals(8L, entorno.totalSolicitudes());
            assertEquals(2, entorno.llamadas.get());
        }
    }

    @Test
    void gestionaUnaRespuestaNula() throws Exception {
        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> null);

            entorno.completar(respuesta, entorno.lanzar(
                    entorno.controlador::activar, respuesta));

            assertEquals(ERROR, entorno.estado());
            assertTrue(edt(entorno.actualizar::isEnabled));
            entorno.comprobarTablasVacias();
        }
    }

    @ParameterizedTest
    @EnumSource(Perdida.class)
    void revalidaElAccesoAntesDeActualizar(Perdida perdida)
            throws Exception {

        try (var entorno = preparar()) {
            entorno.completarEntrada(A);

            edt(() -> {
                switch (perdida) {
                    case SESION -> entorno.sesion = null;
                    case FACHADA -> entorno.fachada = null;
                }
            });

            edt(() -> entorno.actualizar.doClick(0));

            assertEquals(" ", entorno.estado());
            assertFalse(edt(entorno.actualizar::isEnabled));
            entorno.comprobarTablasVacias();

            assertEquals(1, entorno.llamadas.get());
        }
    }

    @Test
    void descartaRespuestaAlCambiarLaSesion()
            throws Exception {

        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            var trabajo = entorno.lanzar(
                    entorno.controlador::activar, respuesta);

            edt(() -> {
                entorno.sesion =
                        new SesionUsuario(Rol.ADMINISTRADOR);
            });

            entorno.completar(respuesta, trabajo);

            assertEquals(" ", entorno.estado());
            entorno.comprobarTablasVacias();
            assertFalse(edt(entorno.actualizar::isEnabled));
        }
    }

    @Test
    void descartaRespuestaAlCambiarLaFachada()
            throws Exception {

        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            var trabajo = entorno.lanzar(
                    entorno.controlador::activar, respuesta);

            edt(() -> {
                entorno.fachada = () -> B;
            });

            entorno.completar(respuesta, trabajo);

            assertEquals(" ", entorno.estado());
            entorno.comprobarTablasVacias();
        }
    }

    @Test
    void volverCancelaLaConsultaYDelegaLaSalida()
            throws Exception {

        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            var trabajo = entorno.lanzar(
                    entorno.controlador::activar, respuesta);

            edt(() -> entorno.volver.doClick(0));

            assertTrue(trabajo.worker().isCancelled());
            assertEquals(1, entorno.vueltas.get());
            assertEquals(0, entorno.cierres.get());

            entorno.completar(respuesta, trabajo);

            assertEquals(" ", entorno.estado());
            entorno.comprobarTablasVacias();
            assertTrue(edt(entorno.controlador::disponible));
        }
    }

    @Test
    void cerrarSesionCancelaLaConsultaYDelegaEnCu00()
            throws Exception {

        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            var trabajo = entorno.lanzar(
                    entorno.controlador::activar, respuesta);

            edt(() -> entorno.cerrar.doClick(0));

            assertTrue(trabajo.worker().isCancelled());

            entorno.completar(respuesta, trabajo);

            assertEquals(0, entorno.vueltas.get());
            assertEquals(1, entorno.cierres.get());
            assertFalse(edt(entorno.controlador::disponible));

            entorno.comprobarTablasVacias();
        }
    }

    @Test
    void reentradaDescartaLaRespuestaAnterior()
            throws Exception {

        try (var entorno = preparar()) {
            var respuestaA = entorno.preparar(() -> A);

            var trabajoA = entorno.lanzar(
                    entorno.controlador::activar, respuestaA);

            edt(entorno.controlador::desactivar);

            assertTrue(trabajoA.worker().isCancelled());

            var respuestaB = entorno.preparar(() -> B);

            var trabajoB = entorno.lanzar(
                    entorno.controlador::activar, respuestaB);

            entorno.completar(respuestaB, trabajoB);

            assertEquals(8L, entorno.totalSolicitudes());

            entorno.completar(respuestaA, trabajoA);

            assertEquals(8L, entorno.totalSolicitudes());
            assertEquals(2, entorno.llamadas.get());
        }
    }

    @Test
    void permiteActivarYDesactivarDesdeOtroHilo()
            throws Exception {

        try (var entorno = preparar()) {
            var respuesta = entorno.preparar(() -> A);

            entorno.controlador.activar();

            var trabajo = edt(entorno::observarTrabajo);

            esperar(respuesta.inicio);

            entorno.completar(respuesta, trabajo);

            assertEquals(4L, entorno.totalSolicitudes());

            entorno.controlador.desactivar();

            edt(() -> {
                // Sincronizar con el EDT.
            });

            entorno.comprobarTablasVacias();
            assertEquals(" ", entorno.estado());
        }
    }

    @Test
    void rechazaDependenciasNulas() throws Exception {
        edt(() -> {
            var vista = new VistaEstadisticasGlobales();

            Supplier<Optional<SesionUsuario>> sesion =
                    Optional::empty;

            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasGlobales(
                            null, sesion, s -> Optional.empty(),
                            () -> {}, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasGlobales(
                            vista, null, s -> Optional.empty(),
                            () -> {}, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasGlobales(
                            vista, sesion, null,
                            () -> {}, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasGlobales(
                            vista, sesion, s -> Optional.empty(),
                            null, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> new ControladorEstadisticasGlobales(
                            vista, sesion, s -> Optional.empty(),
                            () -> {}, null));
        });
    }

    private static void comprobarEntradaDenegada(
            Entorno entorno) throws Exception {

        assertFalse(edt(entorno.controlador::disponible));

        edt(entorno.controlador::activar);

        assertEquals(DENEGADO, entorno.estado());
        assertFalse(edt(entorno.actualizar::isEnabled));
        assertEquals(0, entorno.llamadas.get());

        entorno.comprobarTablasVacias();
    }

    private enum Perdida {
        SESION, FACHADA
    }

    private record Trabajo(
            SwingWorker<?, ?> worker,
            CountDownLatch terminadoEnEdt) {
    }

    private static Entorno preparar() throws Exception {
        return edt(Entorno::new);
    }

    private static final class Respuesta {

        private final Supplier<EstadisticasGlobalesDto> resultado;

        private final CountDownLatch inicio =
                new CountDownLatch(1);

        private final CountDownLatch liberar =
                new CountDownLatch(1);

        private final CountDownLatch finFisico =
                new CountDownLatch(1);

        Respuesta(Supplier<EstadisticasGlobalesDto> resultado) {
            this.resultado = resultado;
        }

        EstadisticasGlobalesDto resolver() {
            inicio.countDown();

            try {
                long limite = System.nanoTime()
                        + TimeUnit.SECONDS.toNanos(8);

                while (true) {
                    try {
                        assertTrue(liberar.await(
                                limite - System.nanoTime(),
                                TimeUnit.NANOSECONDS));

                        return resultado.get();

                    } catch (InterruptedException cancelada) {
                        // Simula una consulta que sigue en curso
                        // aunque el cliente haya cancelado la espera.
                    }
                }
            } finally {
                finFisico.countDown();
            }
        }
    }

    private static final class Entorno implements AutoCloseable {

        private final VistaEstadisticasGlobales vista =
                new VistaEstadisticasGlobales();

        private final JButton actualizar =
                boton(vista, "Actualizar");

        private final JButton volver =
                boton(vista, "Volver");

        private final JButton cerrar =
                boton(vista, "Cerrar sesión");

        private final JLabel mensaje =
                componentes(vista, JLabel.class).stream()
                        .filter(e -> "Estado de las estadísticas globales"
                                .equals(e.getAccessibleContext()
                                        .getAccessibleName()))
                        .findFirst()
                        .orElseThrow();

        private final JTable resumen =
                componentes(vista, JTable.class).stream()
                        .filter(t -> "Resumen global".equals(
                                t.getAccessibleContext()
                                        .getAccessibleName()))
                        .findFirst()
                        .orElseThrow();

        private final Queue<Respuesta> pendientes =
                new ConcurrentLinkedQueue<>();

        private final Queue<Respuesta> preparadas =
                new ConcurrentLinkedQueue<>();

        private final AtomicInteger llamadas =
                new AtomicInteger();

        private final AtomicInteger vueltas =
                new AtomicInteger();

        private final AtomicInteger cierres =
                new AtomicInteger();

        private final AtomicBoolean consultaEnEdt =
                new AtomicBoolean();

        private final AtomicBoolean cambioFueraDelEdt =
                new AtomicBoolean();

        private SesionUsuario sesion =
                new SesionUsuario(Rol.ADMINISTRADOR);

        private GestionEstadisticasGlobales fachada = () -> {
            llamadas.incrementAndGet();

            if (SwingUtilities.isEventDispatchThread()) {
                consultaEnEdt.set(true);
            }

            var respuesta = pendientes.poll();

            assertNotNull(respuesta, "Consulta inesperada");

            return respuesta.resolver();
        };

        private final ControladorEstadisticasGlobales controlador =
                new ControladorEstadisticasGlobales(
                        vista,
                        () -> Optional.ofNullable(sesion),
                        usuario -> Optional.ofNullable(fachada),
                        vueltas::incrementAndGet,
                        () -> {
                            cierres.incrementAndGet();
                            sesion = null;
                        });

        Entorno() {
            componentes(vista, JTable.class).forEach(tabla ->
                    tabla.getModel().addTableModelListener(
                            evento -> registrarCambio()));

            actualizar.addPropertyChangeListener(
                    "enabled", evento -> registrarCambio());

            mensaje.addPropertyChangeListener(
                    "text", evento -> registrarCambio());
        }

        private void registrarCambio() {
            if (!SwingUtilities.isEventDispatchThread()) {
                cambioFueraDelEdt.set(true);
            }
        }

        Respuesta preparar(
                Supplier<EstadisticasGlobalesDto> resultado) {

            var respuesta = new Respuesta(resultado);

            pendientes.add(respuesta);
            preparadas.add(respuesta);

            return respuesta;
        }

        Trabajo observarTrabajo() {
            var worker = (SwingWorker<?, ?>)
                    campo(controlador, "enCurso");

            assertNotNull(worker);

            var terminado = new CountDownLatch(1);

            worker.addPropertyChangeListener(evento -> {
                if ("state".equals(evento.getPropertyName())
                        && evento.getNewValue()
                                == SwingWorker.StateValue.DONE) {

                    terminado.countDown();
                }
            });

            return new Trabajo(worker, terminado);
        }

        Trabajo lanzar(Runnable accion, Respuesta respuesta)
                throws Exception {

            var trabajo = edt(() -> {
                accion.run();
                return observarTrabajo();
            });

            esperar(respuesta.inicio);

            return trabajo;
        }

        void completar(Respuesta respuesta, Trabajo trabajo)
                throws Exception {

            respuesta.liberar.countDown();

            esperar(respuesta.finFisico);
            esperar(trabajo.terminadoEnEdt());
        }

        void completarEntrada(EstadisticasGlobalesDto datos)
                throws Exception {

            var respuesta = preparar(() -> datos);

            completar(respuesta, lanzar(
                    controlador::activar, respuesta));
        }

        String estado() throws Exception {
            return edt(mensaje::getText);
        }

        Object totalSolicitudes() throws Exception {
            return edt(() -> resumen.getValueAt(0, 1));
        }

        void comprobarTablasVacias() throws Exception {
            edt(() -> {
                for (JTable tabla :
                        componentes(vista, JTable.class)) {

                    assertEquals(0, tabla.getRowCount());
                }
            });
        }

        @Override
        public void close() throws Exception {
            try {
                edt(controlador::desactivar);
            } finally {
                preparadas.forEach(
                        respuesta -> respuesta.liberar.countDown());
            }

            assertFalse(consultaEnEdt.get(),
                    "La consulta se ejecutó en el EDT");

            assertFalse(cambioFueraDelEdt.get(),
                    "La vista cambió fuera del EDT");
        }
    }
}