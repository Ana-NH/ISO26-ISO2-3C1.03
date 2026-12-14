package es.uclm.esi.iso2.integracion.cu21;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

@Timeout(25)
class Cu21EstadisticasGlobalesSwingIntegracionTest {

    private static final String ABRIR =
            "Estadísticas globales";

    private static final String DENEGADO =
            "No tienes acceso a las estadísticas globales";

    private static final String MEDICO = "MED-001";

    private static final String PACIENTE = "PAC-CU21-SWING";

    private static final LocalDate DIA =
            LocalDate.of(2030, 4, 16);

    @Test
    void presentaEstadisticasRealesSinDatos()
            throws Exception {

        var entorno = new Entorno();

        var ui = entorno.montar();

        ui.iniciar(Rol.ADMINISTRADOR);
        ui.consultar(ABRIR, " ", true);

        edt(() -> {
            assertEquals(12, ui.resumen.getRowCount());

            for (int fila = 0; fila < 10; fila++) {
                assertEquals(0L,
                        ui.resumen.getValueAt(fila, 1));
            }

            assertEquals("0,00 %",
                    ui.resumen.getValueAt(10, 1));

            assertEquals("0,00 %",
                    ui.resumen.getValueAt(11, 1));

            assertEquals(0, ui.prioridades.getRowCount());
            assertEquals(0, ui.tipos.getRowCount());

            assertTrue(ui.avisoVisible(
                    "No hay datos registrados"));

            assertTrue(ui.avisoVisible(
                    "No hay solicitudes registradas"));

            assertTrue(ui.avisoVisible(
                    "No hay pruebas realizadas"));

            return null;
        });
    }

    @Test
    void presentaSolicitudesCitasYOcupacionReales()
            throws Exception {

        var entorno = new Entorno();

        entorno.altaPaciente();

        var solicitud = entorno.solicitar(
                PrioridadDto.URGENTE);

        var hueco = entorno.habilitar(8);

        entorno.servidor.administrativa()
                .citas().asignarCita(solicitud, hueco);

        entorno.solicitar(PrioridadDto.ORDINARIO);

        entorno.habilitar(9);

        var bloqueado = entorno.habilitar(10);

        entorno.servidor.administrativa()
                .agendas().bloquearHuecoAgenda(
                        bloqueado, "Mantenimiento de prueba");

        var ui = entorno.montar();

        ui.iniciar(Rol.ADMINISTRADOR);
        ui.consultar(ABRIR, " ", true);

        edt(() -> {
            assertEquals(2L,
                    ui.resumen.getValueAt(0, 1));

            assertEquals(1L,
                    ui.resumen.getValueAt(1, 1));

            assertEquals(1L,
                    ui.resumen.getValueAt(2, 1));

            assertEquals(0L,
                    ui.resumen.getValueAt(3, 1));

            assertEquals(1L,
                    ui.resumen.getValueAt(4, 1));

            assertEquals(0L,
                    ui.resumen.getValueAt(5, 1));

            assertEquals(0L,
                    ui.resumen.getValueAt(6, 1));

            assertEquals(1L,
                    ui.resumen.getValueAt(7, 1));

            assertEquals(1L,
                    ui.resumen.getValueAt(8, 1));

            assertEquals(1L,
                    ui.resumen.getValueAt(9, 1));

            assertEquals("50,00 %",
                    ui.resumen.getValueAt(10, 1));

            assertEquals("0,00 %",
                    ui.resumen.getValueAt(11, 1));

            assertEquals(2,
                    ui.prioridades.getRowCount());

            assertEquals("ORDINARIO",
                    ui.prioridades.getValueAt(0, 0));

            assertEquals(1L,
                    ui.prioridades.getValueAt(0, 1));

            assertEquals("URGENTE",
                    ui.prioridades.getValueAt(1, 0));

            assertEquals(1L,
                    ui.prioridades.getValueAt(1, 1));

            assertFalse(ui.avisoVisible(
                    "No hay datos registrados"));

            return null;
        });
    }

