package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaRealizadaDto;

class VistaHistorialPruebasPacienteTest {

    @Test
    @DisplayName("CP-VI-01: Estado inicial de la vista")
    void estadoInicialVista() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            assertAll(
                    () -> assertEquals(0, vista.getNumeroFilasTabla()),
                    () -> assertTrue(vista.getModalidadSeleccionada().isEmpty()),
                    () -> assertTrue(vista.getIdPruebaSeleccionada().isEmpty()),
                    () -> assertTrue(vista.estanAccionesHabilitadas()));
        });
    }

    @Test
    @DisplayName("CP-VI-02: Mostrar pruebas, seleccionar fila y seleccionar modalidad")
    void mostrarPruebasYSeleccionar() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            PruebaRealizadaDto p1 = new PruebaRealizadaDto(
                    "PRU-01", "12345678A", ModalidadPruebaDto.TAC,
                    "TAC craneal", LocalDateTime.of(2026, 11, 10, 10, 30), true);
            PruebaRealizadaDto p2 = new PruebaRealizadaDto(
                    "PRU-02", "12345678A", ModalidadPruebaDto.ECOGRAFIA,
                    "Ecografía", null, false);

            vista.mostrarPruebas(List.of(p1, p2));
            vista.seleccionarFila(0);
            vista.seleccionarModalidad(ModalidadPruebaDto.TAC);

            assertAll(
                    () -> assertEquals(2, vista.getNumeroFilasTabla()),
                    () -> assertEquals(Optional.of("PRU-01"), vista.getIdPruebaSeleccionada()),
                    () -> assertEquals(Optional.of(ModalidadPruebaDto.TAC), vista.getModalidadSeleccionada()),
                    () -> assertThrows(NullPointerException.class, () -> vista.mostrarDetalle(null)));

            vista.seleccionarFila(-1);
            vista.seleccionarModalidad(null);
            assertAll(
                    () -> assertTrue(vista.getIdPruebaSeleccionada().isEmpty()),
                    () -> assertTrue(vista.getModalidadSeleccionada().isEmpty()));
        });
    }

    @Test
    @DisplayName("CP-VI-03: Mostrar detalle, limpiar detalle y limpiar vista")
    void mostrarYLimpiarDetalleYVista() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            PruebaRealizadaDto p1 = new PruebaRealizadaDto(
                    "PRU-01", "12345678A", ModalidadPruebaDto.TAC,
                    "TAC rodilla", LocalDateTime.of(2026, 11, 15, 12, 0), true);

            vista.mostrarPruebas(List.of(p1));
            vista.mostrarDetalle(p1);
            assertTrue(vista.getTextoDetalle().contains("PRU-01"));
            assertTrue(vista.getTextoDetalle().contains("Disponible"));

            vista.limpiarDetalle();
            assertEquals("", vista.getTextoDetalle());

            vista.mostrarMensajeExito("Correcto");
            vista.limpiarVista();
            assertAll(
                    () -> assertEquals(0, vista.getNumeroFilasTabla()),
                    () -> assertEquals(" ", vista.getMensajeEstado()));
        });
    }

    @Test
    @DisplayName("CP-VI-04: Estado de carga, mensajes y listeners de botones")
    void estadoCargaYListeners() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            VistaHistorialPruebasPaciente vista = new VistaHistorialPruebasPaciente();
            AtomicInteger llamadas = new AtomicInteger();

            vista.alRefrescar(llamadas::incrementAndGet);
            vista.alFiltrar(llamadas::incrementAndGet);
            vista.alVerDetalle(llamadas::incrementAndGet);
            vista.alLimpiar(llamadas::incrementAndGet);

            vista.pulsarRefrescar();
            vista.pulsarFiltrar();
            vista.pulsarVerDetalle();
            vista.pulsarLimpiar();
            assertEquals(4, llamadas.get());

            vista.establecerCargando(true);
            assertFalse(vista.estanAccionesHabilitadas());
            assertTrue(vista.getMensajeEstado().contains("Cargando"));

            vista.establecerCargando(false);
            vista.mostrarMensajeError("Fallo de prueba");
            assertTrue(vista.estanAccionesHabilitadas());
            assertEquals("Fallo de prueba", vista.getMensajeEstado());
        });
    }
}