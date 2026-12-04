
package es.uclm.esi.iso2.integracion.cu14;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.controlador.ControladorGestionAgendas;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.Rol;

import es.uclm.esi.iso2.controlador.GestionAgendasAdaptador;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;

class GestionAgendasCu14IntegracionTest {

    private static final String MEDICO = "MED-101";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 4);

    private RepositorioAgendasMedicos repositorio;

    private GestionAgendasMedicosImpl servicio;

    private GestionAgendasAdaptador adaptador;

    private VistaGestionAgendas vista;

    private ControladorGestionAgendas controlador;

    private AtomicReference<SesionUsuario> sesion;

    @BeforeEach
    void preparar() throws Exception {

        // Componentes reales del servidor.

        repositorio = new RepositorioAgendasMedicos();

        servicio = new GestionAgendasMedicosImpl(
                repositorio);

        adaptador = new GestionAgendasAdaptador(
                servicio);

        // Datos iniciales independientes para cada prueba.

        guardarHueco(
                "H-001", MEDICO, FECHA,
                "09:00", "09:30",
                EstadoHueco.DISPONIBLE);

        guardarHueco(
                "H-002", MEDICO, FECHA,
                "09:30", "10:00",
                EstadoHueco.OCUPADO);

        guardarHueco(
                "H-003", MEDICO, FECHA,
                "10:00", "10:30",
                EstadoHueco.BLOQUEADO);

        // Contexto de sesión controlado para CU14.

        sesion = new AtomicReference<>(
                new SesionUsuario(Rol.ADMINISTRATIVO));

        // Componentes reales del cliente.

        enEdt(() -> {

            vista = new VistaGestionAgendas();

            controlador = new ControladorGestionAgendas(
                    vista,
                    adaptador,
                    () -> Optional.ofNullable(sesion.get()));

            controlador.activar();
        });
    }

    // ==================================================
    // CPI01: CONSULTA DE AGENDA CON HUECOS
    // ==================================================

    @Test
    void cpi01ConsultaAgendaConHuecos()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        enEdt(() -> {

            assertEquals(3, tabla().getRowCount());

            comprobarEstadoTabla(
                    "H-001", EstadoHuecoDto.DISPONIBLE);

            comprobarEstadoTabla(
                    "H-002", EstadoHuecoDto.OCUPADO);

            comprobarEstadoTabla(
                    "H-003", EstadoHuecoDto.BLOQUEADO);

            assertEquals(
                    LocalTime.of(9, 0),
                    tabla().getValueAt(0, 1));

            assertEquals(
                    LocalTime.of(9, 30),
                    tabla().getValueAt(0, 2));

            comprobarMensaje(
                    "Agenda consultada correctamente.");
        });
    }

    // ==================================================
    // CPI02: CONSULTA DE AGENDA VACÍA
    // ==================================================

    @Test
    void cpi02ConsultaAgendaVacia()
            throws Exception {

        consultarAgenda(
                "MED-999", FECHA.toString());

        enEdt(() -> {

            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "No hay huecos para el médico y la fecha indicados.");
        });

        assertTrue(repositorio.consultarPorMedicoYFecha(
                "MED-999", FECHA).isEmpty());
    }

    // ==================================================
    // CPI03: HABILITACIÓN CORRECTA
    // ==================================================

    @Test
    void cpi03HabilitaHuecoCorrectamente()
            throws Exception {

        habilitarHueco("11:00", "11:30");

        comprobarNuevoHueco("11:00", "11:30");
    }

    // ==================================================
    // CPI04: RECHAZO DE SOLAPAMIENTO
    // ==================================================

    @Test
    void cpi04RechazaSolapamientoHorario()
            throws Exception {

        habilitarHueco("09:15", "09:45");

        comprobarHabilitacionRechazada();
    }

    // ==================================================
    // CPI05: HORAS IGUALES
    // ==================================================

    @Test
    void cpi05RechazaHorasIguales()
            throws Exception {

        habilitarHueco("11:00", "11:00");

        comprobarHabilitacionRechazada();
    }

    // ==================================================
    // CPI06: INTERVALO HORARIO INVERTIDO
    // ==================================================

    @Test
    void cpi06RechazaIntervaloInvertido()
            throws Exception {

        habilitarHueco("12:00", "11:00");

        comprobarHabilitacionRechazada();
    }

    // ==================================================
    // CPI07: HUECO CONTIGUO
    // ==================================================

    @Test
    void cpi07PermiteHuecoContiguo()
            throws Exception {

        habilitarHueco("10:30", "11:00");

        comprobarNuevoHueco("10:30", "11:00");
    }

    // ==================================================
    // CPI08: BLOQUEO DE HUECO DISPONIBLE
    // ==================================================

    @Test
    void cpi08BloqueaHuecoDisponible()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        bloquearHueco("H-001", "Mantenimiento");

        assertEquals(
                EstadoHueco.BLOQUEADO,
                repositorio.buscarPorId(
                        "H-001").getEstado());

        enEdt(() -> {

            comprobarEstadoTabla(
                    "H-001", EstadoHuecoDto.BLOQUEADO);

            comprobarMensaje(
                    "Hueco bloqueado correctamente.");
        });
    }

    // ==================================================
    // CPI09: BLOQUEO DE HUECO OCUPADO
    // ==================================================

    @Test
    void cpi09RechazaBloqueoHuecoOcupado()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        bloquearHueco("H-002", "Mantenimiento");

        assertEquals(
                EstadoHueco.OCUPADO,
                repositorio.buscarPorId(
                        "H-002").getEstado());

        enEdt(() -> {

            comprobarEstadoTabla(
                    "H-002", EstadoHuecoDto.OCUPADO);

            comprobarMensaje(
                    "No se pudo bloquear el hueco. Revise su estado y el motivo indicado.");
        });
    }

    // ==================================================
    // CPI10: DESBLOQUEO DE HUECO BLOQUEADO
    // ==================================================

    @Test
    void cpi10DesbloqueaHuecoBloqueado()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        desbloquearHueco("H-003");

        assertEquals(
                EstadoHueco.DISPONIBLE,
                repositorio.buscarPorId(
                        "H-003").getEstado());

        enEdt(() -> {

            comprobarEstadoTabla(
                    "H-003", EstadoHuecoDto.DISPONIBLE);

            comprobarMensaje(
                    "Hueco desbloqueado correctamente.");
        });
    }

    // ==================================================
    // CPI11: DESBLOQUEO DE HUECO DISPONIBLE
    // ==================================================

    @Test
    void cpi11RechazaDesbloqueoHuecoDisponible()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        desbloquearHueco("H-001");

        assertEquals(
                EstadoHueco.DISPONIBLE,
                repositorio.buscarPorId(
                        "H-001").getEstado());

        enEdt(() -> {

            comprobarEstadoTabla(
                    "H-001", EstadoHuecoDto.DISPONIBLE);

            comprobarMensaje(
                    "No se pudo desbloquear el hueco. Compruebe que se encuentra bloqueado.");
        });
    }

    // ==================================================
    // CPI12: DESBLOQUEO DE HUECO OCUPADO
    // ==================================================

    @Test
    void cpi12RechazaDesbloqueoHuecoOcupado()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        desbloquearHueco("H-002");

        assertEquals(
                EstadoHueco.OCUPADO,
                repositorio.buscarPorId(
                        "H-002").getEstado());

        enEdt(() -> {

            comprobarEstadoTabla(
                    "H-002", EstadoHuecoDto.OCUPADO);

            comprobarMensaje(
                    "No se pudo desbloquear el hueco. Compruebe que se encuentra bloqueado.");
        });
    }

    // ==================================================
    // CPI13: FECHA INVÁLIDA
    // ==================================================

    @Test
    void cpi13RechazaFechaInvalida()
            throws Exception {

        consultarAgenda(MEDICO, "2026-02-30");

        enEdt(() -> {

            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "Introduzca una fecha válida con formato AAAA-MM-DD.");

            assertTrue(
                    boton("Consultar agenda").isEnabled());
        });

        assertEquals(3,
                repositorio.consultarPorMedicoYFecha(
                        MEDICO, FECHA).size());
    }

    // ==================================================
    // CPI14: MOTIVO DE BLOQUEO VACÍO
    // ==================================================

    @Test
    void cpi14RechazaMotivoVacio()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        bloquearHueco("H-001", "   ");

        assertEquals(
                EstadoHueco.DISPONIBLE,
                repositorio.buscarPorId(
                        "H-001").getEstado());

        enEdt(() -> {

            comprobarEstadoTabla(
                    "H-001", EstadoHuecoDto.DISPONIBLE);

            comprobarMensaje(
                    "Introduzca el motivo del bloqueo.");
        });
    }

    // ==================================================
    // CPI15: FILTRADO POR MÉDICO Y FECHA
    // ==================================================

    @Test
    void cpi15FiltraPorMedicoYFecha()
            throws Exception {

        guardarHueco(
                "H-004", "MED-202", FECHA,
                "09:00", "09:30",
                EstadoHueco.DISPONIBLE);

        guardarHueco(
                "H-005", MEDICO, FECHA.plusDays(1),
                "09:00", "09:30",
                EstadoHueco.DISPONIBLE);

        consultarAgenda(MEDICO, FECHA.toString());

        enEdt(() -> {

            assertEquals(3, tabla().getRowCount());

            assertEquals(-1, buscarFila("H-004"));
            assertEquals(-1, buscarFila("H-005"));
        });

        consultarAgenda("MED-202", FECHA.toString());

        enEdt(() -> {

            assertEquals(1, tabla().getRowCount());

            assertEquals(
                    "H-004", tabla().getValueAt(0, 0));
        });

        consultarAgenda(
                MEDICO, FECHA.plusDays(1).toString());

        enEdt(() -> {

            assertEquals(1, tabla().getRowCount());

            assertEquals(
                    "H-005", tabla().getValueAt(0, 0));
        });
    }

    // ==================================================
    // CPI16: SESIÓN ADMINISTRATIVA
    // ==================================================

    @Test
    void cpi16PermiteOperacionAdministrativo()
            throws Exception {

        enEdt(() -> {

            assertEquals(
                    Rol.ADMINISTRATIVO,
                    sesion.get().rol());

            assertTrue(
                    boton("Consultar agenda").isEnabled());

            assertTrue(
                    boton("Habilitar hueco").isEnabled());
        });

        habilitarHueco("11:00", "11:30");

        comprobarNuevoHueco("11:00", "11:30");
    }

    // ==================================================
    // CPI17: RECHAZO DE OTROS ROLES
    // ==================================================

    @Test
    void cpi17RechazaOperacionesOtrosRoles()
            throws Exception {

        Rol[] roles = {
                Rol.PACIENTE,
                Rol.MEDICO,
                Rol.ADMINISTRADOR
        };

        for (Rol rol : roles) {

            enEdt(() -> {

                controlador.desactivar();

                sesion.set(new SesionUsuario(rol));

                controlador.activar();

                rellenarAgenda(
                        MEDICO, FECHA.toString());

                campos().get(2).setText("11:00");

                campos().get(3).setText("11:30");

                assertFalse(
                        boton("Consultar agenda").isEnabled());

                assertFalse(
                        boton("Habilitar hueco").isEnabled());

                boton("Consultar agenda").doClick(0);

                boton("Habilitar hueco").doClick(0);

                assertEquals(0, tabla().getRowCount());

                comprobarMensaje(
                        "Se requiere una sesión de personal administrativo.");
            });

            assertEquals(3,
                    repositorio.consultarPorMedicoYFecha(
                            MEDICO, FECHA).size());
        }
    }

    // ==================================================
    // CPI18: BLOQUEO DE IDENTIFICADOR INEXISTENTE
    // ==================================================

    @Test
    void cpi18RechazaBloqueoHuecoInexistente()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        assertFalse(
                repositorio.existePorId("H-INEXISTENTE"));

        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adaptador.bloquearHuecoAgenda(
                                "H-INEXISTENTE",
                                "Mantenimiento"));

        assertEquals(
                "No existe ningún hueco con ese identificador.",
                error.getMessage());

        assertEquals(3,
                repositorio.consultarPorMedicoYFecha(
                        MEDICO, FECHA).size());
    }

    // ==================================================
    // CPI19: DESBLOQUEO DE IDENTIFICADOR INEXISTENTE
    // ==================================================

    @Test
    void cpi19RechazaDesbloqueoHuecoInexistente()
            throws Exception {

        consultarAgenda(MEDICO, FECHA.toString());

        assertFalse(
                repositorio.existePorId("H-INEXISTENTE"));

        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adaptador.desbloquearHuecoAgenda(
                                "H-INEXISTENTE"));

        assertEquals(
                "No existe ningún hueco con ese identificador.",
                error.getMessage());

        assertEquals(3,
                repositorio.consultarPorMedicoYFecha(
                        MEDICO, FECHA).size());
    }

    // ==================================================
    // CPI20: LÍMITE INFERIOR DEL HORARIO
    // ==================================================

    @Test
    void cpi20HabilitaHuecoInicioDelDia()
            throws Exception {

        habilitarHueco("00:00", "00:30");

        comprobarNuevoHueco("00:00", "00:30");
    }

    // ==================================================
    // CPI21: LÍMITE SUPERIOR DEL HORARIO
    // ==================================================

    @Test
    void cpi21HabilitaHuecoFinalDelDia()
            throws Exception {

        habilitarHueco("23:30", "23:59");

        comprobarNuevoHueco("23:30", "23:59");
    }

    // ==================================================
    // MÉTODOS AUXILIARES: DATOS DEL SERVIDOR
    // ==================================================

    private void guardarHueco(
            String id,
            String medico,
            LocalDate fecha,
            String inicio,
            String fin,
            EstadoHueco estado) {

        HuecoAgenda hueco = new HuecoAgenda(
                id,
                medico,
                fecha,
                LocalTime.parse(inicio),
                LocalTime.parse(fin));

        hueco.setEstado(estado);

        repositorio.guardar(hueco);
    }

    private void comprobarNuevoHueco(
            String inicio,
            String fin) throws Exception {

        List<HuecoAgenda> agenda =
                repositorio.consultarPorMedicoYFecha(
                        MEDICO, FECHA);

        assertEquals(4, agenda.size());

        HuecoAgenda nuevoHueco = agenda.stream()
                .filter(hueco ->
                        LocalTime.parse(inicio).equals(
                                hueco.getHoraInicio())
                        && LocalTime.parse(fin).equals(
                                hueco.getHoraFin()))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "El hueco no se ha guardado."));

        assertEquals(
                EstadoHueco.DISPONIBLE,
                nuevoHueco.getEstado());

        assertTrue(repositorio.existePorId(
                nuevoHueco.getIdHueco()));

        enEdt(() -> {

            assertEquals(4, tabla().getRowCount());

            comprobarEstadoTabla(
                    nuevoHueco.getIdHueco(),
                    EstadoHuecoDto.DISPONIBLE);

            comprobarMensaje(
                    "Hueco habilitado correctamente.");
        });
    }

    private void comprobarHabilitacionRechazada()
            throws Exception {

        assertEquals(3,
                repositorio.consultarPorMedicoYFecha(
                        MEDICO, FECHA).size());

        enEdt(() -> {

            comprobarMensaje(
                    "No se pudo habilitar el hueco. Revise el intervalo horario y los solapamientos.");

            assertTrue(
                    boton("Habilitar hueco").isEnabled());
        });
    }

    // ==================================================
    // MÉTODOS AUXILIARES: INTERACCIÓN CON EL CLIENTE
    // ==================================================

    private void consultarAgenda(
            String medico,
            String fecha) throws Exception {

        enEdt(() -> {

            rellenarAgenda(medico, fecha);

            boton("Consultar agenda").doClick(0);
        });

        esperarFinOperacion();
    }

    private void habilitarHueco(
            String inicio,
            String fin) throws Exception {

        enEdt(() -> {

            rellenarAgenda(
                    MEDICO, FECHA.toString());

            campos().get(2).setText(inicio);

            campos().get(3).setText(fin);

            boton("Habilitar hueco").doClick(0);
        });

        esperarFinOperacion();
    }

    private void bloquearHueco(
            String idHueco,
            String motivo) throws Exception {

        enEdt(() -> {

            seleccionarHueco(idHueco);

            campos().get(4).setText(motivo);

            boton("Bloquear hueco").doClick(0);
        });

        esperarFinOperacion();
    }

    private void desbloquearHueco(
            String idHueco) throws Exception {

        enEdt(() -> {

            seleccionarHueco(idHueco);

            boton("Desbloquear hueco").doClick(0);
        });

        esperarFinOperacion();
    }

    private void rellenarAgenda(
            String medico,
            String fecha) {

        campos().get(0).setText(medico);

        campos().get(1).setText(fecha);
    }

    private void seleccionarHueco(String idHueco) {

        int fila = buscarFila(idHueco);

        assertTrue(fila >= 0,
                "No se encontró el hueco " + idHueco);

        tabla().setRowSelectionInterval(fila, fila);
    }

    private int buscarFila(String idHueco) {

        for (int fila = 0;
                fila < tabla().getRowCount();
                fila++) {

            if (idHueco.equals(
                    tabla().getValueAt(fila, 0))) {

                return fila;
            }
        }

        return -1;
    }

    private void comprobarEstadoTabla(
            String idHueco,
            EstadoHuecoDto esperado) {

        int fila = buscarFila(idHueco);

        assertTrue(fila >= 0,
                "No se encontró el hueco " + idHueco);

        assertEquals(
                esperado,
                tabla().getValueAt(fila, 3));
    }

    private void comprobarMensaje(String esperado) {

        boolean encontrado =
                buscarComponentes(vista, JLabel.class)
                .stream()
                .anyMatch(etiqueta ->
                        esperado.equals(
                                etiqueta.getText()));

        assertTrue(encontrado,
                "No se encontró el mensaje: " + esperado);
    }

    private JTable tabla() {

        return buscarComponentes(vista, JTable.class)
                .stream()
                .findFirst()
                .orElseThrow();
    }

    private List<JTextField> campos() {

        return buscarComponentes(
                vista, JTextField.class);
    }

    private JButton boton(String texto) {

        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "No se encontró el botón: "
                                        + texto));
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Container contenedor,
                    Class<T> tipo) {

        List<T> resultado = new ArrayList<>();

        for (Component componente :
                contenedor.getComponents()) {

            if (tipo.isInstance(componente)) {

                resultado.add(tipo.cast(componente));
            }

            if (componente instanceof Container hijo) {

                resultado.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return resultado;
    }

    // ==================================================
    // EDT Y ESPERA CONTROLADA DE OPERACIONES ASÍNCRONAS
    // ==================================================

    private static void enEdt(Runnable accion)
            throws Exception {

        SwingUtilities.invokeAndWait(accion);
    }

    private void esperarFinOperacion()
            throws Exception {

        esperar(() ->
                boton("Consultar agenda").isEnabled());
    }

    private static void esperar(
            BooleanSupplier condicion)
            throws Exception {

        long limite = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(5);

        AtomicBoolean cumplida =
                new AtomicBoolean();

        do {

            enEdt(() -> cumplida.set(
                    condicion.getAsBoolean()));

            if (cumplida.get()) {
                return;
            }

            Thread.yield();

        } while (System.nanoTime() < limite);

        fail("No se completó la operación en el tiempo previsto.");
    }
}
