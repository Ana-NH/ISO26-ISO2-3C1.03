package es.uclm.esi.iso2.integracion.cu11;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasMedico;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.controlador.GestionEstadisticasMedicoAdaptador;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class EstadisticasMedicoClienteIntegracionTest {

    private static final String DNI_MEDICO = "87654321B";
    private static final String DNI_ADMINISTRATIVO = "11223344C";
    private static final String DNI_PACIENTE = "12345678A";
    private static final String CLAVE = "clave-cu11";
    private static final String ID_MEDICO = "MED-CU11";
    private static final String DNI_PACIENTE_DATOS = "11111111H";
    private static final String MENSAJE_EXITO = "Estadísticas actualizadas correctamente.";

    @Test
    @DisplayName("CP-IN-01 · sesión médica, carga inicial y filtro real desde la tarjeta Swing")
    void consultaDatosRealesDelServidorDesdeLaTarjeta() throws Exception {
        Entorno entorno = new Entorno();
        Interfaz interfaz = montar(entorno.aplicacion());
        LocalDate desde = LocalDate.now().minusDays(1);
        LocalDate hasta = LocalDate.now().plusDays(1);
        try {
            interfaz.iniciarSesion(DNI_MEDICO);

            SesionUsuario sesion = enEdt(() -> interfaz.autenticacion().getSesionActual().orElseThrow());
            assertEquals(Rol.MEDICO, sesion.rol());
            String referencia = entorno.referenciaVinculada.get();
            assertNotNull(referencia);
            assertTrue(entorno.sesiones.admitirMedico(referencia).isPresent());

            VistaEstadisticasMedico vista = vistaEstadisticas(interfaz.panel());
            ejecutarYEsperarResultado(vista, () -> pulsarOpcionEstadisticas(interfaz.panel()));

            enEdt(() -> {
                assertAll(
                        () -> assertEquals("5", valor(vista, "valorTotalSolicitudes")),
                        () -> assertEquals("3", valor(vista, "valorSolicitudesCitadas")),
                        () -> assertEquals("2", valor(vista, "valorSolicitudesRealizadas")),
                        () -> assertEquals("1", valor(vista, "valorSolicitudesPendientes")),
                        () -> assertEquals("1", valor(vista, "valorSolicitudesCanceladas")),
                        () -> assertEquals("3,00", valor(vista, "valorMediaDiasHastaCita")),
                        () -> assertEquals("5,50", valor(vista, "valorMediaDiasHastaRealizacion")),
                        () -> assertEquals("1", valor(vista, "valorTotalPrescripcionesSeguimiento")),
                        () -> assertEquals("1", valor(vista, "valorSeguimientosCumplidos")),
                        () -> assertEquals("100,00 %", valor(vista, "valorPorcentajeAdherenciaSeguimiento")),
                        () -> assertEquals(3, tabla(vista, "tablaTiemposPorPrioridad").getRowCount()),
                        () -> assertEquals(4, tabla(vista, "tablaUsoRecursos").getRowCount()));
                return null;
            });

            enEdt(() -> {
                campo(vista, "campoFechaDesde").setText(desde.toString());
                campo(vista, "campoFechaHasta").setText(hasta.toString());
                selector(vista, "selectorModalidad").setSelectedItem(ModalidadPruebaDto.RADIOGRAFIA.name());
                selector(vista, "selectorPrioridad").setSelectedItem(PrioridadDto.URGENTE.name());
                return null;
            });
            ejecutarYEsperarResultado(vista,
                    () -> componente(vista, "botonConsultar", JButton.class).doClick(0));

            enEdt(() -> {
                JTable tiempos = tabla(vista, "tablaTiemposPorPrioridad");
                JTable recursos = tabla(vista, "tablaUsoRecursos");
                assertAll(
                        () -> assertEquals("2", valor(vista, "valorTotalSolicitudes")),
                        () -> assertEquals("2", valor(vista, "valorSolicitudesCitadas")),
                        () -> assertEquals("2", valor(vista, "valorSolicitudesRealizadas")),
                        () -> assertEquals(1, tiempos.getRowCount()),
                        () -> assertEquals("URGENTE", tiempos.getValueAt(0, 0)),
                        () -> assertEquals(1, recursos.getRowCount()),
                        () -> assertEquals("RADIOGRAFIA", recursos.getValueAt(0, 0)),
                        () -> assertEquals("100,00 %", recursos.getValueAt(0, 5)),
                        () -> assertEquals(MENSAJE_EXITO, etiqueta(vista, "etiquetaEstado").getText()));
                return null;
            });

            assertEquals(2, entorno.consultas.get());
            assertEquals(referencia, entorno.ultimaReferenciaConsulta.get());
            assertFalse(entorno.consultaEnEdt.get(), "El adaptador no debe ejecutarse en el EDT.");
            FiltroEstadisticasMedicoDto filtro = entorno.ultimoFiltro.get();
            assertAll(
                    () -> assertNotNull(filtro),
                    () -> assertNull(filtro.idMedico()),
                    () -> assertEquals(ModalidadPruebaDto.RADIOGRAFIA, filtro.modalidad()),
                    () -> assertEquals(PrioridadDto.URGENTE, filtro.prioridad()),
                    () -> assertEquals(desde, filtro.fechaDesde()),
                    () -> assertEquals(hasta, filtro.fechaHasta()));
        } finally {
            interfaz.cerrarSesion();
        }
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = { "ADMINISTRATIVO", "PACIENTE" })
    @DisplayName("CP-IN-01 · usuarios no médicos no reciben la opción CU11")
    void ocultaLaTarjetaYNoVinculaElContratoParaOtrosRoles(Rol rol) throws Exception {
        Entorno entorno = new Entorno();
        Interfaz interfaz = montar(entorno.aplicacion());
        try {
            String dni = rol == Rol.ADMINISTRATIVO ? DNI_ADMINISTRATIVO : DNI_PACIENTE;
            interfaz.iniciarSesion(dni);

            enEdt(() -> {
                SesionUsuario sesion = interfaz.autenticacion().getSesionActual().orElseThrow();
                JButton opcion = boton(interfaz.panel(), "Consultar estadísticas");
                assertAll(
                        () -> assertEquals(rol, sesion.rol()),
                        () -> assertFalse(opcion.isVisible()),
                        () -> assertTrue(interfaz.autenticacion().estadisticasDe(sesion).isEmpty()),
                        () -> assertEquals(0, entorno.vinculaciones.get()));
                return null;
            });
        } finally {
            interfaz.cerrarSesion();
        }
    }

    @Test
    @DisplayName("CP-IN-01 · la revocación del servidor cierra el acceso del cliente")
    void revocarSesionAntesDeConsultarCierraElAccesoCliente() throws Exception {
        Entorno entorno = new Entorno();
        Interfaz interfaz = montar(entorno.aplicacion());
        try {
            interfaz.iniciarSesion(DNI_MEDICO);
            SesionUsuario sesion = enEdt(() -> interfaz.autenticacion().getSesionActual().orElseThrow());
            String referencia = entorno.referenciaVinculada.get();
            VistaEstadisticasMedico vista = vistaEstadisticas(interfaz.panel());
            ejecutarYEsperarResultado(vista, () -> pulsarOpcionEstadisticas(interfaz.panel()));
            assertEquals(1, entorno.consultas.get());

            entorno.sesiones.cerrarSesion(referencia);
            assertTrue(entorno.sesiones.admitirMedico(referencia).isEmpty());

            enEdt(() -> {
                componente(vista, "botonConsultar", JButton.class).doClick(0);
                return null;
            });
            assertTrue(entorno.segundaConsulta.await(5, TimeUnit.SECONDS),
                    "La petición posterior a la revocación no llegó al adaptador.");
            hasta(() -> interfaz.autenticacion().getSesionActual().isEmpty(),
                    "El controlador no cerró el acceso tras la denegación del adaptador.");

            enEdt(() -> {
                assertTrue(interfaz.autenticacion().estadisticasDe(sesion).isEmpty());
                assertTrue(interfaz.autenticacion().getSesionActual().isEmpty());
                return null;
            });
            assertEquals(2, entorno.consultas.get());
            assertEquals(referencia, entorno.ultimaReferenciaConsulta.get());
        } finally {
            interfaz.cerrarSesion();
        }
    }

    private static Interfaz montar(AplicacionCliente aplicacion) throws Exception {
        return enEdt(() -> {
            Object componentes = invocar(aplicacion, "crearInterfaz");
            NavegadorAplicacion navegador = (NavegadorAplicacion) invocar(componentes, "navegador");
            ControladorAutenticacion autenticacion =
                    (ControladorAutenticacion) invocar(componentes, "autenticacion");
            return new Interfaz(navegador.getPanelPrincipal(), autenticacion);
        });
    }

    private static Object invocar(Object instancia, String metodo) throws ReflectiveOperationException {
        var acceso = instancia.getClass().getDeclaredMethod(metodo);
        assertTrue(acceso.trySetAccessible());
        return acceso.invoke(instancia);
    }

    private static void pulsarOpcionEstadisticas(JPanel panel) {
        JButton opcion = boton(panel, "Consultar estadísticas");
        assertTrue(opcion.isVisible());
        opcion.doClick(0);
    }

    private static void ejecutarYEsperarResultado(VistaEstadisticasMedico vista, Runnable accion)
            throws Exception {
        JLabel estado = etiqueta(vista, "etiquetaEstado");
        CountDownLatch finalizada = new CountDownLatch(1);
        PropertyChangeListener observador = evento -> {
            if (MENSAJE_EXITO.equals(evento.getNewValue())) {
                finalizada.countDown();
            }
        };
        enEdt(() -> {
            estado.addPropertyChangeListener("text", observador);
            accion.run();
            return null;
        });
        try {
            assertTrue(finalizada.await(10, TimeUnit.SECONDS),
                    "El controlador no presentó el resultado de la consulta.");
        } finally {
            enEdt(() -> {
                estado.removePropertyChangeListener("text", observador);
                return null;
            });
        }
    }

    private static void hasta(Supplier<Boolean> condicion, String mensaje) throws Exception {
        CountDownLatch cumplida = new CountDownLatch(1);
        AtomicReference<Timer> temporizador = new AtomicReference<>();
        enEdt(() -> {
            if (condicion.get()) {
                cumplida.countDown();
            } else {
                Timer timer = new Timer(20, evento -> {
                    if (condicion.get()) {
                        ((Timer) evento.getSource()).stop();
                        cumplida.countDown();
                    }
                });
                temporizador.set(timer);
                timer.start();
            }
            return null;
        });
        boolean resultado = cumplida.await(5, TimeUnit.SECONDS);
        if (temporizador.get() != null) {
            enEdt(() -> {
                temporizador.get().stop();
                return null;
            });
        }
        assertTrue(resultado, mensaje);
    }

    private static VistaEstadisticasMedico vistaEstadisticas(JPanel panel) throws Exception {
        return enEdt(() -> componentes(panel)
                .filter(VistaEstadisticasMedico.class::isInstance)
                .map(VistaEstadisticasMedico.class::cast)
                .findFirst()
                .orElseThrow());
    }

    private static String valor(VistaEstadisticasMedico vista, String nombre) {
        return etiqueta(vista, nombre).getText();
    }

    private static JTextField campo(VistaEstadisticasMedico vista, String nombre) {
        return componente(vista, nombre, JTextField.class);
    }

    @SuppressWarnings("unchecked")
    private static JComboBox<String> selector(VistaEstadisticasMedico vista, String nombre) {
        return componente(vista, nombre, JComboBox.class);
    }

    private static JTable tabla(VistaEstadisticasMedico vista, String nombre) {
        return componente(vista, nombre, JTable.class);
    }

    private static JLabel etiqueta(VistaEstadisticasMedico vista, String nombre) {
        return componente(vista, nombre, JLabel.class);
    }

    private static JButton boton(Component raiz, String texto) {
        return componentes(raiz)
                .filter(JButton.class::isInstance)
                .map(JButton.class::cast)
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró el botón " + texto));
    }

    private static <T extends Component> T componente(Component raiz, String nombre, Class<T> tipo) {
        return componentes(raiz)
                .filter(componente -> nombre.equals(componente.getName()))
                .filter(tipo::isInstance)
                .map(tipo::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró el componente " + nombre));
    }

    private static Stream<Component> componentes(Component raiz) {
        return Stream.concat(
                Stream.of(raiz),
                raiz instanceof Container contenedor
                        ? Arrays.stream(contenedor.getComponents())
                                .flatMap(EstadisticasMedicoClienteIntegracionTest::componentes)
                        : Stream.empty());
    }

    private static <T> T enEdt(Callable<T> accion) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            return accion.call();
        }
        FutureTask<T> tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        return tarea.get(5, TimeUnit.SECONDS);
    }

    private record Interfaz(JPanel panel, ControladorAutenticacion autenticacion) {
        void iniciarSesion(String dni) throws Exception {
            enEdt(() -> {
                VistaInicioSesion inicio = componentes(panel)
                        .filter(VistaInicioSesion.class::isInstance)
                        .map(VistaInicioSesion.class::cast)
                        .findFirst()
                        .orElseThrow();
                componentes(inicio)
                        .filter(componente -> componente instanceof JTextField
                                && !(componente instanceof JPasswordField))
                        .map(JTextField.class::cast)
                        .findFirst()
                        .orElseThrow()
                        .setText(dni);
                componentes(inicio)
                        .filter(JPasswordField.class::isInstance)
                        .map(JPasswordField.class::cast)
                        .findFirst()
                        .orElseThrow()
                        .setText(CLAVE);
                boton(inicio, "Iniciar sesión").doClick(0);
                return null;
            });
            hasta(() -> autenticacion.getSesionActual().isPresent(),
                    "El inicio de sesión no terminó correctamente.");
        }

        void cerrarSesion() throws Exception {
            enEdt(() -> {
                autenticacion.cerrarSesion();
                return null;
            });
        }
    }

    private static final class Entorno {
        private final RepositorioPacientes pacientes = new RepositorioPacientes();
        private final Map<String, TipoPruebaCatalogo> tipos = Map.of(
                "RX-CU11", new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografía"),
                "TAC-CU11", new TipoPruebaCatalogo(ModalidadPrueba.TAC, "Tomografía"),
                "ECO-CU11", new TipoPruebaCatalogo(ModalidadPrueba.ECOGRAFIA, "Ecografía"),
                "MAM-CU11", new TipoPruebaCatalogo(ModalidadPrueba.MAMOGRAFIA, "Mamografía"));
        private final RepositorioSolicitudesEnMemoria solicitudes =
                new RepositorioSolicitudesEnMemoria(pacientes, tipos::containsKey);
        private final RepositorioCitas citas = new RepositorioCitas();
        private final RepositorioPruebasRealizadas realizaciones = new RepositorioPruebasRealizadas();
        private final RepositorioPrescripcionesSeguimiento prescripciones =
                new RepositorioPrescripcionesSeguimiento();
        private final ServicioEstadisticasMedico estadisticas = new ServicioEstadisticasMedico(
                solicitudes, citas, realizaciones, prescripciones,
                codigo -> Optional.ofNullable(tipos.get(codigo)));
        private final ServicioSesiones sesiones = new ServicioSesiones(
                new AutenticacionSSOService(Entorno::autenticar));
        private final AtomicReference<String> referenciaVinculada = new AtomicReference<>();
        private final AtomicReference<String> ultimaReferenciaConsulta = new AtomicReference<>();
        private final AtomicReference<FiltroEstadisticasMedicoDto> ultimoFiltro = new AtomicReference<>();
        private final AtomicInteger vinculaciones = new AtomicInteger();
        private final AtomicInteger consultas = new AtomicInteger();
        private final AtomicBoolean consultaEnEdt = new AtomicBoolean();
        private final CountDownLatch segundaConsulta = new CountDownLatch(1);

        private Entorno() {
            precargarDatos();
        }

        private AplicacionCliente aplicacion() {
            return AplicacionCliente.conEstadisticasMedico(sesiones, referencia -> {
                vinculaciones.incrementAndGet();
                referenciaVinculada.set(referencia);
                var adaptador = new GestionEstadisticasMedicoAdaptador(
                        estadisticas, sesiones, Entorno::resolverMedico);
                return (referenciaSesion, filtro) -> {
                    int numeroConsulta = consultas.incrementAndGet();
                    ultimaReferenciaConsulta.set(referenciaSesion);
                    ultimoFiltro.set(filtro);
                    if (SwingUtilities.isEventDispatchThread()) {
                        consultaEnEdt.set(true);
                    }
                    if (numeroConsulta >= 2) {
                        segundaConsulta.countDown();
                    }
                    return adaptador.consultarEstadisticasMedico(referenciaSesion, filtro);
                };
            });
        }

        private void precargarDatos() {
            pacientes.guardar(new Paciente(
                    DNI_PACIENTE_DATOS,
                    "Paciente",
                    "CU11",
                    LocalDate.of(1980, 4, 12),
                    "600000001",
                    "paciente@example.test"));

            SolicitudPrueba rxUrgenteUno = guardarSolicitud(
                    "SOL-CU11-RX-1", "RX-CU11", Prioridad.URGENTE, SolicitudPrueba.REALIZADA);
            SolicitudPrueba rxUrgenteDos = guardarSolicitud(
                    "SOL-CU11-RX-2", "RX-CU11", Prioridad.URGENTE, SolicitudPrueba.REALIZADA);
            SolicitudPrueba tacPreferente = guardarSolicitud(
                    "SOL-CU11-TAC-1", "TAC-CU11", Prioridad.PREFERENTE, SolicitudPrueba.CITADA);
            SolicitudPrueba ecoOrdinaria = guardarSolicitud(
                    "SOL-CU11-ECO-1", "ECO-CU11", Prioridad.ORDINARIO, SolicitudPrueba.PENDIENTE_CITACION);
            SolicitudPrueba mamOrdinaria = guardarSolicitud(
                    "SOL-CU11-MAM-1", "MAM-CU11", Prioridad.ORDINARIO, SolicitudPrueba.PENDIENTE_CITACION);

            agregarCita(rxUrgenteUno, "CITA-CU11-RX-1", 2, EstadoCita.PROGRAMADA);
            agregarCita(rxUrgenteDos, "CITA-CU11-RX-2", 4, EstadoCita.PROGRAMADA);
            agregarCita(tacPreferente, "CITA-CU11-TAC-1", 3, EstadoCita.PROGRAMADA);
            agregarCita(mamOrdinaria, "CITA-CU11-MAM-1", 6, EstadoCita.CANCELADA);
            agregarRealizacion(rxUrgenteUno, "CITA-CU11-RX-1", "PRU-CU11-RX-1", 5);
            agregarRealizacion(rxUrgenteDos, "CITA-CU11-RX-2", "PRU-CU11-RX-2", 6);

            prescripciones.guardar(new PrescripcionSeguimiento(
                    "SEG-CU11-RX-1",
                    DNI_PACIENTE_DATOS,
                    ID_MEDICO,
                    "RX-CU11",
                    "Control radiológico",
                    "Seguimiento periódico",
                    Prioridad.URGENTE,
                    LocalDate.now().minusDays(1),
                    1,
                    UnidadPeriodicidad.DIAS,
                    2));
        }

        private SolicitudPrueba guardarSolicitud(
                String id, String codigo, Prioridad prioridad, String estado) {
            SolicitudPrueba solicitud = new SolicitudPrueba(
                    id,
                    DNI_PACIENTE_DATOS,
                    ID_MEDICO,
                    codigo,
                    "Indicación clínica CU11",
                    "Solicitud de integración",
                    prioridad);
            solicitud.setEstado(estado);
            return solicitudes.guardar(solicitud);
        }

        private void agregarCita(
                SolicitudPrueba solicitud, String idCita, int dias, EstadoCita estado) {
            Cita cita = new Cita(
                    idCita,
                    DNI_PACIENTE_DATOS,
                    solicitud.getFechaSolicitud().plusDays(dias),
                    solicitud.getCodigoTipoPrueba(),
                    solicitud.getIdSolicitud(),
                    "HUECO-" + idCita);
            cita.setEstado(estado);
            citas.guardar(cita);
        }

        private void agregarRealizacion(
                SolicitudPrueba solicitud, String idCita, String idPrueba, int dias) {
            TipoPruebaCatalogo tipo = tipos.get(solicitud.getCodigoTipoPrueba());
            realizaciones.insertar(PruebaRealizada.registrar(
                    idPrueba,
                    DNI_PACIENTE_DATOS,
                    tipo.modalidad(),
                    "Realización sintética CU11",
                    solicitud.getFechaSolicitud().plusDays(dias),
                    idCita,
                    solicitud.getIdSolicitud(),
                    ID_MEDICO,
                    solicitud.getCodigoTipoPrueba(),
                    null));
        }

        private static Rol autenticar(String dni, String clave) {
            if (!CLAVE.equals(clave)) {
                return null;
            }
            return switch (dni) {
                case DNI_MEDICO -> Rol.MEDICO;
                case DNI_ADMINISTRATIVO -> Rol.ADMINISTRATIVO;
                case DNI_PACIENTE -> Rol.PACIENTE;
                default -> null;
            };
        }

        private static Optional<String> resolverMedico(String dni) {
            return DNI_MEDICO.equals(dni) ? Optional.of(ID_MEDICO) : Optional.empty();
        }
    }
}
