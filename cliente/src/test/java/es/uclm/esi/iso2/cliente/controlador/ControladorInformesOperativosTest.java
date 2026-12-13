package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.boton;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.campo;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.componentes;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.edt;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.esperar;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.ResumenCancelacionesDto;
import es.uclm.esi.iso2.contratos.ResumenOcupacionAgendaDto;
import es.uclm.esi.iso2.contratos.ResumenTiemposEsperaDto;
import es.uclm.esi.iso2.contratos.Rol;

@Timeout(20)
class ControladorInformesOperativosTest {
    private static final String CARGA = "Consultando informes operativos…";
    private static final String ERROR = "No se han podido consultar los informes operativos";
    private static final String DENEGADO = "No tienes acceso a los informes operativos";
    private static final String DETALLE_INTERNO = "dato-interno-de-la-consulta";
    private static final List<String> AVISOS = List.of("No hay datos de ocupación",
            "No hay datos de disponibilidad de fechas", "No hay cancelaciones registradas");
    private static final List<List<String>> ENCABEZADOS = List.of(
            List.of("Médico", "Huecos disponibles", "Huecos ocupados", "Huecos bloqueados"),
            List.of("Prioridad", "Solicitudes", "Con fecha de solicitud", "Con fecha programada",
                    "Con fecha de realización"),
            List.of("Tipo de prueba", "Citas canceladas"));
    private static final InformeOperativoDto A = informe(
            List.of(new DetalleOcupacionMedicoDto("MED-001", 5, 0, 1)),
            List.of(new DetalleEsperaPrioridadDto(PrioridadDto.ORDINARIO, 2, 2, 1, 0)),
            List.of(new DetalleCancelacionTipoPruebaDto("TAC", 0)));
    private static final InformeOperativoDto B = informe(
            List.of(new DetalleOcupacionMedicoDto("MED-002", 2, 1, 0)),
            List.of(new DetalleEsperaPrioridadDto(PrioridadDto.PREFERENTE, 9, 7, 3, 1)),
            List.of(new DetalleCancelacionTipoPruebaDto("ECO", 4)));
    private static final InformeOperativoDto VACIO = informe(List.of(), List.of(), List.of());
    private static final InformeOperativoDto MIXTO =
            new InformeOperativoDto(B.ocupacion(), B.tiemposEspera(), VACIO.cancelaciones());
    private static final List<List<List<Object>>> SIN_FILAS = List.of(List.of(), List.of(), List.of());
    private static final List<List<List<Object>>> FILAS_A = List.of(
            List.of(List.of("MED-001", 5L, 0L, 1L)),
            List.of(List.of(PrioridadDto.ORDINARIO, 2L, 2L, 1L, 0L)),
            List.of(List.of("TAC", 0L)));
    private static final List<List<List<Object>>> FILAS_B = List.of(
            List.of(List.of("MED-002", 2L, 1L, 0L)),
            List.of(List.of(PrioridadDto.PREFERENTE, 9L, 7L, 3L, 1L)),
            List.of(List.of("ECO", 4L)));
    private static final Estado LIMPIO = sinFilas(" ", false);
    private static final Estado CARGANDO = sinFilas(CARGA, false);

    @Test
    @DisplayName("CPC23 — disponibilidad administrativa")
    void disponibleConFachadaDeLaSesionAdministrativa() throws Exception {
        try (var entorno = preparar()) {
            var sesion = entorno.sesion;

            var disponible = edt(entorno.controlador::disponible);

            assertTrue(disponible);
            assertSame(sesion, entorno.resoluciones.getFirst());
            assertEquals(1, entorno.resoluciones.size());
            entorno.inicial.comprobarLlamadas(0);
        }
    }

    @Test
    @DisplayName("CPC24 — sesión ausente")
    void rechazaEntradaSinSesion() throws Exception {
        try (var entorno = preparar()) {
            edt(() -> { entorno.sesion = null; });

            comprobarEntradaIndisponible(entorno);

            assertTrue(entorno.resoluciones.isEmpty());
        }
    }

    @ParameterizedTest(name = "CPC25 — rol {0}")
    @EnumSource(value = Rol.class, names = "ADMINISTRATIVO", mode = EnumSource.Mode.EXCLUDE)
    void rechazaEntradaDeOtroRol(Rol rol) throws Exception {
        try (var entorno = preparar()) {
            edt(() -> { entorno.sesion = new SesionUsuario(rol); });

            comprobarEntradaIndisponible(entorno);

            assertTrue(entorno.resoluciones.isEmpty());
        }
    }

