package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.integracion.cu01.DemoCitasPacienteCu01.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadoCitaDto;

class CitasPacienteSwingIntegracionTest {

    private final Entorno entorno = preparar();
    private JPanel raiz;

    @BeforeEach
    void montar() throws Exception {
        edt(() -> raiz = entorno.aplicacion().crearNavegador().getPanelPrincipal());
    }

    @AfterEach
    void liberarConsultas() {
        entorno.liberarConsulta();
    }

    @Test
    void pacienteAutenticadoConfirmaYElClienteCu13ObservaElMismoCambio() throws Exception {
        iniciar(PACIENTE, CLAVE_PACIENTE, "Mis citas");
        clic("Mis citas");
        esperar(() -> tablaPaciente().getRowCount() == 4 && boton("Actualizar").isEnabled());
        String id = entorno.servidor().administrativa().citas().consultarCitasPorPaciente(PACIENTE).stream()
                .filter(c -> c.estado() == EstadoCitaDto.PROGRAMADA).findFirst().orElseThrow().idCita();

        edt(() -> {
            seleccionar(tablaPaciente(), id);
            boton("Confirmar cita").doClick(0);
        });
        esperar(() -> estado(tablaPaciente(), id, 3) == EstadoCitaDto.CONFIRMADA && boton("Actualizar").isEnabled());
        clic("Volver al área del paciente");
        clic("Cerrar sesión");
        iniciar("11223344C", "administrativo123", "Gestionar citas");
        clic("Gestionar citas");
        edt(() -> {
            visibles(JTextField.class).getFirst().setText(PACIENTE);
            boton("Buscar por DNI").doClick(0);
        });
        esperar(() -> estado(visibles(JTable.class).get(1), id, 4) == EstadoCitaDto.CONFIRMADA);
    }

    @Test
    void expiracionRealLimpiaElPanelYPermiteEntrarConOtraIdentidad() throws Exception {
        iniciar(PACIENTE, CLAVE_PACIENTE, "Mis citas");
        clic("Mis citas");
        esperar(() -> tablaPaciente().getRowCount() == 4 && boton("Actualizar").isEnabled());
        entorno.expirarPorInactividad();
        clic("Actualizar");
        esperar(() -> visibles(JTextArea.class).stream().anyMatch(l -> l.getText().contains("La sesión ha finalizado"))
                && boton("Iniciar sesión") != null && boton("Iniciar sesión").isEnabled());
        edt(() -> assertTrue(visibles(JTable.class).isEmpty()));
        iniciar(SEGUNDO, CLAVE_PACIENTE, "Mis citas");
        clic("Mis citas");
        esperar(() -> tablaPaciente().getRowCount() == 1 && boton("Actualizar").isEnabled());
        comprobarSegundoPaciente();
    }

    @Test
    void descartaLaRespuestaRealDeLaSesionAnteriorAlCambiarDePaciente() throws Exception {
        iniciar(PACIENTE, CLAVE_PACIENTE, "Mis citas");
        clic("Mis citas");
        esperar(() -> tablaPaciente().getRowCount() == 4 && boton("Actualizar").isEnabled());
        assertTrue(entorno.retenerSiguienteConsulta());
        clic("Actualizar");
        assertTrue(entorno.esperarConsultaRetenida());
        clic("Cerrar sesión");
        iniciar(SEGUNDO, CLAVE_PACIENTE, "Mis citas");
        clic("Mis citas");
        esperar(() -> tablaPaciente().getRowCount() == 1 && boton("Actualizar").isEnabled());
        entorno.liberarConsulta();
        clic("Actualizar");
        esperar(() -> tablaPaciente().getRowCount() == 1 && boton("Actualizar").isEnabled());
        comprobarSegundoPaciente();
    }

    @Test
    void tercerPacienteAutenticadoVeUnListadoVacio() throws Exception {
        iniciar(SIN_CITAS, CLAVE_PACIENTE, "Mis citas");
        clic("Mis citas");
        esperar(() -> boton("Actualizar").isEnabled() && visibles(JTextArea.class)
                .stream().anyMatch(l -> l.getText().equals("No hay citas.")));
        edt(() -> {
            assertEquals(0, tablaPaciente().getRowCount());
            assertFalse(boton("Cancelar cita").isEnabled());
        });
    }

    private void comprobarSegundoPaciente() throws Exception {
        String id = entorno.servidor().administrativa().citas().consultarCitasPorPaciente(SEGUNDO).getFirst().idCita();
        edt(() -> {
            assertEquals(1, tablaPaciente().getRowCount());
            assertEquals(id, tablaPaciente().getValueAt(0, 0));
        });
    }

    private void iniciar(String dni, String contrasena, String destino) throws Exception {
        esperar(() -> boton("Iniciar sesión") != null && boton("Iniciar sesión").isEnabled());
        edt(() -> {
            visibles(JTextField.class).getFirst().setText(dni);
            visibles(JPasswordField.class).getFirst().setText(contrasena);
            boton("Iniciar sesión").doClick(0);
        });
        esperar(() -> boton(destino) != null);
    }

    private JTable tablaPaciente() {
        return visibles(JTable.class).getFirst();
    }

    private static Object estado(JTable tabla, String id, int columna) {
        for (int fila = 0; fila < tabla.getRowCount(); fila++) {
            if (id.equals(tabla.getValueAt(fila, 0))) {
                return tabla.getValueAt(fila, columna);
            }
        }
        return null;
    }

    private static void seleccionar(JTable tabla, String id) {
        for (int fila = 0; fila < tabla.getRowCount(); fila++) {
            if (id.equals(tabla.getValueAt(fila, 0))) {
                tabla.setRowSelectionInterval(fila, fila);
                return;
            }
        }
        fail("No aparece la cita");
    }

    private void clic(String texto) throws Exception {
        edt(() -> boton(texto).doClick(0));
    }

    private JButton boton(String texto) {
        return visibles(JButton.class).stream().filter(b -> texto.equals(b.getText())).findFirst().orElse(null);
    }

    private <T extends Component> List<T> visibles(Class<T> tipo) {
        List<T> resultado = new ArrayList<>();
        buscarVisibles(raiz, tipo, resultado);
        return resultado;
    }

    private static <T extends Component> void buscarVisibles(Component raiz, Class<T> tipo, List<T> resultado) {
        if (!raiz.isVisible()) {
            return;
        }
        if (tipo.isInstance(raiz)) {
            resultado.add(tipo.cast(raiz));
        }
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                buscarVisibles(hijo, tipo, resultado);
            }
        }
    }

    private static void edt(Runnable tarea) throws Exception {
        SwingUtilities.invokeAndWait(tarea);
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var lista = new CountDownLatch(1);
        var reloj = new Timer(5, evento -> {
            if (condicion.getAsBoolean()) {
                lista.countDown();
            }
        });
        edt(reloj::start);
        try {
            assertTrue(lista.await(5, TimeUnit.SECONDS), "No se alcanzó el estado esperado en Swing");
        } finally {
            edt(reloj::stop);
        }
    }
}