    @Test
    void actualizarReflejaCambiosRealesDelServidor()
            throws Exception {

        var entorno = new Entorno();

        entorno.altaPaciente();

        entorno.solicitar(PrioridadDto.ORDINARIO);

        var ui = entorno.montar();

        ui.iniciar(Rol.ADMINISTRADOR);
        ui.consultar(ABRIR, " ", true);

        assertEquals(1L, ui.totalSolicitudes());

        entorno.solicitar(PrioridadDto.URGENTE);

        ui.consultar("Actualizar", " ", true);

        assertEquals(2L, ui.totalSolicitudes());

        edt(() -> {
            assertEquals(2,
                    ui.prioridades.getRowCount());

            return null;
        });
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class,
            names = "ADMINISTRADOR",
            mode = EnumSource.Mode.EXCLUDE)
    void deniegaLaRutaRealYLaEntradaDesdeOtrosRoles(
            Rol rol) throws Exception {

        var entorno = new Entorno();

        var ui = entorno.montar();

        ui.iniciar(rol);

        edt(() -> {
            var opcion = boton(ui.panel, ABRIR);

            assertFalse(ui.visible(opcion));

            opcion.doClick(0);

            assertFalse(ui.vista.isVisible());

            return null;
        });

        var referencia =
                entorno.emitida.get().referencia();

        assertThrows(SecurityException.class,
                () -> entorno.servidor
                        .estadisticasGlobales(referencia)
                        .generarEstadisticas());
    }

    @Test
    void muestraDenegacionCuandoLaSesionEsRevocada()
            throws Exception {

        var entorno = new Entorno();

        entorno.altaPaciente();

        entorno.solicitar(PrioridadDto.URGENTE);

        var ui = entorno.montar();

        ui.iniciar(Rol.ADMINISTRADOR);
        ui.consultar(ABRIR, " ", true);

        assertEquals(1L, ui.totalSolicitudes());

        var referencia =
                entorno.emitida.get().referencia();

        entorno.servidor.sesiones()
                .cerrarSesion(referencia);

        ui.consultar("Actualizar", DENEGADO, false);

        edt(() -> {
            ui.comprobarLimpieza();

            assertEquals(DENEGADO,
                    ui.mensaje.getText());

            return null;
        });
    }

    @Test
    void vuelveYCierraSesionRevocandoLaFachada()
            throws Exception {

        var entorno = new Entorno();

        entorno.habilitar(8);

        var ui = entorno.montar();

        ui.iniciar(Rol.ADMINISTRADOR);

        var primera =
                entorno.emitida.get().referencia();

        var fachadaAnterior =
                entorno.servidor
                        .estadisticasGlobales(primera);

        ui.consultar(ABRIR, " ", true);

        ui.pulsar("Volver");

        edt(() -> {
            assertTrue(ui.areaVisible(
                    Rol.ADMINISTRADOR));

            assertFalse(ui.vista.isVisible());

            ui.comprobarLimpieza();

            return null;
        });

        ui.consultar(ABRIR, " ", true);

        assertEquals(1L,
                fachadaAnterior.generarEstadisticas()
                        .huecosDisponibles());

        ui.pulsar("Cerrar sesión");

        esperar(() -> ui.inicio.isVisible()
                && boton(ui.inicio,
                        "Iniciar sesión").isEnabled());

        assertThrows(SecurityException.class,
                fachadaAnterior::generarEstadisticas);

        edt(() -> {
            assertFalse(ui.vista.isVisible());

            assertFalse(ui.visible(
                    boton(ui.panel, ABRIR)));

            ui.comprobarLimpieza();

            return null;
        });

        ui.iniciar(Rol.ADMINISTRADOR);

        var segunda =
                entorno.emitida.get().referencia();

        assertNotEquals(primera, segunda);

        ui.consultar(ABRIR, " ", true);

        edt(() -> {
            assertEquals(1L,
                    ui.resumen.getValueAt(7, 1));

            return null;
        });
    }

    private static final class Entorno {

        private final AtomicReference<SesionAutenticadaDto>
                emitida = new AtomicReference<>();

