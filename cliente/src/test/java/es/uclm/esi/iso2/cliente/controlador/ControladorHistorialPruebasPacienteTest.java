package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaRealizadaDto;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorHistorialPruebasPacienteTest {

    private static final PruebaRealizadaDto PRUEBA_1 = new PruebaRealizadaDto(
            "PRU-01", "12345678A", ModalidadPruebaDto.TAC,
            "TAC craneal", LocalDateTime.of(2026, 11, 10, 10, 30), true);
    private static final PruebaRealizadaDto PRUEBA_2 = new PruebaRealizadaDto(
            "PRU-02", "12345678A", ModalidadPruebaDto.RADIOGRAFIA,
            "Radiografía de tórax", LocalDateTime.of(2026, 11, 12, 9, 15), false);

    private static void esperarLibre(ControladorHistorialPruebasPaciente controlador) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < limite) {
            boolean[] ocupado = new boolean[1];
            SwingUtilities.invokeAndWait(() -> ocupado[0] = controlador.estaOcupado());
            if (!ocupado[0]) {
                return;
            }
            Thread.onSpinWait();
        }
        fail("El controlador no finalizó la operación en segundo plano a tiempo.");
    }

    @Test
    @DisplayName("CP-CO-01: Constructor rechaza dependencias nulas")
    void rechazarDependenciasNulas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            HistorialPruebasPaciente servicio = new ServicioStub(List.of());
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new ControladorHistorialPruebasPaciente(null, servicio, Optional::empty)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ControladorHistorialPruebasPaciente(vista, null, Optional::empty)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ControladorHistorialPruebasPaciente(vista, servicio, null)));
        });
    }

    @Test
    @DisplayName("CP-CO-02: Sin sesión o con rol distinto de PACIENTE bloquea la carga")
    void bloquearSinSesionORolIncorrecto() throws Exception {
        ServicioStub servicio = new ServicioStub(List.of(PRUEBA_1));
        AtomicReference<Optional<SesionUsuario>> sesion = new AtomicReference<>(Optional.empty());
        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            vistaRef.set(vista);
            ControladorHistorialPruebasPaciente ctrl =
                    new ControladorHistorialPruebasPaciente(vista, servicio, sesion::get);
            ctrl.activar();
            assertTrue(vista.getMensajeEstado().contains("Acceso restringido"));

            sesion.set(Optional.of(new SesionUsuario(Rol.MEDICO)));
            ctrl.activar();
            assertTrue(vista.getMensajeEstado().contains("Acceso restringido"));
        });
        assertEquals(0, servicio.invocaciones.get());
    }

    @Test
    @DisplayName("CP-CO-03 y CP-CO-04: Activar carga historial y filtrar por modalidad actualiza tabla")
    void activarYFiltrarPorModalidad() throws Exception {
        ServicioStub servicio = new ServicioStub(List.of(PRUEBA_1, PRUEBA_2));
        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();
        AtomicReference<ControladorHistorialPruebasPaciente> ctrlRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente ctrl = new ControladorHistorialPruebasPaciente(
                    vista, servicio, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));
            vistaRef.set(vista);
            ctrlRef.set(ctrl);
            ctrl.activar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, vistaRef.get().getNumeroFilasTabla());
            vistaRef.get().seleccionarModalidad(ModalidadPruebaDto.TAC);
            vistaRef.get().pulsarFiltrar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, vistaRef.get().getNumeroFilasTabla());
            vistaRef.get().seleccionarModalidad(ModalidadPruebaDto.ECOGRAFIA);
            vistaRef.get().pulsarFiltrar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, vistaRef.get().getNumeroFilasTabla());
            assertTrue(vistaRef.get().getMensajeEstado().contains("No hay pruebas"));
            vistaRef.get().seleccionarModalidad(null);
            vistaRef.get().pulsarFiltrar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> assertEquals(2, vistaRef.get().getNumeroFilasTabla()));
    }

    @Test
    @DisplayName("CP-CO-05 y CP-CO-06: Ver detalle sin selección, con detalle válido y no encontrado")
    void consultarDetalle() throws Exception {
        ServicioStub servicio = new ServicioStub(List.of(PRUEBA_1));
        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();
        AtomicReference<ControladorHistorialPruebasPaciente> ctrlRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente ctrl = new ControladorHistorialPruebasPaciente(
                    vista, servicio, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));
            vistaRef.set(vista);
            ctrlRef.set(ctrl);
            ctrl.activar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            vistaRef.get().pulsarVerDetalle();
            assertTrue(vistaRef.get().getMensajeEstado().contains("Selecciona una prueba"));

            vistaRef.get().seleccionarFila(0);
            vistaRef.get().pulsarVerDetalle();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(vistaRef.get().getTextoDetalle().contains("PRU-01"));
            servicio.devolverDetalleVacio = true;
            vistaRef.get().pulsarVerDetalle();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("", vistaRef.get().getTextoDetalle());
            assertTrue(vistaRef.get().getMensajeEstado().contains("No se encontró"));
        });
    }

    @Test
    @DisplayName("CP-CO-07: Error del servicio muestra mensaje y rehabilita controles")
    void manejarErrorServicio() throws Exception {
        ServicioStub servicio = new ServicioStub(List.of());
        servicio.error = new SecurityException("Sesión caducada");
        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();
        AtomicReference<ControladorHistorialPruebasPaciente> ctrlRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente ctrl = new ControladorHistorialPruebasPaciente(
                    vista, servicio, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));
            vistaRef.set(vista);
            ctrlRef.set(ctrl);
            ctrl.activar();
        });
        esperarLibre(ctrlRef.get());

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("Sesión caducada", vistaRef.get().getMensajeEstado());
            assertTrue(vistaRef.get().estanAccionesHabilitadas());
        });
    }

    @Test
    @DisplayName("CP-CO-08 y CP-CO-09: Bloqueo de concurrencia, limpiar y desactivar")
    void concurrenciaYDesactivar() throws Exception {
        CountDownLatch iniciado = new CountDownLatch(1);
        CountDownLatch liberar = new CountDownLatch(1);
        ServicioStub servicio = new ServicioStub(List.of(PRUEBA_1));
        servicio.alIniciar = iniciado;
        servicio.esperarParaTerminar = liberar;

        AtomicReference<VistaHistorialPruebasPaciente> vistaRef = new AtomicReference<>();
        AtomicReference<ControladorHistorialPruebasPaciente> ctrlRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            ControladorHistorialPruebasPaciente ctrl = new ControladorHistorialPruebasPaciente(
                    vista, servicio, () -> Optional.of(new SesionUsuario(Rol.PACIENTE)));
            vistaRef.set(vista);
            ctrlRef.set(ctrl);
            ctrl.activar();
        });

        assertTrue(iniciado.await(3, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(ctrlRef.get().estaOcupado());
            vistaRef.get().pulsarRefrescar(); // debe ignorarse por estar ocupado
        });
        liberar.countDown();
        esperarLibre(ctrlRef.get());

        assertEquals(1, servicio.invocaciones.get());

        SwingUtilities.invokeAndWait(() -> {
            vistaRef.get().pulsarLimpiar();
            assertEquals(0, vistaRef.get().getNumeroFilasTabla());
            ctrlRef.get().desactivar();
            assertEquals(0, vistaRef.get().getNumeroFilasTabla());
        });
    }

    private static final class ServicioStub implements HistorialPruebasPaciente {
        private final List<PruebaRealizadaDto> pruebas;
        final AtomicInteger invocaciones = new AtomicInteger();
        RuntimeException error;
        boolean devolverDetalleVacio;
        CountDownLatch alIniciar;
        CountDownLatch esperarParaTerminar;

        ServicioStub(List<PruebaRealizadaDto> pruebas) {
            this.pruebas = pruebas;
        }

        private void pausarSiAplica() {
            if (alIniciar != null) {
                alIniciar.countDown();
            }
            if (esperarParaTerminar != null) {
                try {
                    esperarParaTerminar.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (error != null) {
                throw error;
            }
        }

        @Override
        public List<PruebaRealizadaDto> consultarHistorialPruebas() {
            invocaciones.incrementAndGet();
            pausarSiAplica();
            return pruebas;
        }

        @Override
        public List<PruebaRealizadaDto> consultarHistorialPorModalidad(ModalidadPruebaDto modalidad) {
            invocaciones.incrementAndGet();
            pausarSiAplica();
            return pruebas.stream().filter(p -> p.modalidad() == modalidad).toList();
        }

        @Override
        public Optional<PruebaRealizadaDto> consultarDetallePrueba(String idPrueba) {
            invocaciones.incrementAndGet();
            pausarSiAplica();
            if (devolverDetalleVacio) {
                return Optional.empty();
            }
            return pruebas.stream().filter(p -> p.idPrueba().equals(idPrueba)).findFirst();
        }
    }
}