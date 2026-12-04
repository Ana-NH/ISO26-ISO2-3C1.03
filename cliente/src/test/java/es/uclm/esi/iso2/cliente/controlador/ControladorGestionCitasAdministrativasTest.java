package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import javax.swing.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;

class ControladorGestionCitasAdministrativasTest {
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private static final SolicitudPendienteDto SOLICITUD =
            new SolicitudPendienteDto("S", "D", "M", "RX", PrioridadDto.ORDINARIO, FECHA.atStartOfDay());
    private static final CitaDto CITA =
            new CitaDto("C", "D", "S", "A", FECHA.atStartOfDay(), "RX", EstadoCitaDto.PROGRAMADA);
    private static final HuecoAgendaDto HUECO =
            new HuecoAgendaDto("H", "M", FECHA, FECHA.atStartOfDay().toLocalTime(),
                    FECHA.atTime(1, 0).toLocalTime(), EstadoHuecoDto.DISPONIBLE);
    private static final String[] REF = {"A,false,false", "A,true,true", "R,false,true",
            "R,true,false", "C,false,false", "C,true,true"};
    private static final String[] CON = {"P,D,false", "H,D,true", "P,V,true", "H,V,false",
            "P,R,false", "H,R,true", "P,T,true", "H,T,false"};

    private final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(new SesionUsuario(Rol.ADMINISTRATIVO));
    private final Servicio servicio = new Servicio();
    private VistaGestionCitasAdministrativas vista;
    private ControladorGestionCitasAdministrativas controlador;
    private Predicate<CitaDto> confirmar = cita -> true;

    @BeforeEach
    void iniciar() throws Exception {
        edt(() -> {
            vista = new VistaGestionCitasAdministrativas(cita -> confirmar.test(cita));
            controlador = new ControladorGestionCitasAdministrativas(vista, servicio,
                    () -> Optional.ofNullable(sesion.get()));
            controlador.activar();
        });
    }

    @Test
    void matricesCubrenTodosLosPares() {
        verificarPares(REF, 6, 6, 4);
        verificarPares(CON, 8, 4, 8);
    }

    private static void verificarPares(String[] filas, int... esperados) {
        int par = 0;
        for (int i = 0; i < 3; i++) {
            for (int j = i + 1; j < 3; j++) {
                var pares = new HashSet<List<String>>();
                for (String fila : filas) {
                    String[] valores = fila.split(",");
                    pares.add(List.of(valores[i], valores[j]));
                }
                assertEquals(esperados[par++], pares.size());
            }
        }
    }

    static List<String> filasRef() { return List.of(REF); }
    static List<String> filasCon() { return List.of(CON); }

    @ParameterizedTest(name = "PW-REF-{index} {0}")
    @org.junit.jupiter.params.provider.MethodSource("filasRef")
    void refrescosIndependientes(String fila) throws Exception {
        String[] valores = fila.split(",");
        boolean fallaPaciente = Boolean.parseBoolean(valores[1]);
        boolean fallaAgenda = Boolean.parseBoolean(valores[2]);
        consultar(true);
        servicio.fallaPaciente = fallaPaciente;
        servicio.fallaAgenda = fallaAgenda;
        escribir(valores[0]);
        esperar(() -> boton("Buscar por DNI").isEnabled());
        edt(() -> {
            assertEquals(fallaPaciente ? 0 : 1, tabla(1).getRowCount());
            assertEquals(fallaAgenda ? 0 : 1, tabla(2).getRowCount());
            assertEquals(-1, tabla(1).getSelectedRow());
            assertEquals(-1, tabla(2).getSelectedRow());
            assertTrue(mensaje(switch (valores[0]) {
                case "A" -> "Cita asignada.";
                case "R" -> "Cita reprogramada.";
                default -> "Cita cancelada.";
            }));
            assertEquals(fallaPaciente, mensaje("Vuelva a consultar las solicitudes"));
            assertEquals(fallaAgenda, mensaje("Vuelva a consultar los huecos"));
        });
        assertEquals(1, servicio.escrituras.get());
        assertEquals(2, servicio.consultasPaciente.get());
        assertEquals(2, servicio.consultasAgenda.get());
    }