        private final ComposicionCitasAdministrativas
                .ConEstadisticasGlobales servidor =
                ComposicionCitasAdministrativas
                        .enMemoriaConEstadisticasGlobales(
                                () -> Optional.of(MEDICO),
                                "TAC"::equals,
                                new ProveedorSSOMock(),
                                semilla());

        void altaPaciente() {
            servidor.administrativa()
                    .pacientes().darAltaPaciente(
                            PACIENTE,
                            new DatosPacienteDto(
                                    "Paciente",
                                    "De prueba",
                                    LocalDate.of(1990, 2, 3),
                                    "600000001",
                                    "cu21@example.test"));
        }

        String solicitar(PrioridadDto prioridad) {
            return servidor.administrativa()
                    .solicitudes()
                    .solicitarPruebaDiagnostica(
                            new DatosSolicitudPruebaDto(
                                    PACIENTE,
                                    "TAC",
                                    "Indicación ficticia",
                                    "Justificación CU21",
                                    prioridad))
                    .idSolicitud();
        }

        String habilitar(int hora) {
            return servidor.administrativa()
                    .agendas().habilitarHuecoAgenda(
                            MEDICO,
                            DIA,
                            LocalTime.of(hora, 0),
                            LocalTime.of(hora, 15))
                    .idHueco();
        }

        Ui montar() throws Exception {

            GestionSesiones sesiones =
                    new GestionSesiones() {

                @Override
                public Optional<SesionAutenticadaDto>
                        abrirSesion(String dni, String clave) {

                    var sesion = servidor.sesiones()
                            .abrirSesion(dni, clave);

                    sesion.ifPresent(emitida::set);

                    return sesion;
                }

                @Override
                public void cerrarSesion(String referencia) {
                    servidor.sesiones()
                            .cerrarSesion(referencia);
                }
            };

            var aplicacion =
                    AplicacionCliente.conEstadisticasGlobales(
                            sesiones,
                            servidor::estadisticasGlobales);

            return edt(() -> {
                var crear = AplicacionCliente.class
                        .getDeclaredMethod("crearNavegador");

                assertTrue(crear.trySetAccessible());

                var navegador = (NavegadorAplicacion)
                        crear.invoke(aplicacion);

                return new Ui(
                        navegador.getPanelPrincipal());
            });
        }
    }

    private static final class Ui {

        private final JPanel panel;

        private final VistaInicioSesion inicio;

        private final VistaEstadisticasGlobales vista;

        private final JTable resumen;

        private final JTable prioridades;

        private final JTable tipos;

        private final JLabel mensaje;

        Ui(JPanel panel) {
            this.panel = panel;

            inicio = componentes(
                    panel, VistaInicioSesion.class)
                    .getFirst();

            vista = componentes(
                    panel, VistaEstadisticasGlobales.class)
                    .getFirst();

            resumen = tabla("Resumen global");

            prioridades = tabla(
                    "Solicitudes por prioridad");

            tipos = tabla(
                    "Pruebas realizadas por tipo");

            mensaje = componentes(vista, JLabel.class)
                    .stream()
                    .filter(e ->
                            "Estado de las estadísticas globales"
                                    .equals(e.getAccessibleContext()
                                            .getAccessibleName()))
                    .findFirst()
                    .orElseThrow();
        }

        void iniciar(Rol rol) throws Exception {

            var credencial = credencial(rol);

            edt(() -> {
                componentes(inicio, JTextField.class)
                        .stream()
                        .filter(c ->
                                !(c instanceof JPasswordField))
                        .findFirst()
                        .orElseThrow()
                        .setText(credencial.login());

                componentes(inicio, JPasswordField.class)
                        .getFirst()
                        .setText(credencial.clave());

                boton(inicio, "Iniciar sesión")
                        .doClick(0);

                return null;
            });

            esperar(() -> areaVisible(rol)
                    && boton(inicio,
                            "Iniciar sesión").isEnabled());
        }

        void consultar(
                String accion,
                String estado,
                boolean actualizar) throws Exception {

            pulsar(accion);

            esperar(() -> vista.isVisible()
                    && estado.equals(mensaje.getText())
                    && boton(vista, "Actualizar")
                            .isEnabled() == actualizar);
        }

