package es.uclm.esi.iso2.integracion.cu13;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class GestionCitasClienteCu13IntegracionTest {
    private static final String DNI = "12345678A";
    private static final String MEDICO = "M";
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private final ComposicionCitasAdministrativas.ConCitasPaciente composicion =
            ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(() -> Optional.of("SOLICITANTE"), "RX"::equals,
                    new ServicioSesiones(new AutenticacionSSOService(new ProveedorSSOMock())));
    private final ComposicionCitasAdministrativas servidor = composicion.administrativa();
    private VistaGestionCitasAdministrativas vista;
    private JButton buscarPaciente;
    private JButton buscarHuecos;
    private List<JTable> tablas;
    private String solicitud;
    private String origen;
    private String destino;
    private Runnable entrada;

    @BeforeEach
    void prepararAplicacionYDatos() throws Exception {
        servidor.pacientes().darAltaPaciente(DNI, new DatosPacienteDto("Ana", "Ruiz",
                LocalDate.of(1990, 1, 1), "600000000", "ana@example.test"));
        solicitud = servidor.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                DNI, "RX", "Indicación", "Justificación", PrioridadDto.ORDINARIO)).idSolicitud();
        origen = servidor.agendas().habilitarHuecoAgenda(MEDICO, FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30))
                .idHueco();
        destino = servidor.agendas().habilitarHuecoAgenda(MEDICO, FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30))
                .idHueco();

        var inicioSesion = new CountDownLatch(1);
        edt(() -> {
            var inicio = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(inicio) {
                @Override public boolean mostrarVistaSegunRol(Rol rol) {
                    boolean mostrado = super.mostrarVistaSegunRol(rol);
                    SwingUtilities.invokeLater(inicioSesion::countDown);
                    return mostrado;
                }
            };
            var autenticacion = new ControladorAutenticacion((dni, clave) -> Rol.ADMINISTRATIVO, inicio, navegador);
            vista = new VistaGestionCitasAdministrativas(cita -> true);
            var controlador = new ControladorGestionCitasAdministrativas(vista, servidor.citas(),
                    autenticacion::getSesionActual);
            navegador.registrarGestionCitasAdministrativas(vista,
                    () -> autenticacion.getSesionActual().map(s -> s.rol() == Rol.ADMINISTRATIVO).orElse(false),
                    controlador::activar, controlador::desactivar);
            autenticacion.iniciar();
            elementos(inicio, JTextField.class).getFirst().setText(DNI);
            elementos(inicio, JPasswordField.class).getFirst().setText("clave");
            elementos(inicio, JButton.class).getFirst().doClick(0);
            entrada = () -> boton(navegador.getPanelPrincipal(), "Gestionar citas").doClick(0);
        });
        assertTrue(inicioSesion.await(5, TimeUnit.SECONDS));
        edt(() -> {
            entrada.run();
            buscarPaciente = boton(vista, "Buscar por DNI");
            buscarHuecos = boton(vista, "Buscar huecos");
            tablas = elementos(vista, JTable.class);
            assertTrue(buscarPaciente.isEnabled());
            var campos = elementos(vista, JTextField.class);
            campos.get(0).setText(DNI);
            campos.get(1).setText(MEDICO);
            campos.get(2).setText(FECHA.toString());
        });
    }

    @Test
    void int01AsignaConRepositoriosCompartidos() throws Exception {
        asignarEnSwing();
        var cita = servidor.citas().consultarCitasPorPaciente(DNI).getFirst();
        assertEquals(solicitud, cita.idSolicitud());
        assertEquals(origen, cita.idHueco());
        assertEquals(EstadoCitaDto.PROGRAMADA, cita.estado());
        assertTrue(servidor.citas().consultarSolicitudesPendientes(DNI).isEmpty());
        assertEquals(EstadoHuecoDto.OCUPADO, estado(origen));
        edt(() -> {
            assertEquals(0, tablas.get(0).getRowCount());
            assertEquals(cita.idCita(), tablas.get(1).getValueAt(0, 0));
        });
    }

    @Test
    void int02ReprogramaYActualizaLosListados() throws Exception {
        asignarEnSwing();
        var original = servidor.citas().consultarCitasPorPaciente(DNI).getFirst();
        accionar("Reprogramar cita", () -> {
            seleccionar(1, original.idCita());
            seleccionar(2, destino);
        });
        var actual = servidor.citas().consultarCitasPorPaciente(DNI).getFirst();
        assertEquals(original.idCita(), actual.idCita());
        assertEquals(solicitud, actual.idSolicitud());
        assertEquals(destino, actual.idHueco());
        assertEquals(FECHA.atTime(10, 0), actual.fecha());
        assertEquals(EstadoCitaDto.PROGRAMADA, actual.estado());
        assertEquals(EstadoHuecoDto.DISPONIBLE, estado(origen));
        assertEquals(EstadoHuecoDto.OCUPADO, estado(destino));
        edt(() -> {
            assertEquals(actual.fecha(), tablas.get(1).getValueAt(0, 3));
            assertEquals(origen, tablas.get(2).getValueAt(0, 0));
        });
    }

    @Test
    void int03CancelaPacienteInactivoYConservaHistorico() throws Exception {
        asignarEnSwing();
        var original = servidor.citas().consultarCitasPorPaciente(DNI).getFirst();
        servidor.pacientes().darBajaPaciente(DNI);
        edt(() -> buscarPaciente.doClick(0));
        esperar();
        accionar("Cancelar cita", () -> seleccionar(1, original.idCita()));
        var historico = servidor.citas().consultarCitasPorPaciente(DNI).getFirst();
        assertEquals(original.idCita(), historico.idCita());
        assertEquals(original.idHueco(), historico.idHueco());
        assertEquals(EstadoCitaDto.CANCELADA, historico.estado());
        assertEquals(solicitud, servidor.citas().consultarSolicitudesPendientes(DNI).getFirst().idSolicitud());
        assertEquals(EstadoHuecoDto.DISPONIBLE, estado(origen));
        edt(() -> assertEquals(EstadoCitaDto.CANCELADA, tablas.get(1).getValueAt(0, 4)));
    }

    @Test
    void int04RechazaHuecoBloqueadoDespuesDeConsultarlo() throws Exception {
        consultar();
        assertTrue(servidor.agendas().bloquearHuecoAgenda(origen, "Mantenimiento"));
        accionar("Asignar cita", () -> {
            seleccionar(0, solicitud);
            seleccionar(2, origen);
        });
        assertTrue(servidor.citas().consultarCitasPorPaciente(DNI).isEmpty());
        assertEquals(solicitud, servidor.citas().consultarSolicitudesPendientes(DNI).getFirst().idSolicitud());
        assertEquals(EstadoHuecoDto.BLOQUEADO, estado(origen));
        edt(() -> assertTrue(elementos(vista, JLabel.class).stream()
                .anyMatch(l -> l.getText().contains("operación fue rechazada"))));
    }

    @Test
    void int04ConservaHuecoOriginalSiElDestinoSeBloquea() throws Exception {
        asignarEnSwing();
        var original = servidor.citas().consultarCitasPorPaciente(DNI).getFirst();
        assertTrue(servidor.agendas().bloquearHuecoAgenda(destino, "Mantenimiento"));
        accionar("Reprogramar cita", () -> {
            seleccionar(1, original.idCita());
            seleccionar(2, destino);
        });
        assertEquals(List.of(original), servidor.citas().consultarCitasPorPaciente(DNI));
        assertEquals(EstadoHuecoDto.OCUPADO, estado(origen));
        assertEquals(EstadoHuecoDto.BLOQUEADO, estado(destino));
    }

    @Test
    void reflejaElCambioYLaCancelacionDelPacienteEnElClienteExistente() throws Exception {
        asignarEnSwing();
        var sesion = composicion.sesiones().abrirSesion(DNI, "paciente123").orElseThrow();
        var paciente = composicion.citasPaciente(sesion.referencia());
        String id = paciente.consultarCitas().getFirst().idCita();
        assertTrue(paciente.solicitarCambioCita(id, "Preferencia privada"));
        edt(() -> buscarPaciente.doClick(0));
        esperar();
        edt(() -> assertEquals(EstadoCitaDto.CAMBIO_SOLICITADO, tablas.get(1).getValueAt(0, 4)));
        assertTrue(paciente.cancelarCita(id));
        edt(() -> buscarPaciente.doClick(0));
        esperar();
        edt(() -> {
            assertEquals(id, tablas.get(1).getValueAt(0, 0));
            assertEquals(EstadoCitaDto.CANCELADA, tablas.get(1).getValueAt(0, 4));
            assertEquals(solicitud, tablas.get(0).getValueAt(0, 0));
        });
        assertEquals(EstadoHuecoDto.DISPONIBLE, estado(origen));
    }

    private void asignarEnSwing() throws Exception {
        consultar();
        accionar("Asignar cita", () -> {
            seleccionar(0, solicitud);
            seleccionar(2, origen);
        });
    }

    private void consultar() throws Exception {
        edt(() -> buscarPaciente.doClick(0));
        esperar();
        edt(() -> buscarHuecos.doClick(0));
        esperar();
    }

    private void accionar(String accion, Runnable seleccion) throws Exception {
        edt(() -> {
            seleccion.run();
            var boton = boton(vista, accion);
            assertTrue(boton.isEnabled());
            boton.doClick(0);
        });
        esperar();
    }

    private EstadoHuecoDto estado(String hueco) {
        return servidor.agendas().consultarAgendaDiaria(MEDICO, FECHA).stream()
                .filter(h -> h.idHueco().equals(hueco)).findFirst().orElseThrow().estado();
    }

    private void seleccionar(int indice, String id) {
        var tabla = tablas.get(indice);
        for (int fila = 0; fila < tabla.getRowCount(); fila++) {
            if (id.equals(tabla.getValueAt(fila, 0))) {
                tabla.setRowSelectionInterval(fila, fila);
                return;
            }
        }
        fail("No aparece " + id);
    }

    private static JButton boton(Component raiz, String texto) {
        return elementos(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText())).findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> elementos(Component raiz, Class<T> tipo) {
        List<T> resultado = new ArrayList<>();
        if (tipo.isInstance(raiz)) resultado.add(tipo.cast(raiz));
        if (raiz instanceof Container c) {
            for (Component hijo : c.getComponents()) resultado.addAll(elementos(hijo, tipo));
        }
        return resultado;
    }

    private static void edt(Runnable tarea) throws Exception { SwingUtilities.invokeAndWait(tarea); }

    private void esperar() throws Exception {
        var listo = new CountDownLatch(1);
        var timer = new Timer(10, evento -> {
            if (buscarPaciente.isEnabled()) listo.countDown();
        });
        edt(timer::start);
        try {
            assertTrue(listo.await(5, TimeUnit.SECONDS), "Operación Swing pendiente");
        } finally {
            edt(timer::stop);
        }
    }
}
