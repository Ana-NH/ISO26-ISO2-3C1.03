package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.componentes;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.evento;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.hasta;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Consumer;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasMedico;
import es.uclm.esi.iso2.contratos.DetalleTiempoEsperaMedicoDto;
import es.uclm.esi.iso2.contratos.DetalleUsoRecursoMedicoDto;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ControladorEstadisticasMedicoTest {

    private static final ModalidadPruebaDto MODALIDAD = ModalidadPruebaDto.values()[0];
    private static final PrioridadDto PRIORIDAD = PrioridadDto.values()[0];
    private static final EstadisticasSolicitudesMedicoDto RESULTADO =
            new EstadisticasSolicitudesMedicoDto(
                    "MED-11", 10, 7, 5, 3, 2, 1.25, 2.75,
                    List.of(new DetalleTiempoEsperaMedicoDto(PRIORIDAD, 10, 7, 5, 1.25, 2.75, 8)),
                    List.of(new DetalleUsoRecursoMedicoDto(MODALIDAD, "Sala Norte", 8, 5, 120, 42.5)),
                    5, 4, 80.0);

    @Test
    @DisplayName("CP-CO-01 · activa una sesión médica y carga estadísticas")
    void activaMedicoYConsultaInicial() throws Exception {
        Fixture fixture = new Fixture();
        fixture.activar();
        fixture.esperarTrabajo(0);

        assertAll(
                () -> assertEquals(1, fixture.filtros.size()),
                () -> assertNull(fixture.filtros.getFirst().idMedico()),
                () -> assertNull(fixture.filtros.getFirst().fechaDesde()),
                () -> assertNull(fixture.filtros.getFirst().fechaHasta()),
                () -> assertFalse(fixture.consultaEnEdt.get()),
                () -> assertEquals("10", fixture.etiqueta("valorTotalSolicitudes")),
                () -> assertEquals("Estadísticas actualizadas correctamente.",
                        fixture.etiqueta("etiquetaEstado")));
    }

    @Test
    @DisplayName("CP-CO-02 · rechaza sesión ausente, rol no médico o contrato no vinculado")
    void rechazaAccesosNoAutorizados() throws Exception {
        Fixture fixture = new Fixture();
        fixture.sesion.set(null);
        fixture.activar();
        assertSinTrabajoYDenegado(fixture);

        fixture.sesion.set(new SesionUsuario(Rol.PACIENTE));
        fixture.activar();
        assertSinTrabajoYDenegado(fixture);

        fixture.sesion.set(new SesionUsuario(Rol.MEDICO));
        fixture.contratoDisponible.set(false);
        fixture.activar();
        assertSinTrabajoYDenegado(fixture);

        assertTrue(fixture.filtros.isEmpty());
    }

    @Test
    @DisplayName("CP-CO-03 · envía filtros válidos y deja el identificador médico sin asignar")
    void enviaFiltrosValidos() throws Exception {
        Fixture fixture = new Fixture();
        fixture.activar();
        fixture.esperarTrabajo(0);

        enEdt(() -> {
            componente(fixture.vista, javax.swing.JTextField.class, "campoFechaDesde").setText("2026-03-31");
            componente(fixture.vista, javax.swing.JTextField.class, "campoFechaHasta").setText("2026-03-31");
            componente(fixture.vista, javax.swing.JComboBox.class, "selectorModalidad")
                    .setSelectedItem(MODALIDAD.name());
            componente(fixture.vista, javax.swing.JComboBox.class, "selectorPrioridad")
                    .setSelectedItem(PRIORIDAD.name());
            fixture.vista.pulsarConsultar();
        });
        fixture.esperarTrabajo(1);

        FiltroEstadisticasMedicoDto filtro = fixture.filtros.getLast();
        assertAll(
                () -> assertNull(filtro.idMedico()),
                () -> assertEquals(LocalDate.of(2026, 3, 31), filtro.fechaDesde()),
                () -> assertEquals(LocalDate.of(2026, 3, 31), filtro.fechaHasta()),
                () -> assertEquals(MODALIDAD, filtro.modalidad()),
                () -> assertEquals(PRIORIDAD, filtro.prioridad()),
                () -> assertEquals(2, fixture.filtros.size()));
    }

    @Test
    @DisplayName("CP-CO-04 · valida sintaxis y orden de fechas antes de consultar")
    void validaFechasSinLlamarAlContrato() throws Exception {
        Fixture fixture = new Fixture();
        fixture.activar();
        fixture.esperarTrabajo(0);

        enEdt(() -> {
            componente(fixture.vista, javax.swing.JTextField.class, "campoFechaDesde").setText("31/03/2026");
            fixture.vista.pulsarConsultar();
        });
        assertTrue(fixture.etiqueta("etiquetaEstado").contains("AAAA-MM-DD"));
        assertEquals(1, fixture.filtros.size());

        enEdt(() -> {
            componente(fixture.vista, javax.swing.JTextField.class, "campoFechaDesde").setText("2026-02-30");
            fixture.vista.pulsarConsultar();
        });
        assertTrue(fixture.etiqueta("etiquetaEstado").contains("AAAA-MM-DD"));
        assertEquals(1, fixture.filtros.size());

        enEdt(() -> {
            componente(fixture.vista, javax.swing.JTextField.class, "campoFechaDesde").setText("2026-04-01");
            componente(fixture.vista, javax.swing.JTextField.class, "campoFechaHasta").setText("2026-03-31");
            fixture.vista.pulsarConsultar();
        });
        assertTrue(fixture.etiqueta("etiquetaEstado").contains("no puede ser posterior"));
        assertEquals(1, fixture.filtros.size());
    }

    @Test
    @DisplayName("CP-CO-05 · bloquea consultas simultáneas")
    void bloqueaConsultaConcurrente() throws Exception {
        Fixture fixture = new Fixture();
        CountDownLatch consultaIniciada = new CountDownLatch(1);
        CountDownLatch liberarConsulta = new CountDownLatch(1);
        fixture.respuesta.set(filtro -> {
            consultaIniciada.countDown();
            esperar(liberarConsulta);
            return RESULTADO;
        });

        fixture.activar();
        assertTrue(consultaIniciada.await(5, TimeUnit.SECONDS), "No comenzó la consulta inicial");
        AtomicBoolean ocupado = new AtomicBoolean();
        enEdt(() -> {
            ocupado.set(fixture.controlador.estaOcupado());
            evento(componente(fixture.vista, javax.swing.JButton.class, "botonConsultar"));
            evento(componente(fixture.vista, javax.swing.JButton.class, "botonLimpiar"));
        });
        assertTrue(ocupado.get());
        assertEquals(1, fixture.trabajadores.size());
        assertEquals(1, fixture.filtros.size());

        liberarConsulta.countDown();
        fixture.esperarTrabajo(0);
        assertFalse(fixture.estaOcupado());
    }

    @Test
    @DisplayName("CP-CO-06 · informa fallos y notifica el rechazo de sesión")
    void manejaFallosYNotificaAcceso() throws Exception {
        Fixture falloTecnico = new Fixture();
        falloTecnico.respuesta.set(filtro -> {
            throw new IllegalStateException("Fallo de servicio controlado.");
        });
        falloTecnico.activar();
        falloTecnico.esperarTrabajo(0);
        assertTrue(falloTecnico.etiqueta("etiquetaEstado").contains("Fallo de servicio controlado."));
        assertTrue(falloTecnico.accesosTerminados.isEmpty());

        Fixture accesoDenegado = new Fixture();
        accesoDenegado.respuesta.set(filtro -> {
            throw new SecurityException("referencia sensible");
        });
        accesoDenegado.activar();
        accesoDenegado.esperarTrabajo(0);
        assertEquals(1, accesoDenegado.accesosTerminados.size());
        assertSame(accesoDenegado.sesion.get(), accesoDenegado.accesosTerminados.getFirst().sesion());
        assertFalse(accesoDenegado.accesosTerminados.getFirst().operacionCompletada());
        assertFalse(accesoDenegado.etiqueta("etiquetaEstado").contains("referencia sensible"));
    }

    @ParameterizedTest(name = "CP-CO-07 · descarta respuesta tardía al invalidar por {0}")
    @ValueSource(strings = {"desactivación", "cambio de sesión", "contrato desvinculado"})
    void descartaRespuestaTardia(String motivo) throws Exception {
        Fixture fixture = new Fixture();
        CountDownLatch consultaIniciada = new CountDownLatch(1);
        CountDownLatch liberarConsulta = new CountDownLatch(1);
        fixture.respuesta.set(filtro -> {
            consultaIniciada.countDown();
            esperar(liberarConsulta);
            return RESULTADO;
        });

        fixture.activar();
        assertTrue(consultaIniciada.await(5, TimeUnit.SECONDS), "No comenzó la consulta inicial");
        if ("desactivación".equals(motivo)) {
            enEdt(fixture.controlador::desactivar);
        } else if ("cambio de sesión".equals(motivo)) {
            fixture.sesion.set(new SesionUsuario(Rol.MEDICO));
        } else {
            fixture.contratoDisponible.set(false);
        }

        liberarConsulta.countDown();
        fixture.esperarTrabajo(0);
        assertAll(
                () -> assertEquals("—", fixture.etiqueta("valorTotalSolicitudes")),
                () -> assertEquals(0, fixture.filasTabla("tablaTiemposPorPrioridad")),
                () -> assertEquals(0, fixture.filasTabla("tablaUsoRecursos")));
    }

    @Test
    @DisplayName("CP-CO-08 · protege consultas inactivas y limpia resultados vigentes")
    void protegeConsultaInactivaYLimpiaResultados() throws Exception {
        Fixture fixture = new Fixture();
        enEdt(() -> {
            evento(componente(fixture.vista, javax.swing.JButton.class, "botonConsultar"));
            evento(componente(fixture.vista, javax.swing.JButton.class, "botonLimpiar"));
        });
        assertTrue(fixture.etiqueta("etiquetaEstado").contains("sesión activa de médico"));
        assertTrue(fixture.trabajadores.isEmpty());

        fixture.activar();
        fixture.esperarTrabajo(0);
        enEdt(() -> fixture.vista.pulsarLimpiar());
        assertAll(
                () -> assertEquals("Filtros y resultados limpiados.",
                        fixture.etiqueta("etiquetaEstado")),
                () -> assertEquals("—", fixture.etiqueta("valorTotalSolicitudes")),
                () -> assertEquals(0, fixture.filasTabla("tablaTiemposPorPrioridad")));

        enEdt(fixture.controlador::desactivar);
        enEdt(() -> evento(componente(fixture.vista, javax.swing.JButton.class, "botonLimpiar")));
        assertTrue(fixture.etiqueta("etiquetaEstado").contains("sesión activa de médico"));
    }

    @Test
    @DisplayName("CP-CO-09 · trata lanzamientos fallidos, cancelación y resultados nulos")
    void trataFalloLanzamientoCancelacionYResultadoNulo() throws Exception {
        Fixture falloLanzamiento = new Fixture(trabajador -> {
            throw new java.util.concurrent.RejectedExecutionException("rechazado");
        });
        falloLanzamiento.activar();
        assertFalse(falloLanzamiento.estaOcupado());
        assertEquals("No se pudo iniciar la consulta de estadísticas.",
                falloLanzamiento.etiqueta("etiquetaEstado"));

        Fixture resultadoNulo = new Fixture();
        resultadoNulo.respuesta.set(filtro -> null);
        resultadoNulo.activar();
        resultadoNulo.esperarTrabajo(0);
        assertEquals("No se pudieron consultar las estadísticas. Inténtelo de nuevo.",
                resultadoNulo.etiqueta("etiquetaEstado"));

        Fixture cancelacion = new Fixture();
        CountDownLatch consultaIniciada = new CountDownLatch(1);
        CountDownLatch liberarConsulta = new CountDownLatch(1);
        cancelacion.respuesta.set(filtro -> {
            consultaIniciada.countDown();
            try {
                liberarConsulta.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException excepcion) {
                Thread.currentThread().interrupt();
            }
            return RESULTADO;
        });
        cancelacion.activar();
        assertTrue(consultaIniciada.await(5, TimeUnit.SECONDS), "No comenzó la consulta cancelable");
        cancelacion.trabajadores.getFirst().cancel(true);
        liberarConsulta.countDown();
        hasta(() -> "La consulta de estadísticas fue cancelada."
                .equals(cancelacion.etiquetaEnEdt("etiquetaEstado")));
        assertFalse(cancelacion.estaOcupado());
        assertEquals("La consulta de estadísticas fue cancelada.",
                cancelacion.etiqueta("etiquetaEstado"));
    }

    @ParameterizedTest(name = "CP-CO-09 · usa el mensaje genérico ante {0}")
    @ValueSource(strings = {"excepción genérica", "mensaje nulo", "mensaje vacío"})
    void usaMensajeGenericoParaExcepcionesSinMensajeUtil(String variante) throws Exception {
        Fixture fixture = new Fixture();
        fixture.respuesta.set(filtro -> provocarExcepcion(variante));

        fixture.activar();
        fixture.esperarTrabajo(0);
        assertEquals("No se pudieron consultar las estadísticas. Inténtelo de nuevo.",
                fixture.etiqueta("etiquetaEstado"));
    }

    private static EstadisticasSolicitudesMedicoDto provocarExcepcion(String variante) {
        switch (variante) {
            case "excepción genérica" -> throw new RuntimeException("fallo interno");
            case "mensaje nulo" -> throw new IllegalStateException();
            case "mensaje vacío" -> throw new IllegalArgumentException(" ");
            default -> throw new AssertionError(variante);
        }
    }

    @Test
    @DisplayName("CP-CO-10 · descarta el resultado si cambia la sesión al validar su aplicación")
    void descartaResultadoSiCambiaSesionTrasLaConsulta() throws Exception {
        Fixture fixture = new Fixture();
        fixture.invalidarSesionEnValidacion.set(4);
        fixture.activar();
        fixture.esperarTrabajo(0);

        assertAll(
                () -> assertEquals("—", fixture.etiqueta("valorTotalSolicitudes")),
                () -> assertEquals(0, fixture.filasTabla("tablaTiemposPorPrioridad")),
                () -> assertEquals(0, fixture.filasTabla("tablaUsoRecursos")));
    }

    private static void assertSinTrabajoYDenegado(Fixture fixture) throws Exception {
        assertEquals(0, fixture.trabajadores.size());
        assertTrue(fixture.etiqueta("etiquetaEstado").contains("sesión activa de médico"));
        assertEquals("—", fixture.etiqueta("valorTotalSolicitudes"));
    }

    private static void esperar(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("La consulta no se liberó dentro del plazo");
            }
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
            throw new AssertionError(excepcion);
        }
    }

    private static void enEdt(Runnable accion) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            accion.run();
        } else {
            SwingUtilities.invokeAndWait(accion);
        }
    }

    private static <T extends Component> T componente(Component raiz, Class<T> tipo, String nombre) {
        return componentes(raiz, tipo).stream()
                .filter(componente -> nombre.equals(componente.getName()))
                .findFirst()
                .orElseThrow();
    }

    private record AccesoTerminado(SesionUsuario sesion, boolean operacionCompletada) {
    }

    private static final class Fixture {
        private final AtomicReference<SesionUsuario> sesion =
                new AtomicReference<>(new SesionUsuario(Rol.MEDICO));
        private final AtomicBoolean contratoDisponible = new AtomicBoolean(true);
        private final AtomicBoolean consultaEnEdt = new AtomicBoolean();
        private final AtomicInteger validacionesContrato = new AtomicInteger();
        private final AtomicInteger invalidarSesionEnValidacion = new AtomicInteger(-1);
        private final AtomicReference<Function<FiltroEstadisticasMedicoDto,
                EstadisticasSolicitudesMedicoDto>> respuesta = new AtomicReference<>(filtro -> RESULTADO);
        private final List<FiltroEstadisticasMedicoDto> filtros = new CopyOnWriteArrayList<>();
        private final List<SwingWorker<?, ?>> trabajadores = new CopyOnWriteArrayList<>();
        private final List<CountDownLatch> completados = new CopyOnWriteArrayList<>();
        private final List<AccesoTerminado> accesosTerminados = new CopyOnWriteArrayList<>();
        private VistaEstadisticasMedico vista;
        private ControladorEstadisticasMedico controlador;

        private Fixture() throws Exception {
            this(null);
        }

        private Fixture(Consumer<SwingWorker<?, ?>> lanzadorAlternativo) throws Exception {
            enEdt(() -> {
                vista = new VistaEstadisticasMedico();
                controlador = new ControladorEstadisticasMedico(
                        vista,
                        () -> Optional.ofNullable(sesion.get()),
                        solicitada -> {
                            int numeroValidacion = validacionesContrato.incrementAndGet();
                            if (numeroValidacion == invalidarSesionEnValidacion.get()) {
                                sesion.set(new SesionUsuario(Rol.MEDICO));
                                return Optional.empty();
                            }
                            if (solicitada != sesion.get() || !contratoDisponible.get()) {
                                return Optional.empty();
                            }
                            return Optional.of(filtro -> {
                                filtros.add(filtro);
                                consultaEnEdt.set(SwingUtilities.isEventDispatchThread());
                                return respuesta.get().apply(filtro);
                            });
                        },
                        (usuario, completada) -> accesosTerminados.add(
                                new AccesoTerminado(usuario, completada)),
                        trabajador -> {
                            trabajadores.add(trabajador);
                            CountDownLatch completado = new CountDownLatch(1);
                            trabajador.addPropertyChangeListener(evento -> {
                                if ("state".equals(evento.getPropertyName())
                                        && evento.getNewValue() == SwingWorker.StateValue.DONE) {
                                    completado.countDown();
                                }
                            });
                            completados.add(completado);
                            if (lanzadorAlternativo != null) {
                                lanzadorAlternativo.accept(trabajador);
                                return;
                            }
                            trabajador.execute();
                        });
                controlador.iniciar();
            });
        }

        private void activar() throws Exception {
            enEdt(controlador::activar);
        }

        private void esperarTrabajo(int indice) throws Exception {
            assertTrue(completados.get(indice).await(5, TimeUnit.SECONDS),
                    "No finalizó el SwingWorker " + indice);
            enEdt(() -> {
            });
        }

        private boolean estaOcupado() throws Exception {
            AtomicBoolean ocupado = new AtomicBoolean();
            enEdt(() -> ocupado.set(controlador.estaOcupado()));
            return ocupado.get();
        }

        private String etiqueta(String nombre) throws Exception {
            AtomicReference<String> texto = new AtomicReference<>();
            enEdt(() -> texto.set(componente(vista, JLabel.class, nombre).getText()));
            return texto.get();
        }

        private String etiquetaEnEdt(String nombre) {
            return componente(vista, JLabel.class, nombre).getText();
        }

        private int filasTabla(String nombre) throws Exception {
            AtomicReference<Integer> filas = new AtomicReference<>();
            enEdt(() -> filas.set(componente(vista, javax.swing.JTable.class, nombre).getRowCount()));
            return filas.get();
        }
    }
}