        void pulsar(String texto) throws Exception {

            edt(() -> {
                componentes(panel, JButton.class)
                        .stream()
                        .filter(b ->
                                texto.equals(b.getText())
                                        && visible(b))
                        .findFirst()
                        .orElseThrow()
                        .doClick(0);

                return null;
            });
        }

        Object totalSolicitudes() throws Exception {
            return edt(() ->
                    resumen.getValueAt(0, 1));
        }

        boolean areaVisible(Rol rol) {
            return componentes(panel, JLabel.class)
                    .stream()
                    .anyMatch(e ->
                            ("Área inicial: " + rol.name())
                                    .equals(e.getText())
                                    && visible(e));
        }

        boolean avisoVisible(String texto) {
            return componentes(vista, JLabel.class)
                    .stream()
                    .anyMatch(e ->
                            texto.equals(e.getText())
                                    && e.isVisible());
        }

        void comprobarLimpieza() {
            assertEquals(0, resumen.getRowCount());
            assertEquals(0, prioridades.getRowCount());
            assertEquals(0, tipos.getRowCount());

            assertFalse(boton(vista,
                    "Actualizar").isEnabled());
        }

        JTable tabla(String nombre) {
            return componentes(vista, JTable.class)
                    .stream()
                    .filter(t -> nombre.equals(
                            t.getAccessibleContext()
                                    .getAccessibleName()))
                    .findFirst()
                    .orElseThrow();
        }

        boolean visible(Component componente) {
            for (var actual = componente;
                    actual != null;
                    actual = actual.getParent()) {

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

    private static SemillaSeguridad semilla() {

        return new SemillaSeguridad(
                List.of(Rol.values())
                        .stream()
                        .map(rol -> {
                            var login =
                                    credencial(rol).login();

                            return new Identidad(
                                    new UUID(
                                            0,
                                            rol.ordinal() + 1)
                                            .toString(),
                                    "Identidad de prueba " + rol,
                                    login,
                                    true,
                                    true,
                                    rol,
                                    rol == Rol.PACIENTE
                                            ? login : null,
                                    rol == Rol.MEDICO
                                            ? MEDICO : null,
                                    rol == Rol.ADMINISTRATIVO);
                        })
                        .toList());
    }

    private static Credencial credencial(Rol rol) {

        return switch (rol) {
            case PACIENTE ->
                    new Credencial(
                            "12345678A", "paciente123");

            case MEDICO ->
                    new Credencial(
                            "87654321B", "medico123");

            case ADMINISTRATIVO ->
                    new Credencial(
                            "11223344C", "administrativo123");

            case ADMINISTRADOR ->
                    new Credencial(
                            "44332211D", "administrador123");
        };
    }

    private record Credencial(
            String login,
            String clave) {
    }

    private static JButton boton(
            Component raiz, String texto) {

        return componentes(raiz, JButton.class)
                .stream()
                .filter(b -> texto.equals(b.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static <T extends Component>
            List<T> componentes(
                    Component nodo, Class<T> tipo) {

        var resultado = new ArrayList<T>();

        if (tipo.isInstance(nodo)) {
            resultado.add(tipo.cast(nodo));
        }

        if (nodo instanceof Container contenedor) {
            for (var hijo : contenedor.getComponents()) {
                resultado.addAll(
                        componentes(hijo, tipo));
            }
        }

        return resultado;
    }

    private static void esperar(
            BooleanSupplier condicion) throws Exception {

        var completado =
                new CompletableFuture<Void>();

        var temporizador = edt(() -> {
            var reloj = new Timer(10, evento -> {
                try {
                    if (condicion.getAsBoolean()) {
                        completado.complete(null);
                    }
                } catch (RuntimeException
                        | AssertionError fallo) {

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

    private static <T> T edt(Callable<T> accion)
            throws Exception {

        var tarea = new FutureTask<>(accion);

        SwingUtilities.invokeLater(tarea);

        return tarea.get(5, TimeUnit.SECONDS);
    }
}