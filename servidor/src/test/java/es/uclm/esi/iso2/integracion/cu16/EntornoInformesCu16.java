package es.uclm.esi.iso2.integracion.cu16;

import static es.uclm.esi.iso2.contratos.PrioridadDto.ORDINARIO;
import static es.uclm.esi.iso2.contratos.PrioridadDto.PREFERENTE;
import static es.uclm.esi.iso2.contratos.PrioridadDto.URGENTE;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRATIVO;
import static es.uclm.esi.iso2.contratos.Rol.MEDICO;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.IntStream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

final class EntornoInformesCu16 {
    static final String ABRIR = "Generar informes operativos";
    static final String DENEGADO = "No tienes acceso a los informes operativos";
    static final String ERROR = "No se han podido consultar los informes operativos";
    static final String MEDICO_AGENDA = "MED-001";
    static final List<String> AVISOS = List.of("No hay datos de ocupación",
            "No hay datos de disponibilidad de fechas", "No hay cancelaciones registradas");
    static final FiltroInformeOperativoDto FILTRO = new FiltroInformeOperativoDto();
    private static final String PACIENTE = "PAC-CU16-SWING";
    private static final LocalDate DIA = LocalDate.of(2030, 4, 16);
    private static final Map<String, TipoPruebaCatalogo> TIPOS = Map.of(
            "RADIOGRAFIA", new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografía de prueba"),
            "ECO", new TipoPruebaCatalogo(ModalidadPrueba.ECOGRAFIA, "Ecografía de prueba"));

    final ComposicionCitasAdministrativas.ConInformesOperativos servidor =
            ComposicionCitasAdministrativas.enMemoriaConInformesOperativos(
                    () -> Optional.of(MEDICO_AGENDA), TIPOS::containsKey, new ProveedorSSOMock(), semilla());
    final Cliente cliente = new Cliente(servidor.sesiones(), servidor::informesOperativos);
    private final ComposicionCitasAdministrativas administrativa = servidor.administrativa();

    void prepararTresBloques() {
        altaPaciente();
        var realizada = administrativa.citas().asignarCita(solicitar("RADIOGRAFIA", URGENTE),
                habilitar(MEDICO_AGENDA, 8));
        var cancelada = administrativa.citas().asignarCita(solicitar("RADIOGRAFIA", URGENTE),
                habilitar(MEDICO_AGENDA, 9));
        administrativa.citas().asignarCita(solicitar("ECO", PREFERENTE), habilitar("MED-002", 8));
        solicitar("ECO", ORDINARIO);
        administrativa.agendas().bloquearHuecoAgenda(habilitar(MEDICO_AGENDA, 10), "Mantenimiento de prueba");
        var reloj = Clock.fixed(Instant.parse("2030-04-16T06:30:00Z"), ZoneId.of("Europe/Madrid"));
        var referenciaMedica = abrir(servidor.sesiones(), MEDICO).referencia();
        try {
            servidor.conRealizacionPruebas(
                    login -> credencial(MEDICO).login().equals(login) ? Optional.of(MEDICO_AGENDA) : Optional.empty(),
                    codigo -> Optional.ofNullable(TIPOS.get(codigo)), reloj)
                    .realizacionPruebas(referenciaMedica)
                    .registrarRealizacion(new DatosRealizacionPruebaDto(
                            realizada.idCita(), realizada.idHueco(), realizada.fecha(), null));
        } finally {
            servidor.sesiones().cerrarSesion(referenciaMedica);
        }
        administrativa.citas().cancelarCita(cancelada.idCita());
    }

    void prepararSolicitudPendiente() {
        altaPaciente();
        solicitar("ECO", ORDINARIO);
    }

    void prepararHuecoLibre() {
        habilitar(MEDICO_AGENDA, 8);
    }

    private void altaPaciente() {
        administrativa.pacientes().darAltaPaciente(PACIENTE, new DatosPacienteDto(
                "Paciente", "De prueba", LocalDate.of(1990, 2, 3), "600000001", "cu16@example.test"));
    }

