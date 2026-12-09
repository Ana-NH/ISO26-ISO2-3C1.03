package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.DatosCu05Cliente.*;
import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

import javax.swing.ListSelectionModel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.contratos.*;

class VistaConsultaSeguimientoPacienteTest {

    @Test
    @DisplayName("V01 · tablas de lectura y selección restaurada por ID sin eventos")
    void seleccionPorId() throws Exception {
        enEdt(() -> {
            var vista = new VistaConsultaSeguimientoPaciente();
            var eventos = new ArrayList<Optional<String>>();
            vista.alSeleccionarPrescripcion(eventos::add);
            vista.presentarPrescripciones(List.of(P, Q), Optional.of(P.idPrescripcion()));
            vista.presentarPagina(Optional.of(pagina(1, 2, 12)), OptionalInt.of(12));
            vista.habilitarControles(true, false, true, true, true);
            assertFalse(planes(vista).isCellEditable(0, 0));
            assertFalse(ocurrencias(vista).isCellEditable(0, 0));
            assertEquals(ListSelectionModel.SINGLE_SELECTION, planes(vista).getSelectionModel().getSelectionMode());
            vista.presentarPrescripciones(List.of(Q, P), Optional.of(P.idPrescripcion()));
            assertEquals(1, planes(vista).getSelectedRow());
            assertTrue(eventos.isEmpty());
            planes(vista).setRowSelectionInterval(0, 0);
            assertEquals(List.of(Optional.of(Q.idPrescripcion())), eventos);
        });
    }

    @ParameterizedTest(name = "V02 · {2}")
    @CsvSource({"DIAS,1,Cada día", "DIAS,2,Cada 2 días", "SEMANAS,1,Cada semana", "SEMANAS,2,Cada 2 semanas",
            "MESES,1,Cada mes", "MESES,2,Cada 2 meses"})
    void periodicidad(UnidadPeriodicidadDto unidad, int intervalo, String texto) throws Exception {
        comprobarPlan(unidad, intervalo, texto);
    }

    @Test
    @DisplayName("V03 / V06 · fechas, rango real, columnas y habilitación")
    void rangoYControles() throws Exception {
        enEdt(() -> {
            var vista = new VistaConsultaSeguimientoPaciente();
            vista.presentarPrescripciones(List.of(plan("P", "RX", 350)), Optional.of("P"));
            var filas = List.of(ocurrencia(101, EstadoSolicitudSeguimientoDto.CITADA, EstadoCitaDto.PROGRAMADA, false),
                    ocurrencia(102, null, null, false), ocurrencia(103, EstadoSolicitudSeguimientoDto.REALIZADA, null, true));
            vista.presentarPagina(Optional.of(new PaginaOcurrenciasSeguimientoDto(filas, OptionalInt.of(104))),
                    OptionalInt.of(350));
            assertEquals(4, planes(vista).getColumnCount());
            assertEquals(5, ocurrencias(vista).getColumnCount());
            assertEquals("07/03/2026", planes(vista).getValueAt(0, 1));
            assertEquals("07/03/2026", ocurrencias(vista).getValueAt(0, 1));
            assertEquals("07/03/2026 09:05 · Programada", ocurrencias(vista).getValueAt(0, 3));
            assertEquals("07/03/2026 09:05", ocurrencias(vista).getValueAt(2, 4));
            assertTrue(texto(vista, "Mostradas 101–103 de 350 ocurrencias."));
            vista.habilitarControles(true, false, true, false, true);
            assertTrue(planes(vista).isEnabled());
            assertFalse(boton(vista, "Anterior").isEnabled());
            assertTrue(boton(vista, "Siguiente").isEnabled());
            assertFalse(campo(vista, "Ir a ocurrencia").isEnabled());
            assertFalse(boton(vista, "Ir").isEnabled());
            assertTrue(boton(vista, "Actualizar").isEnabled());
            assertTrue(boton(vista, VOLVER).isEnabled());
            vista.limpiar();
            assertEquals(0, planes(vista).getRowCount());
            assertEquals(0, ocurrencias(vista).getRowCount());
            assertFalse(boton(vista, "Actualizar").isEnabled());
        });
    }

    @ParameterizedTest(name = "V04 · {2}")
    @CsvSource(value = {"NULL,false,Sin solicitud disponible", "PENDIENTE_CITACION,false,Pendiente de citación",
            "CITADA,false,Citada", "REALIZADA,true,Realizada", "REALIZADA,false,Realizada"}, nullValues = "NULL")
    void solicitudYRealizacion(EstadoSolicitudSeguimientoDto solicitud, boolean realizada, String etiqueta) throws Exception {
        comprobarOcurrencia(solicitud, null, realizada, etiqueta, "—");
    }