    @Test
    @DisplayName("CPC26 — fachada ausente")
    void rechazaEntradaSinFachadaVinculada() throws Exception {
        try (var entorno = preparar()) {
            edt(() -> {
                entorno.vista.mostrarInforme(A);
                entorno.fachada = null;
            });

            comprobarEntradaIndisponible(entorno);

            assertFalse(entorno.resoluciones.isEmpty());
            entorno.resoluciones.forEach(sesion -> assertSame(entorno.sesion, sesion));
        }
    }

    @ParameterizedTest(name = "CPC27 — pérdida de {0}")
    @EnumSource(Perdida.class)
    void revalidaAccesoAntesDeActualizar(Perdida perdida) throws Exception {
        try (var entorno = preparar()) {
            entorno.completarEntrada(A);
            edt(() -> {
                switch (perdida) {
                    case SESION -> entorno.sesion = null;
                    case FACHADA -> entorno.fachada = null;
                }
            });

            edt(() -> entorno.actualizar.doClick(0));

            assertEquals(LIMPIO, entorno.estado());
            entorno.inicial.comprobarLlamadas(1);
        }
    }

    @Test
    @DisplayName("CPC28 — consulta fuera del EDT y presentación en el EDT")
    void consultaFueraDelEdtYActualizaLaVistaEnElEdt() throws Exception {
        try (var entorno = preparar()) {
            var respuesta = entorno.inicial.preparar(() -> A);

            var trabajo = entorno.lanzar(entorno.controlador::activar, respuesta);
            var hiloResponde = edt(SwingUtilities::isEventDispatchThread);

            assertTrue(hiloResponde);
            assertEquals(CARGANDO, entorno.estado());
            assertEquals(1, respuesta.finFisico.getCount());
            entorno.inicial.comprobarLlamadas(1);
            entorno.completar(respuesta, trabajo);
            assertEquals(resultado(FILAS_A), entorno.estado());
            assertTrue(entorno.cambios.get() > 0);
            assertFalse(entorno.cambioFueraDelEdt.get());
        }
    }

    @Test
    @DisplayName("CPC29 — una sola consulta pendiente")
    void impideConsultasSimultaneasEnLaMismaActivacion() throws Exception {
        try (var entorno = preparar()) {
            var respuesta = entorno.inicial.preparar(() -> A);
            var trabajo = entorno.lanzar(entorno.controlador::activar, respuesta);

            edt(() -> {
                entorno.actualizar.doClick(0);
                entorno.actualizar.doClick(0);
                entorno.emitirEventoActualizar();
                entorno.controlador.activar();
                assertSame(trabajo.worker(), campo(entorno.controlador, "enCurso"));
            });

            assertEquals(CARGANDO, entorno.estado());
            entorno.completar(respuesta, trabajo);
            entorno.inicial.comprobarLlamadas(1);
            assertEquals(resultado(FILAS_A), entorno.estado());
        }
    }

    @ParameterizedTest(name = "{0} — {1}, {2}, {3}")
    @CsvSource({"CPC30, ENTRADA, FILAS, VIGENTE", "CPC31, ENTRADA, VACIO, DESACTIVADO",
            "CPC32, ENTRADA, DENEGADO, VIGENTE", "CPC33, ENTRADA, TECNICO, DESACTIVADO",
            "CPC34, ACTUALIZAR, FILAS, DESACTIVADO", "CPC35, ACTUALIZAR, VACIO, VIGENTE",
            "CPC36, ACTUALIZAR, DENEGADO, DESACTIVADO", "CPC37, ACTUALIZAR, TECNICO, VIGENTE"})
    void presentaSoloDesenlacesVigentes(String caso, Disparador disparador, Desenlace desenlace, Vigencia vigencia)
            throws Exception {
        try (var entorno = preparar()) {
            boolean refresco = disparador == Disparador.ACTUALIZAR;
            if (refresco) {
                entorno.completarEntrada(A);
            }
            var respuesta = entorno.inicial.preparar(() -> desenlace.responder(refresco ? B : A));
            Runnable accion = refresco ? () -> entorno.actualizar.doClick(0) : entorno.controlador::activar;

            var trabajo = entorno.lanzar(accion, respuesta);
            assertEquals(CARGANDO, entorno.estado(), caso);
            boolean desactivado = vigencia == Vigencia.DESACTIVADO;
            if (desactivado) {
                edt(entorno.controlador::desactivar);
                assertEquals(LIMPIO, entorno.estado());
                assertTrue(trabajo.worker().isCancelled());
                assertEquals(1, respuesta.finFisico.getCount());
            }
            int cambiosPrevios = entorno.cambios.get();
            entorno.completar(respuesta, trabajo);

            var esperado = desactivado ? LIMPIO : desenlace.estado(refresco ? FILAS_B : FILAS_A);
            assertEquals(esperado, entorno.estado(), caso);
            assertEquals(ENCABEZADOS, entorno.encabezados(), caso);
            if (desactivado) {
                assertEquals(cambiosPrevios, entorno.cambios.get(), caso);
            }
            entorno.inicial.comprobarLlamadas(refresco ? 2 : 1);
        }
    }

