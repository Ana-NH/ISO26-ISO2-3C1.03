package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionIntegraciones;
import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;

class VistaGestionIntegracionesTest {

    private static final List<String> ACCIONES =
            List.of("Consultar", "Registrar", "Activar / verificar", "Deshabilitar");

    @Test
    @DisplayName("VIS-01")
    void presentaFormularioAccionesYTablaNoEditable() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            var etiquetas = componentes(vista)
                    .filter(javax.swing.JLabel.class::isInstance)
                    .map(javax.swing.JLabel.class::cast)
                    .map(javax.swing.JLabel::getText)
                    .toList();
            JTable tabla = tabla(vista);

            assertTrue(etiquetas.contains("Gestión de integraciones hospitalarias"));
            assertTrue(etiquetas.containsAll(List.of(
                    "Identificador", "Tipo de sistema", "Estándar de interoperabilidad", "URL del endpoint")));
            assertEquals(2, componentes(vista).filter(JTextField.class::isInstance).count());
            assertEquals(2, componentes(vista).filter(JComboBox.class::isInstance).count());
            assertEquals(4, componentes(vista).filter(javax.swing.JButton.class::isInstance)
                    .map(javax.swing.JButton.class::cast)
                    .filter(boton -> ACCIONES.contains(boton.getText())).count());
            assertEquals(List.of("Identificador", "Tipo", "Estándar", "Endpoint", "Estado"),
                    java.util.stream.IntStream.range(0, tabla.getColumnCount())
                            .mapToObj(tabla::getColumnName).toList());
            assertEquals(ListSelectionModel.SINGLE_SELECTION, tabla.getSelectionModel().getSelectionMode());
            assertFalse(tabla.isCellEditable(0, 0));
            ACCIONES.forEach(accion -> assertFalse(boton(vista, accion).isEnabled(), accion));
        });
    }

    @Test
    @DisplayName("VIS-02")
    void leeFormularioRegistraListenersYLimpiaControles() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            var campos = componentes(vista).filter(JTextField.class::isInstance)
                    .map(JTextField.class::cast).toList();
            campos.get(0).setText(" TEST-01 ");
            campos.get(1).setText(" https://hospital.example.test/endpoint ");
            var combos = combos(vista);
            combos.get(0).setSelectedItem(TipoSistemaHospitalarioDto.RIS_PACS);
            combos.get(1).setSelectedItem(EstandarInteroperabilidadDto.DICOM);
            IntegracionDto fila = integracion("LISTENER", EstadoIntegracionDto.PENDIENTE);
            var estado = new EstadoGestionIntegraciones();
            estado.actualizarIntegraciones(List.of(fila));
            estado.seleccionar(fila);
            vista.actualizarListado(List.of(fila));
            tabla(vista).setRowSelectionInterval(0, 0);
            vista.actualizarControles(estado, true);

            assertEquals(
                    new VistaGestionIntegraciones.EntradaFormulario(
                            " TEST-01 ",
                            TipoSistemaHospitalarioDto.RIS_PACS,
                            EstandarInteroperabilidadDto.DICOM,
                            " https://hospital.example.test/endpoint "),
                    vista.leerFormulario());

            var acciones = new AtomicInteger();
            var selecciones = new AtomicInteger();
            vista.agregarListenerConsulta(evento -> acciones.incrementAndGet());
            vista.agregarListenerRegistro(evento -> acciones.incrementAndGet());
            vista.agregarListenerActivarYVerificar(evento -> acciones.incrementAndGet());
            vista.agregarListenerDeshabilitar(evento -> acciones.incrementAndGet());
            vista.agregarListenerSeleccionIntegracion(evento -> selecciones.incrementAndGet());
            ACCIONES.forEach(accion -> boton(vista, accion).doClick(0));
            assertEquals(ACCIONES.size(), acciones.get());
            tabla(vista).clearSelection();
            tabla(vista).setRowSelectionInterval(0, 0);
            assertTrue(selecciones.get() > 0);

            vista.mostrarMensaje("Mensaje de prueba");
            vista.limpiarControles();
            assertEquals("", campos.get(0).getText());
            assertEquals("", campos.get(1).getText());
            assertEquals(0, combos.get(0).getSelectedIndex());
            assertEquals(0, combos.get(1).getSelectedIndex());
            assertEquals("", mensajes(vista).getText());
        });
    }

    @Test
    @DisplayName("VIS-03")
    void muestraLosCuatroEstadosYObtieneLaFilaSeleccionada() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            List<IntegracionDto> integraciones = List.of(
                    integracion("TEST-P", EstadoIntegracionDto.PENDIENTE),
                    integracion("TEST-A", EstadoIntegracionDto.ACTIVA),
                    integracion("TEST-E", EstadoIntegracionDto.ERROR_CONEXION),
                    integracion("TEST-D", EstadoIntegracionDto.DESHABILITADA));

            vista.actualizarListado(integraciones);

            JTable tabla = tabla(vista);
            assertEquals(4, tabla.getRowCount());
            assertFalse(tabla.isCellEditable(0, 0));
            for (int indice = 0; indice < integraciones.size(); indice++) {
                assertEquals(integraciones.get(indice).estado().name(), tabla.getValueAt(indice, 4));
            }
            tabla.setRowSelectionInterval(2, 2);
            assertEquals(integraciones.get(2), vista.obtenerIntegracionSeleccionada());
        });
    }

    @Test
    @DisplayName("VIS-04")
    void conservaSeleccionSinEmitirEventosDuranteLaActualizacion() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            IntegracionDto primera = integracion("TEST-01", EstadoIntegracionDto.PENDIENTE);
            vista.actualizarListado(List.of(primera));
            JTable tabla = tabla(vista);
            tabla.setRowSelectionInterval(0, 0);
            var eventos = new AtomicInteger();
            vista.agregarListenerSeleccionIntegracion(evento -> eventos.incrementAndGet());

            IntegracionDto actualizada = integracion("TEST-01", EstadoIntegracionDto.ACTIVA);
            vista.actualizarListado(List.of(actualizada));
            assertEquals(0, eventos.get());
            assertEquals(actualizada, vista.obtenerIntegracionSeleccionada());

            vista.actualizarListado(List.of(integracion("TEST-02", EstadoIntegracionDto.PENDIENTE)));
            assertEquals(0, eventos.get());
            assertNull(vista.obtenerIntegracionSeleccionada());
        });
    }

    @Test
    @DisplayName("VIS-05")
    void habilitaControlesSegunAccesoSeleccionYOperacion() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            var estado = new EstadoGestionIntegraciones();

            vista.actualizarControles(estado, false);
            ACCIONES.forEach(accion -> assertFalse(boton(vista, accion).isEnabled(), accion));

            vista.actualizarControles(estado, true);
            assertTrue(boton(vista, "Consultar").isEnabled());
            assertTrue(boton(vista, "Registrar").isEnabled());
            assertFalse(boton(vista, "Activar / verificar").isEnabled());
            assertFalse(boton(vista, "Deshabilitar").isEnabled());

            IntegracionDto seleccionada = integracion("TEST-01", EstadoIntegracionDto.PENDIENTE);
            estado.actualizarIntegraciones(List.of(seleccionada));
            estado.seleccionar(seleccionada);
            vista.actualizarListado(List.of(seleccionada));
            tabla(vista).setRowSelectionInterval(0, 0);
            vista.actualizarControles(estado, true);
            assertTrue(boton(vista, "Activar / verificar").isEnabled());
            assertTrue(boton(vista, "Deshabilitar").isEnabled());

            estado.establecerOperacionEnCurso(true);
            vista.actualizarControles(estado, true);
            ACCIONES.forEach(accion -> assertFalse(boton(vista, accion).isEnabled(), accion));
        });
    }

    private static List<JComboBox<?>> combos(VistaGestionIntegraciones vista) {
        var resultado = new ArrayList<JComboBox<?>>();
        componentes(vista).filter(JComboBox.class::isInstance)
                .forEach(componente -> resultado.add((JComboBox<?>) componente));
        return resultado;
    }

    private static JTable tabla(VistaGestionIntegraciones vista) {
        return componentes(vista).filter(JTable.class::isInstance)
                .map(JTable.class::cast).findFirst().orElseThrow();
    }

    private static IntegracionDto integracion(String id, EstadoIntegracionDto estado) {
        return new IntegracionDto(
                id,
                TipoSistemaHospitalarioDto.HCE,
                EstandarInteroperabilidadDto.FHIR,
                "https://hospital.example.test/" + id,
                estado);
    }
}