    private String solicitar(String tipo, PrioridadDto prioridad) {
        return administrativa.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                PACIENTE, tipo, "Indicación ficticia", "Justificación CU16 Swing", prioridad)).idSolicitud();
    }

    private String habilitar(String medico, int hora) {
        return administrativa.agendas().habilitarHuecoAgenda(medico, DIA, LocalTime.of(hora, 0),
                LocalTime.of(hora, 15)).idHueco();
    }

    static SemillaSeguridad semilla() {
        return new SemillaSeguridad(List.of(Rol.values()).stream().map(rol -> {
            var login = credencial(rol).login();
            return new Identidad(new UUID(0, rol.ordinal() + 1).toString(), "Identidad de prueba " + rol,
                    login, true, true, rol, rol == Rol.PACIENTE ? login : null,
                    rol == MEDICO ? MEDICO_AGENDA : null, rol == ADMINISTRATIVO);
        }).toList());
    }

    static SesionAutenticadaDto abrir(GestionSesiones sesiones, Rol rol) {
        var credencial = credencial(rol);
        return sesiones.abrirSesion(credencial.login(), credencial.clave()).orElseThrow();
    }

    private static Credencial credencial(Rol rol) {
        return switch (rol) {
            case PACIENTE -> new Credencial("12345678A", "paciente123");
            case MEDICO -> new Credencial("87654321B", "medico123");
            case ADMINISTRATIVO -> new Credencial("11223344C", "administrativo123");
            case ADMINISTRADOR -> new Credencial("44332211D", "administrador123");
        };
    }

    private record Credencial(String login, String clave) { }

    record Consulta(String referencia, FiltroInformeOperativoDto filtro, boolean enEdt,
            InformeOperativoDto resultado, RuntimeException fallo) { }

    static final class Cliente {
        private final GestionSesiones sesiones;
        private final Function<String, GestionInformesOperativos> vincular;
        final AtomicReference<SesionAutenticadaDto> emitida = new AtomicReference<>();
        final Queue<String> vinculos = new ConcurrentLinkedQueue<>();
        final BlockingQueue<String> cierres = new LinkedBlockingQueue<>();
        final BlockingQueue<Consulta> consultas = new LinkedBlockingQueue<>();

        Cliente(GestionSesiones sesiones, Function<String, GestionInformesOperativos> vincular) {
            this.sesiones = sesiones;
            this.vincular = vincular;
        }

        Ui montar() throws Exception {
            var aplicacion = AplicacionCliente.conInformesOperativos(new GestionSesiones() {
                @Override
                public Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
                    var sesion = sesiones.abrirSesion(dni, clave);
                    sesion.ifPresent(emitida::set);
                    return sesion;
                }

                @Override
                public void cerrarSesion(String referencia) {
                    sesiones.cerrarSesion(referencia);
                    cierres.add(referencia);
                }
            }, referencia -> {
                var fachada = vincular.apply(referencia);
                vinculos.add(referencia);
                return filtro -> observar(fachada, referencia, filtro);
            });
            return edt(() -> {
                var crear = AplicacionCliente.class.getDeclaredMethod("crearNavegador");
                assertTrue(crear.trySetAccessible());
                var navegador = (NavegadorAplicacion) crear.invoke(aplicacion);
                return new Ui(navegador.getPanelPrincipal());
            });
        }

        private InformeOperativoDto observar(GestionInformesOperativos fachada, String referencia,
                FiltroInformeOperativoDto filtro) {
            boolean enEdt = SwingUtilities.isEventDispatchThread();
            try {
                var resultado = fachada.generarInforme(filtro);
                consultas.add(new Consulta(referencia, filtro, enEdt, resultado, null));
                return resultado;
            } catch (RuntimeException fallo) {
                consultas.add(new Consulta(referencia, filtro, enEdt, null, fallo));
                throw fallo;
            }
        }

        Consulta siguienteConsulta() throws InterruptedException {
            var consulta = consultas.poll(5, TimeUnit.SECONDS);
            assertNotNull(consulta, "La consulta no llegó a la fachada real");
            return consulta;
        }
    }

    record Estado(List<List<List<Object>>> filas, List<Boolean> avisos, String mensaje, boolean actualizar) { }

    static final class Ui {
        private final JPanel panel;
        private final VistaInicioSesion inicio;
        private final VistaInformesOperativos vista;
        private final List<JTable> tablas;
        private final JLabel mensaje;
        private final JButton actualizar;
        private final List<AtomicInteger> cambiosTablas;
        private final AtomicBoolean fueraDelEdt = new AtomicBoolean();
        private final AtomicBoolean cargo = new AtomicBoolean();

        Ui(JPanel panel) {
            this.panel = panel;
            inicio = componentes(panel, VistaInicioSesion.class).getFirst();
            vista = componentes(panel, VistaInformesOperativos.class).getFirst();
            tablas = List.of(tabla("Ocupación de agendas"), tabla("Disponibilidad de fechas para medir esperas"),
                    tabla("Cancelaciones"));
            mensaje = componentes(vista, JLabel.class).stream()
                    .filter(etiqueta -> "Estado de los informes operativos"
                            .equals(etiqueta.getAccessibleContext().getAccessibleName()))
                    .findFirst().orElseThrow();
            actualizar = boton(vista, "Actualizar");
            cambiosTablas = tablas.stream().map(tabla -> {
                var cambios = new AtomicInteger();
                tabla.getModel().addTableModelListener(evento -> {
                    cambios.incrementAndGet();
                    registrarHilo();
                });
                return cambios;
            }).toList();
            mensaje.addPropertyChangeListener("text", evento -> {
                registrarHilo();
                if ("Consultando informes operativos…".equals(evento.getNewValue())) {
                    cargo.set(true);
                }
            });
            actualizar.addPropertyChangeListener("enabled", evento -> registrarHilo());
        }

        void iniciar(Rol rol) throws Exception {
            var credencial = credencial(rol);
            edt(() -> {
                componentes(inicio, JTextField.class).stream()
                        .filter(campo -> !(campo instanceof JPasswordField)).findFirst().orElseThrow()
                        .setText(credencial.login());
                componentes(inicio, JPasswordField.class).getFirst().setText(credencial.clave());
                boton(inicio, "Iniciar sesión").doClick(0);
                return null;
            });
            esperar(() -> areaVisible(rol) && boton(inicio, "Iniciar sesión").isEnabled());
        }

        void consultar(String accion, String estado, boolean permiteActualizar) throws Exception {
            cargo.set(false);
            pulsar(accion);
            esperar(() -> vista.isVisible() && cargo.get()
                    && estado.equals(mensaje.getText()) && actualizar.isEnabled() == permiteActualizar);
        }

        void pulsar(String texto) throws Exception {
            edt(() -> {
                componentes(panel, JButton.class).stream().filter(boton -> texto.equals(boton.getText()) && visible(boton))
                        .findFirst().orElseThrow(() -> new AssertionError("Acción ausente: " + texto)).doClick(0);
                return null;
            });
        }

        void intentarEntradaOculta() throws Exception {
            edt(() -> {
                boton(panel, ABRIR).doClick(0);
                return null;
            });
        }

        boolean opcionVisible() throws Exception {
            return edt(() -> visible(boton(panel, ABRIR)));
        }

        boolean informeVisible() throws Exception {
            return edt(vista::isVisible);
        }

        boolean areaVisible(Rol rol) {
            return componentes(panel, JLabel.class).stream()
                    .anyMatch(etiqueta -> ("Área inicial: " + rol.name()).equals(etiqueta.getText()) && visible(etiqueta));
        }

        void esperarInicioHabilitado() throws Exception {
            esperar(() -> inicio.isVisible() && boton(inicio, "Iniciar sesión").isEnabled());
        }

        Estado estado() throws Exception {
            return edt(() -> {
                var filas = tablas.stream().map(tabla -> IntStream.range(0, tabla.getRowCount())
                        .mapToObj(fila -> IntStream.range(0, tabla.getColumnCount())
                                .mapToObj(columna -> tabla.getValueAt(fila, columna)).toList()).toList()).toList();
                var avisosVisibles = componentes(vista, JLabel.class).stream()
                        .filter(JLabel::isVisible).map(JLabel::getText).toList();
                return new Estado(filas, AVISOS.stream().map(avisosVisibles::contains).toList(), mensaje.getText(),
                        actualizar.isEnabled());
            });
        }

        boolean actualizoTresTablasEnEdt() {
            return !fueraDelEdt.get() && cambiosTablas.stream().allMatch(cambios -> cambios.get() > 0);
        }

        private void registrarHilo() {
            if (!SwingUtilities.isEventDispatchThread()) {
                fueraDelEdt.set(true);
            }
        }

        private JTable tabla(String nombre) {
            return componentes(vista, JTable.class).stream()
                    .filter(tabla -> nombre.equals(tabla.getAccessibleContext().getAccessibleName()))
                    .findFirst().orElseThrow();
        }

        private boolean visible(Component componente) {
            for (var actual = componente; actual != null; actual = actual.getParent()) {
                if (!actual.isVisible()) {
                    return false;
                }
                if (actual == panel) {
                    return true;
                }
            }
            return false;
        }
    }

    private static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(boton -> texto.equals(boton.getText()))
                .findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> componentes(Component nodo, Class<T> tipo) {
        var resultado = new ArrayList<T>();
        if (tipo.isInstance(nodo)) {
            resultado.add(tipo.cast(nodo));
        }
        if (nodo instanceof Container contenedor) {
            for (var hijo : contenedor.getComponents()) {
                resultado.addAll(componentes(hijo, tipo));
            }
        }
        return resultado;
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var completado = new CompletableFuture<Void>();
        var temporizador = edt(() -> {
            var reloj = new Timer(10, evento -> {
                try {
                    if (condicion.getAsBoolean()) {
                        completado.complete(null);
                    }
                } catch (RuntimeException | AssertionError fallo) {
                    completado.completeExceptionally(fallo);
                }
            });
            reloj.start();
            return reloj;
        });
        try {
            completado.get(5, TimeUnit.SECONDS);
        } finally {
            edt(() -> {
                temporizador.stop();
                return null;
            });
        }
    }

    static <T> T edt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        return tarea.get(5, TimeUnit.SECONDS);
    }
}