    @Test
    @DisplayName("CPC38 — refresco con vacío parcial")
    void actualizarSustituyeElInformeYPresentaElVacioParcial() throws Exception {
        try (var entorno = preparar()) {
            entorno.completarEntrada(A);
            var respuesta = entorno.inicial.preparar(() -> MIXTO);

            var trabajo = entorno.lanzar(() -> entorno.actualizar.doClick(0), respuesta);
            entorno.completar(respuesta, trabajo);

            assertEquals(resultado(List.of(FILAS_B.get(0), FILAS_B.get(1), List.of())), entorno.estado());
            entorno.inicial.comprobarLlamadas(2);
        }
    }

    @Test
    @DisplayName("CPC39 — reintento tras error técnico")
    void permiteReintentarTrasErrorTecnico() throws Exception {
        try (var entorno = preparar()) {
            var fallo = entorno.inicial.preparar(() -> Desenlace.TECNICO.responder(A));
            entorno.completar(fallo, entorno.lanzar(entorno.controlador::activar, fallo));
            assertEquals(sinFilas(ERROR, true), entorno.estado());
            var respuesta = entorno.inicial.preparar(() -> B);

            var trabajo = entorno.lanzar(() -> entorno.actualizar.doClick(0), respuesta);
            assertEquals(CARGANDO, entorno.estado());
            entorno.completar(respuesta, trabajo);

            assertEquals(resultado(FILAS_B), entorno.estado());
            entorno.inicial.comprobarLlamadas(2);
        }
    }

    @Test
    @DisplayName("CPC40 — refresco bloqueado tras denegación")
    void bloqueaActualizarTrasDenegacionEnLaMismaActivacion() throws Exception {
        try (var entorno = preparar()) {
            var fallo = entorno.inicial.preparar(() -> Desenlace.DENEGADO.responder(A));
            entorno.completar(fallo, entorno.lanzar(entorno.controlador::activar, fallo));

            edt(() -> {
                entorno.actualizar.doClick(0);
                entorno.emitirEventoActualizar();
            });

            assertEquals(sinFilas(DENEGADO, false), entorno.estado());
            entorno.inicial.comprobarLlamadas(1);

            entorno.completarEntrada(B);
            assertEquals(resultado(FILAS_B), entorno.estado());
            entorno.inicial.comprobarLlamadas(2);
        }
    }

    @Test
    @DisplayName("CPC41 — volver durante la consulta")
    void volverDelegaLaSalidaYDescartaLaRespuestaPendiente() throws Exception {
        try (var entorno = preparar()) {
            var sesion = entorno.sesion;
            var respuesta = entorno.inicial.preparar(() -> A);
            var trabajo = entorno.lanzar(entorno.controlador::activar, respuesta);

            edt(() -> entorno.volver.doClick(0));
            assertEquals(LIMPIO, entorno.estado());
            assertTrue(trabajo.worker().isCancelled());
            entorno.completar(respuesta, trabajo);

            assertEquals(1, entorno.vueltas);
            assertEquals(0, entorno.cierres);
            assertSame(sesion, entorno.sesion);
            assertEquals(LIMPIO, entorno.estado());
            entorno.inicial.comprobarLlamadas(1);
        }
    }

    @Test
    @DisplayName("CPC42 — cerrar sesión durante la consulta")
    void cerrarSesionDelegaEnCu00YDescartaLaRespuestaPendiente() throws Exception {
        try (var entorno = preparar()) {
            var respuesta = entorno.inicial.preparar(() -> A);
            var trabajo = entorno.lanzar(entorno.controlador::activar, respuesta);

            edt(() -> entorno.cerrar.doClick(0));
            assertEquals(LIMPIO, entorno.estado());
            assertTrue(trabajo.worker().isCancelled());
            entorno.completar(respuesta, trabajo);

            assertEquals(0, entorno.vueltas);
            assertEquals(1, entorno.cierres);
            assertFalse(edt(entorno.controlador::disponible));
            assertEquals(LIMPIO, entorno.estado());
            entorno.inicial.comprobarLlamadas(1);
        }
    }