    @ParameterizedTest(name = "PW-CON-{index} {0}")
    @org.junit.jupiter.params.provider.MethodSource("filasCon")
    void consultaYContexto(String fila) throws Exception {
        String[] valores = fila.split(",");
        boolean paciente = valores[0].equals("P");
        boolean obsoleto = Boolean.parseBoolean(valores[2]);
        servicio.resultado = valores[1];
        servicio.bloquear = obsoleto;
        try {
            edt(() -> lanzarConsulta(paciente));
            if (obsoleto) {
                assertTrue(servicio.entrada.await(5, TimeUnit.SECONDS));
                edt(() -> {
                    if (paciente) {
                        sesion.set(new SesionUsuario(Rol.ADMINISTRATIVO));
                    } else {
                        controlador.desactivar();
                    }
                    controlador.activar();
                });
            }
        } finally {
            servicio.liberar.countDown();
        }
        esperar(() -> boton("Buscar por DNI").isEnabled());
        edt(() -> {
            assertEquals(!obsoleto && valores[1].equals("D") ? 1 : 0, tabla(paciente ? 1 : 2).getRowCount());
            if (obsoleto) {
                assertTrue(componentes(vista, JLabel.class).getLast().getText().isBlank());
            } else {
                assertTrue(mensaje(switch (valores[1]) {
                    case "D" -> "Citas: 1";
                    case "V" -> "Huecos disponibles: 0";
                    case "R" -> "consulta fue rechazada";
                    default -> "No se pudo completar";
                }));
            }
        });
    }

    @ParameterizedTest(name = "ESC sin selección {0}")
    @ValueSource(strings = {"A-solicitud", "A-hueco", "R-cita", "R-hueco", "C-cita"})
    void cadaSeleccionEsNecesaria(String caso) throws Exception {
        consultar(true);
        edt(() -> {
            confirmar = cita -> fail("No debe solicitar confirmación sin una cita seleccionada");
            if (!caso.endsWith("solicitud")) tabla(0).setRowSelectionInterval(0, 0);
            if (!caso.endsWith("cita")) tabla(1).setRowSelectionInterval(0, 0);
            if (!caso.endsWith("hueco")) tabla(2).setRowSelectionInterval(0, 0);
            var boton = boton(nombreAccion(caso.substring(0, 1)));
            assertFalse(boton.isEnabled());
            // Invoca también el listener para comprobar la defensa del controlador.
            for (var listener : boton.getActionListeners()) {
                listener.actionPerformed(new java.awt.event.ActionEvent(boton, 0, caso));
            }
            assertTrue(boton("Buscar por DNI").isEnabled());
        });
        assertEquals(0, servicio.escrituras.get());
    }

    @ParameterizedTest(name = "ASI escritura obsoleta por {0}")
    @ValueSource(strings = {"sesión", "salida", "sesión sin reentrada"})
    void descartaEscrituraPendienteYBloqueaSegundaOperacion(String causa) throws Exception {
        consultar(true);
        servicio.bloquearEscritura = true;
        try {
            escribir("A");
            assertTrue(servicio.entrada.await(5, TimeUnit.SECONDS));
            edt(() -> {
                assertFalse(boton("Buscar huecos").isEnabled());
                if (causa.startsWith("sesión")) {
                    sesion.set(new SesionUsuario(Rol.ADMINISTRATIVO));
                } else {
                    controlador.desactivar();
                }
                if (!causa.equals("sesión sin reentrada")) {
                    controlador.activar();
                }
                assertFalse(boton("Buscar por DNI").isEnabled());
                boton("Buscar por DNI").doClick(0);
            });
        } finally {
            servicio.liberar.countDown();
        }
        if (causa.equals("sesión sin reentrada")) {
            esperar(() -> mensaje("Se requiere una sesión"));
            edt(controlador::activar);
        }
        esperar(() -> boton("Buscar por DNI").isEnabled());
        edt(() -> {
            assertEquals(0, tabla(1).getRowCount());
            assertEquals(0, tabla(2).getRowCount());
            assertFalse(mensaje("Cita asignada."));
        });
        assertEquals(1, servicio.escrituras.get());
        assertEquals(2, servicio.consultasPaciente.get());
    }

    @ParameterizedTest
    @CsvSource({"A,R", "A,T", "R,R", "R,T", "C,R", "C,T"})
    void escErrDistingueRechazoDeFallo(String operacion, String resultado) throws Exception {
        consultar(true);
        servicio.errorEscritura = resultado;
        escribir(operacion);
        esperar(() -> boton("Buscar por DNI").isEnabled());
        edt(() -> {
            assertTrue(mensaje(resultado.equals("R") ? "operación fue rechazada" : "No se pudo confirmar"));
            assertEquals(0, tabla(1).getRowCount());
            assertEquals(0, tabla(2).getRowCount());
        });
        assertEquals(1, servicio.escrituras.get());
        assertEquals(1, servicio.consultasPaciente.get());
        assertEquals(1, servicio.consultasAgenda.get());
    }