    @ParameterizedTest(name = "V05 · {1}")
    @CsvSource({"PROGRAMADA,Programada", "CONFIRMADA,Confirmada", "CAMBIO_SOLICITADO,Cambio solicitado"})
    void citaVigente(EstadoCitaDto cita, String etiqueta) throws Exception {
        comprobarOcurrencia(EstadoSolicitudSeguimientoDto.CITADA, cita, false, "Citada", "07/03/2026 09:05 · " + etiqueta);
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}, {5}")
    @MethodSource("matrizP1")
    void presentacionPairwise(String caso, String unidad, int intervalo, String solicitud, String cita, String realizacion)
            throws Exception {
        var periodo = switch (unidad) {
            case "Días" -> UnidadPeriodicidadDto.DIAS;
            case "Semanas" -> UnidadPeriodicidadDto.SEMANAS;
            case "Meses" -> UnidadPeriodicidadDto.MESES;
            default -> throw new AssertionError(unidad);
        };
        String frecuencia = intervalo == 2 ? "Cada 2 " + unidad.toLowerCase(java.util.Locale.ROOT)
                : switch (periodo) {
                    case DIAS -> "Cada día";
                    case SEMANAS -> "Cada semana";
                    case MESES -> "Cada mes";
                };
        comprobarPlan(periodo, intervalo, frecuencia);
        var estado = switch (solicitud) {
            case "Ausente" -> null;
            case "Pendiente" -> EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION;
            case "Citada" -> EstadoSolicitudSeguimientoDto.CITADA;
            case "Realizada" -> EstadoSolicitudSeguimientoDto.REALIZADA;
            default -> throw new AssertionError(solicitud);
        };
        var estadoCita = switch (cita) {
            case "Ausente" -> null;
            case "Programada" -> EstadoCitaDto.PROGRAMADA;
            case "Confirmada" -> EstadoCitaDto.CONFIRMADA;
            case "Cambio solicitado" -> EstadoCitaDto.CAMBIO_SOLICITADO;
            default -> throw new AssertionError(cita);
        };
        String etiqueta = switch (solicitud) {
            case "Ausente" -> "Sin solicitud disponible";
            case "Pendiente" -> "Pendiente de citación";
            default -> solicitud;
        };
        comprobarOcurrencia(estado, estadoCita, realizacion.equals("Acreditada"), etiqueta,
                estadoCita == null ? "—" : "07/03/2026 09:05 · " + cita);
    }

    static Stream<Arguments> matrizP1() throws IOException {
        return matriz("P1", 19, 72, List.of(List.of("Días", "Semanas", "Meses"), List.of("1", "2"),
                List.of("Ausente", "Pendiente", "Citada", "Realizada"),
                List.of("Ausente", "Programada", "Confirmada", "Cambio solicitado"), List.of("Ausente", "Acreditada")),
                fila -> {
                    boolean cita = !fila.get(3).equals("Ausente");
                    boolean realizada = fila.get(4).equals("Acreditada");
                    return switch (fila.get(2)) {
                        case "Citada" -> cita && !realizada;
                        case "Realizada" -> !cita;
                        default -> !cita && !realizada;
                    };
                });
    }

    private static void comprobarPlan(UnidadPeriodicidadDto unidad, int intervalo, String esperado) throws Exception {
        enEdt(() -> {
            var vista = new VistaConsultaSeguimientoPaciente();
            vista.presentarPrescripciones(List.of(new SeguimientoPacienteDto("P", "RX", FECHA, intervalo, unidad, 12)),
                    Optional.empty());
            assertEquals(esperado, planes(vista).getValueAt(0, 2));
            assertEquals(-1, planes(vista).getSelectedRow());
        });
    }

    private static void comprobarOcurrencia(EstadoSolicitudSeguimientoDto solicitud, EstadoCitaDto cita,
            boolean realizada, String etiquetaSolicitud, String etiquetaCita) throws Exception {
        enEdt(() -> {
            var vista = new VistaConsultaSeguimientoPaciente();
            vista.presentarPagina(Optional.of(new PaginaOcurrenciasSeguimientoDto(
                    List.of(ocurrencia(1, solicitud, cita, realizada)), OptionalInt.empty())), OptionalInt.of(1));
            var fila = ocurrencias(vista);
            assertEquals("07/03/2026", fila.getValueAt(0, 1));
            assertEquals(etiquetaSolicitud, fila.getValueAt(0, 2));
            assertEquals(etiquetaCita, fila.getValueAt(0, 3));
            assertEquals(realizada ? "07/03/2026 09:05" : "—", fila.getValueAt(0, 4));
        });
    }
}