    @ParameterizedTest(name = "CPC43 — termina primero {0}")
    @EnumSource(Orden.class)
    void reentradaDescartaLaActivacionAnteriorEnAmbosOrdenes(Orden orden) throws Exception {
        try (var entorno = preparar()) {
            var respuestaA = entorno.inicial.preparar(() -> A);
            var trabajoA = entorno.lanzar(entorno.controlador::activar, respuestaA);
            var respuestaB = entorno.inicial.preparar(() -> B);

            edt(entorno.controlador::desactivar);
            assertEquals(LIMPIO, entorno.estado());
            assertTrue(trabajoA.worker().isCancelled());
            var trabajoB = entorno.lanzar(entorno.controlador::activar, respuestaB);
            assertNotSame(trabajoA.worker(), trabajoB.worker());
            if (orden == Orden.A) {
                entorno.completar(respuestaA, trabajoA);
                assertEquals(CARGANDO, entorno.estado());
                entorno.completar(respuestaB, trabajoB);
            } else {
                entorno.completar(respuestaB, trabajoB);
                assertEquals(resultado(FILAS_B), entorno.estado());
                entorno.completar(respuestaA, trabajoA);
            }

            assertEquals(resultado(FILAS_B), entorno.estado());
            entorno.inicial.comprobarLlamadas(2);
        }
    }

    @ParameterizedTest(name = "CPC44 — sesión {0}")
    @EnumSource(CambioSesion.class)
    void descartaLaRespuestaAlCambiarOPerderLaSesion(CambioSesion cambio) throws Exception {
        try (var entorno = preparar()) {
            var sesionAnterior = entorno.sesion;
            var respuesta = entorno.inicial.preparar(() -> A);
            var trabajo = entorno.lanzar(entorno.controlador::activar, respuesta);
            var nuevaSesion = cambio == CambioSesion.SUSTITUIDA ? new SesionUsuario(Rol.ADMINISTRATIVO) : null;

            // Conservar la fachada hasta que llegue A aísla la comprobación de identidad de sesión.
            edt(() -> { entorno.sesion = nuevaSesion; });
            if (nuevaSesion != null) {
                assertEquals(sesionAnterior, nuevaSesion);
                assertNotSame(sesionAnterior, nuevaSesion);
            }
            entorno.completar(respuesta, trabajo);

            assertEquals(LIMPIO, entorno.estado());
            if (nuevaSesion != null) {
                var sustituta = entorno.cambiarFachada();
                entorno.completarEntrada(B);
                assertSame(nuevaSesion, entorno.resoluciones.getLast());
                assertEquals(resultado(FILAS_B), entorno.estado());
                sustituta.comprobarLlamadas(1);
            }
            entorno.inicial.comprobarLlamadas(1);
        }
    }

    @Test
    @DisplayName("CPC45 — cambio de fachada con la misma sesión")
    void descartaLaRespuestaAlSustituirLaFachada() throws Exception {
        try (var entorno = preparar()) {
            var sesion = entorno.sesion;
            var respuesta = entorno.inicial.preparar(() -> A);
            var trabajo = entorno.lanzar(entorno.controlador::activar, respuesta);

            var sustituta = entorno.cambiarFachada();
            entorno.completar(respuesta, trabajo);
            assertEquals(LIMPIO, entorno.estado());
            entorno.completarEntrada(B);

            assertSame(sesion, entorno.resoluciones.getLast());
            assertEquals(resultado(FILAS_B), entorno.estado());
            entorno.inicial.comprobarLlamadas(1);
            sustituta.comprobarLlamadas(1);
        }
    }

    private static void comprobarEntradaIndisponible(Entorno entorno) throws Exception {
        assertFalse(edt(entorno.controlador::disponible));
        edt(entorno.controlador::activar);
        assertEquals(LIMPIO, entorno.estado());
        assertFalse(entorno.entroEnCarga.get());
        entorno.inicial.comprobarLlamadas(0);
    }

    private static InformeOperativoDto informe(List<DetalleOcupacionMedicoDto> ocupacion,
            List<DetalleEsperaPrioridadDto> espera, List<DetalleCancelacionTipoPruebaDto> cancelaciones) {
        return new InformeOperativoDto(new ResumenOcupacionAgendaDto(ocupacion), new ResumenTiemposEsperaDto(espera),
                new ResumenCancelacionesDto(cancelaciones));
    }