    @Test
    void vis01LimpiaMensajeYSeleccionAlCambiarDni() throws Exception {
        consultar(false);
        edt(() -> {
            tabla(1).setRowSelectionInterval(0, 0);
            assertTrue(mensaje("Citas: 1"));
            campo(0).setText("OTRO");
            assertEquals(0, tabla(0).getRowCount());
            assertEquals(0, tabla(1).getRowCount());
            assertEquals(-1, tabla(1).getSelectedRow());
            assertFalse(mensaje("Citas: 1"));
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void vis01VinculaPrimeraYUltimaFilaConSusIdentificadores(int fila) throws Exception {
        servicio.varios = true;
        consultar(true);
        edt(() -> {
            tabla(0).setRowSelectionInterval(fila, fila);
            tabla(2).setRowSelectionInterval(fila, fila);
            boton("Asignar cita").doClick(0);
        });
        esperar(() -> boton("Buscar por DNI").isEnabled());
        assertEquals(fila == 0 ? List.of("S", "H") : List.of("S2", "H2"), servicio.idsAsignacion.get());
        assertEquals(1, servicio.escrituras.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"rechazo", "contexto"})
    void escCNoCancelaSinConfirmacionVigente(String caso) throws Exception {
        consultar(false);
        edt(() -> confirmar = cita -> {
            assertEquals(CITA, cita);
            if (caso.equals("contexto")) {
                controlador.desactivar();
                return true;
            }
            return false;
        });
        escribir("C");
        assertEquals(0, servicio.escrituras.get());
        edt(() -> assertEquals(caso.equals("rechazo") ? 1 : 0, tabla(1).getRowCount()));
    }

    @Test
    void ref01CancelaSinAgendaPrevia() throws Exception {
        consultar(false);
        escribir("C");
        esperar(() -> boton("Buscar por DNI").isEnabled());
        edt(() -> {
            assertEquals(EstadoCitaDto.CANCELADA, tabla(1).getValueAt(0, 4));
            assertFalse(mensaje("Vuelva a consultar los huecos"));
        });
        assertEquals(0, servicio.consultasAgenda.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "29/02/2028", "2027-02-29"})
    void val01NoConsultaFechaInvalida(String fecha) throws Exception {
        edt(() -> {
            campo(1).setText("M");
            campo(2).setText(fecha);
            boton("Buscar huecos").doClick(0);
            assertTrue(mensaje("fecha válida"));
        });
        assertEquals(0, servicio.consultasAgenda.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void val01NoConsultaIdentificadoresVacios(String id) throws Exception {
        edt(() -> {
            campo(0).setText(id);
            boton("Buscar por DNI").doClick(0);
            assertTrue(mensaje("Introduzca el DNI"));
            campo(1).setText(id);
            boton("Buscar huecos").doClick(0);
            assertTrue(mensaje("Introduzca el ID"));
        });
        assertEquals(0, servicio.consultasPaciente.get());
        assertEquals(0, servicio.consultasAgenda.get());
    }

    private void consultar(boolean agenda) throws Exception {
        edt(() -> lanzarConsulta(true));
        esperar(() -> boton("Buscar por DNI").isEnabled());
        if (agenda) {
            edt(() -> lanzarConsulta(false));
            esperar(() -> boton("Buscar huecos").isEnabled());
        }
    }

    private void lanzarConsulta(boolean paciente) {
        if (paciente) {
            campo(0).setText(" D ");
            boton("Buscar por DNI").doClick(0);
        } else {
            campo(1).setText(" M ");
            campo(2).setText(FECHA.toString());
            boton("Buscar huecos").doClick(0);
        }
    }

    private void escribir(String operacion) throws Exception {
        edt(() -> {
            tabla(0).setRowSelectionInterval(0, 0);
            tabla(1).setRowSelectionInterval(0, 0);
            if (!operacion.equals("C")) tabla(2).setRowSelectionInterval(0, 0);
            boton(nombreAccion(operacion)).doClick(0);
        });
    }

    private static String nombreAccion(String operacion) {
        return switch (operacion) {
            case "A" -> "Asignar cita";
            case "R" -> "Reprogramar cita";
            default -> "Cancelar cita";
        };
    }

    private JButton boton(String texto) {
        return componentes(vista, JButton.class).stream().filter(b -> b.getText().equals(texto)).findFirst().orElseThrow();
    }

    private JTextField campo(int indice) { return componentes(vista, JTextField.class).get(indice); }
    private JTable tabla(int indice) { return componentes(vista, JTable.class).get(indice); }
    private boolean mensaje(String texto) {
        return componentes(vista, JLabel.class).stream().anyMatch(l -> l.getText().contains(texto));
    }

    private static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo) {
        List<T> resultado = new ArrayList<>();
        if (tipo.isInstance(raiz)) resultado.add(tipo.cast(raiz));
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) resultado.addAll(componentes(hijo, tipo));
        }
        return resultado;
    }

    private static void edt(Runnable tarea) throws Exception { SwingUtilities.invokeAndWait(tarea); }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        Timer timer = new Timer(10, e -> {
            if (condicion.getAsBoolean()) listo.countDown();
        });
        edt(timer::start);
        try {
            assertTrue(listo.await(5, TimeUnit.SECONDS), "El SwingWorker no completó la operación");
        } finally {
            edt(timer::stop);
        }
    }

    private static final class Servicio implements GestionCitasAdministrativas {
        final AtomicInteger escrituras = new AtomicInteger();
        final AtomicInteger consultasPaciente = new AtomicInteger();
        final AtomicInteger consultasAgenda = new AtomicInteger();
        final AtomicReference<List<String>> idsAsignacion = new AtomicReference<>();
        final CountDownLatch entrada = new CountDownLatch(1);
        final CountDownLatch liberar = new CountDownLatch(1);
        volatile boolean fallaPaciente;
        volatile boolean fallaAgenda;
        volatile boolean bloquear;
        volatile boolean bloquearEscritura;
        volatile boolean varios;
        volatile String resultado = "D";
        volatile String errorEscritura = "D";
        private CitaDto cita = CITA;

        @Override public List<SolicitudPendienteDto> consultarSolicitudesPendientes(String dni) {
            assertEquals("D", dni);
            consultasPaciente.incrementAndGet();
            if (fallaPaciente) throw new IllegalStateException();
            consultar();
            if (varios) {
                return List.of(SOLICITUD, new SolicitudPendienteDto("S2", "D", "M", "RX",
                        PrioridadDto.ORDINARIO, FECHA.atStartOfDay()));
            }
            return resultado.equals("V") ? List.of() : List.of(SOLICITUD);
        }

        @Override public List<CitaDto> consultarCitasPorPaciente(String dni) {
            assertEquals("D", dni);
            return resultado.equals("V") ? List.of() : List.of(cita);
        }

        @Override public List<HuecoAgendaDto> consultarHuecosDisponibles(String medico, LocalDate fecha) {
            assertEquals("M", medico);
            assertEquals(FECHA, fecha);
            consultasAgenda.incrementAndGet();
            if (fallaAgenda) throw new IllegalStateException();
            consultar();
            if (varios) {
                return List.of(HUECO, new HuecoAgendaDto("H2", "M", FECHA,
                        HUECO.horaInicio().plusHours(1), HUECO.horaFin().plusHours(1), EstadoHuecoDto.DISPONIBLE));
            }
            return resultado.equals("V") ? List.of() : List.of(HUECO);
        }

        private void consultar() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            if (bloquear) esperarLiberacion();
            fallar(resultado);
        }

        private void esperarLiberacion() {
            entrada.countDown();
            try {
                assertTrue(liberar.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        }

        @Override public CitaDto asignarCita(String id, String hueco) {
            idsAsignacion.set(List.of(id, hueco));
            if (!varios) {
                assertEquals(List.of("S", "H"), idsAsignacion.get());
            }
            return escribir();
        }

        @Override public CitaDto reprogramarCita(String id, String hueco) {
            assertEquals("C", id);
            assertEquals("H", hueco);
            return escribir();
        }

        @Override public CitaDto cancelarCita(String id) {
            assertEquals("C", id);
            escribir();
            cita = new CitaDto("C", "D", "S", "A", FECHA.atStartOfDay(), "RX", EstadoCitaDto.CANCELADA);
            return cita;
        }

        private CitaDto escribir() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            escrituras.incrementAndGet();
            if (bloquearEscritura) esperarLiberacion();
            fallar(errorEscritura);
            return cita;
        }

        private static void fallar(String resultado) {
            if (resultado.equals("R")) throw new IllegalArgumentException();
            if (resultado.equals("T")) throw new IllegalStateException();
        }
    }
}