    private static Estado sinFilas(String mensaje, boolean actualizar) {
        return new Estado(SIN_FILAS, List.of(false, false, false), mensaje, actualizar, true, true);
    }

    private static Estado resultado(List<List<List<Object>>> filas) {
        return new Estado(filas, filas.stream().map(List::isEmpty).toList(), " ", true, true, true);
    }

    private record Estado(List<List<List<Object>>> filas, List<Boolean> avisos, String mensaje,
            boolean actualizar, boolean volver, boolean cerrar) { }

    private enum Perdida { SESION, FACHADA }
    private enum Disparador { ENTRADA, ACTUALIZAR }
    private enum Vigencia { VIGENTE, DESACTIVADO }
    private enum Orden { A, B }
    private enum CambioSesion { SUSTITUIDA, RETIRADA }

    private enum Desenlace {
        FILAS, VACIO, DENEGADO, TECNICO;

        InformeOperativoDto responder(InformeOperativoDto lleno) {
            return switch (this) {
                case FILAS -> lleno;
                case VACIO -> ControladorInformesOperativosTest.VACIO;
                case DENEGADO -> throw new SecurityException(DETALLE_INTERNO);
                case TECNICO -> throw new IllegalStateException(DETALLE_INTERNO);
            };
        }

        Estado estado(List<List<List<Object>>> filas) {
            return switch (this) {
                case FILAS -> resultado(filas);
                case VACIO -> resultado(SIN_FILAS);
                case DENEGADO -> sinFilas(ControladorInformesOperativosTest.DENEGADO, false);
                case TECNICO -> sinFilas(ERROR, true);
            };
        }
    }

    private record Invocacion(FiltroInformeOperativoDto filtro, boolean enEdt) { }

    private static final class Fachada implements GestionInformesOperativos {
        private final Queue<Respuesta> pendientes = new ConcurrentLinkedQueue<>();
        private final Queue<Invocacion> llamadas = new ConcurrentLinkedQueue<>();
        private final List<Respuesta> preparadas = new ArrayList<>();

        Respuesta preparar(Supplier<InformeOperativoDto> resultado) {
            var respuesta = new Respuesta(resultado);
            preparadas.add(respuesta);
            pendientes.add(respuesta);
            return respuesta;
        }

        @Override
        public InformeOperativoDto generarInforme(FiltroInformeOperativoDto filtro) {
            llamadas.add(new Invocacion(filtro, SwingUtilities.isEventDispatchThread()));
            var respuesta = pendientes.poll();
            assertNotNull(respuesta, "Consulta inesperada");
            return respuesta.resolver();
        }

        void comprobarLlamadas(int total) {
            var esperada = new Invocacion(new FiltroInformeOperativoDto(), false);
            assertEquals(Collections.nCopies(total, esperada), List.copyOf(llamadas));
        }
    }

    private static final class Respuesta {
        private final Supplier<InformeOperativoDto> resultado;
        private final CountDownLatch inicio = new CountDownLatch(1);
        private final CountDownLatch liberar = new CountDownLatch(1);
        private final CountDownLatch finFisico = new CountDownLatch(1);

        Respuesta(Supplier<InformeOperativoDto> resultado) {
            this.resultado = resultado;
        }

        InformeOperativoDto resolver() {
            inicio.countDown();
            try {
                long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                while (true) {
                    try {
                        assertTrue(liberar.await(limite - System.nanoTime(), TimeUnit.NANOSECONDS),
                                "El test no liberó la consulta");
                        return resultado.get();
                    } catch (InterruptedException cancelada) {
                        // El contrato simula una operación que sigue en curso tras la cancelación local.
                    }
                }
            } finally {
                finFisico.countDown();
            }
        }
    }

    private record Trabajo(SwingWorker<?, ?> worker, CountDownLatch terminadoEnEdt) { }

    private static Entorno preparar() throws Exception {
        return edt(Entorno::new);
    }

    private static final class Entorno implements AutoCloseable {
        private final VistaInformesOperativos vista = new VistaInformesOperativos();
        private final Fachada inicial = new Fachada();
        private final List<Fachada> fachadas = new ArrayList<>(List.of(inicial));
        private final List<SesionUsuario> resoluciones = new ArrayList<>();
        private final List<JTable> tablas = componentes(vista, JTable.class);
        private final JButton actualizar = boton(vista, "Actualizar");
        private final JButton volver = boton(vista, "Volver");
        private final JButton cerrar = boton(vista, "Cerrar sesión");
        private final JLabel mensaje = componentes(vista, JLabel.class).stream()
                .filter(etiqueta -> "Estado de los informes operativos"
                        .equals(etiqueta.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow();
        private final AtomicBoolean cambioFueraDelEdt = new AtomicBoolean();
        private final AtomicBoolean entroEnCarga = new AtomicBoolean();
        private final AtomicInteger cambios = new AtomicInteger();
        private SesionUsuario sesion = new SesionUsuario(Rol.ADMINISTRATIVO);
        private Fachada fachada = inicial;
        private int vueltas;
        private int cierres;
        private final ControladorInformesOperativos controlador = new ControladorInformesOperativos(vista,
                () -> Optional.ofNullable(sesion),
                usuario -> {
                    resoluciones.add(usuario);
                    return Optional.ofNullable(fachada);
                }, () -> vueltas++, () -> {
                    cierres++;
                    sesion = null;
                });

        Entorno() {
            tablas.forEach(tabla -> tabla.getModel().addTableModelListener(evento -> registrarCambio()));
            actualizar.addPropertyChangeListener("enabled", evento -> registrarCambio());
            mensaje.addPropertyChangeListener("text", evento -> {
                registrarCambio();
                if (CARGA.equals(evento.getNewValue())) {
                    entroEnCarga.set(true);
                }
            });
        }

        private void registrarCambio() {
            cambios.incrementAndGet();
            if (!SwingUtilities.isEventDispatchThread()) {
                cambioFueraDelEdt.set(true);
            }
        }

        Fachada cambiarFachada() throws Exception {
            return edt(() -> {
                fachada = new Fachada();
                fachadas.add(fachada);
                return fachada;
            });
        }

        Trabajo lanzar(Runnable accion, Respuesta respuesta) throws Exception {
            var trabajo = edt(() -> {
                accion.run();
                // Solo se observa DONE para sincronizar, incluso cuando una respuesta descartada no cambia la vista.
                var worker = (SwingWorker<?, ?>) campo(controlador, "enCurso");
                assertNotNull(worker);
                var terminado = new CountDownLatch(1);
                worker.addPropertyChangeListener(evento -> {
                    if ("state".equals(evento.getPropertyName()) && evento.getNewValue() == SwingWorker.StateValue.DONE) {
                        terminado.countDown();
                    }
                });
                return new Trabajo(worker, terminado);
            });
            esperar(respuesta.inicio);
            return trabajo;
        }

        void completar(Respuesta respuesta, Trabajo trabajo) throws Exception {
            respuesta.liberar.countDown();
            esperar(respuesta.finFisico);
            esperar(trabajo.terminadoEnEdt());
        }

        void completarEntrada(InformeOperativoDto informe) throws Exception {
            var respuesta = edt(() -> fachada.preparar(() -> informe));
            completar(respuesta, lanzar(controlador::activar, respuesta));
        }

        void emitirEventoActualizar() {
            var evento = new ActionEvent(actualizar, ActionEvent.ACTION_PERFORMED, actualizar.getActionCommand());
            for (var listener : actualizar.getActionListeners()) {
                listener.actionPerformed(evento);
            }
        }

        Estado estado() throws Exception {
            return edt(() -> {
                var filas = tablas.stream().map(tabla -> IntStream.range(0, tabla.getRowCount())
                        .mapToObj(fila -> IntStream.range(0, tabla.getColumnCount())
                                .mapToObj(columna -> tabla.getValueAt(fila, columna)).toList()).toList()).toList();
                var visibles = componentes(vista, JLabel.class).stream()
                        .filter(JLabel::isVisible).map(JLabel::getText).toList();
                return new Estado(filas, AVISOS.stream().map(visibles::contains).toList(), mensaje.getText(),
                        actualizar.isEnabled(), volver.isEnabled(), cerrar.isEnabled());
            });
        }

        List<List<String>> encabezados() throws Exception {
            return edt(() -> tablas.stream().map(tabla -> IntStream.range(0, tabla.getColumnCount())
                    .mapToObj(tabla::getColumnName).toList()).toList());
        }

        @Override
        public void close() throws Exception {
            try {
                edt(controlador::desactivar);
            } finally {
                fachadas.forEach(fachada -> fachada.preparadas.forEach(respuesta -> respuesta.liberar.countDown()));
            }
            assertFalse(cambioFueraDelEdt.get(), "La vista cambió fuera del EDT");
        }
    }
}
