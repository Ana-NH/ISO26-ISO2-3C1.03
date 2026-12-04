
package es.uclm.esi.iso2.cliente.controlador;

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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorGestionAgendasTest {

    private static final String MEDICO = "MED-101";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 4);

    private static final HuecoAgendaDto HUECO =
            new HuecoAgendaDto(
                    "H-001", MEDICO, FECHA,
                    LocalTime.of(9, 0),
                    LocalTime.of(9, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private VistaGestionAgendas vista;
    private ControladorGestionAgendas controlador;
    private ServicioControlado servicio;

    private AtomicReference<SesionUsuario> sesion;

    @BeforeEach
    void preparar() throws Exception {

        servicio = new ServicioControlado();

        sesion = new AtomicReference<>(
                new SesionUsuario(Rol.ADMINISTRATIVO));

        enEdt(() -> {
            vista = new VistaGestionAgendas();

            controlador = new ControladorGestionAgendas(
                    vista,
                    servicio,
                    () -> Optional.ofNullable(sesion.get()));

            controlador.activar();
        });
    }

    // ==================================================
    // CONSULTA: CPC01-CPC15
    // ==================================================

    static Stream<Arguments> combinacionesConsulta() {

        String[] medicos = {
                "", "   ", MEDICO
        };

        String[] fechas = {
                "", "   ", "04/12/2026",
                "2026-02-30", "2026-12-04"
        };

        List<Arguments> casos = new ArrayList<>();

        int numero = 1;

        for (int m = 0; m < medicos.length; m++) {
            for (int f = 0; f < fechas.length; f++) {

                casos.add(Arguments.of(
                        String.format("CPC%02d", numero++),
                        medicos[m],
                        fechas[f],
                        m == 2 && f == 4));
            }
        }

        return casos.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("combinacionesConsulta")
    void consultaEachUsePairwise(
            String caso,
            String medico,
            String fecha,
            boolean valido) throws Exception {

        enEdt(() -> {
            campos().get(0).setText(medico);
            campos().get(1).setText(fecha);

            boton("Consultar agenda").doClick(0);
        });

        esperarFinOperacion();

        enEdt(() -> {

            if (valido) {

                assertEquals(1, servicio.consultas.get());

                assertEquals(MEDICO, servicio.ultimoMedico);
                assertEquals(FECHA, servicio.ultimaFecha);

                assertEquals(1, tabla().getRowCount());

                assertEquals("H-001",
                        tabla().getValueAt(0, 0));

                comprobarMensaje(
                        "Agenda consultada correctamente.");

            } else {

                assertEquals(0, servicio.consultas.get());
                assertEquals(0, tabla().getRowCount());

                if (medico.isBlank()) {

                    comprobarMensaje(
                            "Introduzca el identificador del médico.");

                } else {

                    comprobarMensaje(
                            "Introduzca una fecha válida con formato AAAA-MM-DD.");
                }
            }

            assertTrue(boton("Consultar agenda").isEnabled());
        });
    }

    // ==================================================
    // CONSULTA: CPC16-CPC21
    // ==================================================

    @Test
    void cpc16ConsultaAgendaVacia() throws Exception {

        servicio.huecos = List.of();

        ejecutarConsulta();

        enEdt(() -> {
            assertEquals(1, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "No hay huecos para el médico y la fecha indicados.");
        });
    }

    @Test
    void cpc17ConsultaRechazada() throws Exception {

        servicio.errorConsulta =
                new IllegalArgumentException("Datos incorrectos");

        ejecutarConsulta();

        enEdt(() -> {
            assertEquals(1, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "La consulta fue rechazada. Revise los datos.");
        });
    }

    @Test
    void cpc18ErrorTecnicoConsulta() throws Exception {

        servicio.errorConsulta =
                new IllegalStateException("Error técnico");

        ejecutarConsulta();

        enEdt(() -> {
            assertEquals(1, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "No se pudo completar la consulta. Inténtelo más tarde.");

            assertTrue(boton("Consultar agenda").isEnabled());
        });
    }

    @Test
    void cpc19RecortaIdentificador() throws Exception {

        enEdt(() -> {
            rellenar("  MED-101  ",
                    FECHA.toString(), "09:00", "09:30");

            boton("Consultar agenda").doClick(0);
        });

        esperarFinOperacion();

        assertEquals(MEDICO, servicio.ultimoMedico);
        assertEquals(1, servicio.consultas.get());
    }

    @Test
    void cpc20SustituyeAgendaAnterior() throws Exception {

        consultarAgendaValida();

        HuecoAgendaDto otroHueco = new HuecoAgendaDto(
                "H-002", "MED-102", FECHA,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                EstadoHuecoDto.BLOQUEADO);

        servicio.huecos = List.of(otroHueco);

        enEdt(() -> {
            campos().get(0).setText("MED-102");
            boton("Consultar agenda").doClick(0);
        });

        esperarFinOperacion();

        enEdt(() -> {
            assertEquals(2, servicio.consultas.get());
            assertEquals("MED-102", servicio.ultimoMedico);
            assertEquals(1, tabla().getRowCount());
            assertEquals("H-002", tabla().getValueAt(0, 0));
        });
    }

    @Test
    void cpc21ConsultaInvalidaLimpiaAgenda() throws Exception {

        consultarAgendaValida();

        enEdt(() -> {
            campos().get(1).setText("2026-02-30");

            boton("Consultar agenda").doClick(0);

            assertEquals(1, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "Introduzca una fecha válida con formato AAAA-MM-DD.");
        });
    }

    // ==================================================
    // HABILITACIÓN: CPP01-CPP08 PAIRWISE
    // ==================================================

    static Stream<Arguments> combinacionesHabilitacion() {

        return Stream.of(
                Arguments.of("CPP01", true, true, true, true),
                Arguments.of("CPP02", true, true, false, false),
                Arguments.of("CPP03", true, false, true, false),
                Arguments.of("CPP04", true, false, false, true),
                Arguments.of("CPP05", false, true, true, false),
                Arguments.of("CPP06", false, true, false, true),
                Arguments.of("CPP07", false, false, true, true),
                Arguments.of("CPP08", false, false, false, false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("combinacionesHabilitacion")
    void habilitacionPairwise(
            String caso,
            boolean medicoValido,
            boolean fechaValida,
            boolean inicioValido,
            boolean finValido) throws Exception {

        enEdt(() -> {

            rellenar(
                    medicoValido ? MEDICO : "",
                    fechaValida ? FECHA.toString() : "2026-02-30",
                    inicioValido ? "09:00" : "25:00",
                    finValido ? "09:30" : "25:00");

            boton("Habilitar hueco").doClick(0);
        });

        esperarFinOperacion();

        boolean valido = medicoValido && fechaValida
                && inicioValido && finValido;

        enEdt(() -> {

            if (valido) {

                assertEquals(1,
                        servicio.habilitaciones.get());

                assertEquals(1,
                        servicio.consultas.get());

                assertEquals(MEDICO, servicio.ultimoMedico);
                assertEquals(FECHA, servicio.ultimaFecha);

                assertEquals(LocalTime.of(9, 0),
                        servicio.ultimoInicio);

                assertEquals(LocalTime.of(9, 30),
                        servicio.ultimoFin);

                assertEquals(1, tabla().getRowCount());

                comprobarMensaje(
                        "Hueco habilitado correctamente.");

            } else {

                assertEquals(0,
                        servicio.habilitaciones.get());

                assertEquals(0,
                        servicio.consultas.get());

                comprobarErrorHabilitacion(
                        medicoValido, fechaValida);
            }
        });
    }

    // ==================================================
    // HABILITACIÓN: CPH01-CPH05 EACH-USE
    // ==================================================

    static Stream<Arguments> habilitacionEachUse() {

        return Stream.of(
                Arguments.of("CPH01",
                        "", "", "", "", false),

                Arguments.of("CPH02",
                        "   ", "   ", "   ", "   ", false),

                Arguments.of("CPH03",
                        MEDICO, "04/12/2026",
                        "nueve", "nueve", false),

                Arguments.of("CPH04",
                        MEDICO, "2026-02-30",
                        "25:00", "25:00", false),

                Arguments.of("CPH05",
                        MEDICO, FECHA.toString(),
                        "09:00", "09:30", true)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("habilitacionEachUse")
    void habilitacionCadaUso(
            String caso,
            String medico,
            String fecha,
            String inicio,
            String fin,
            boolean valido) throws Exception {

        enEdt(() -> {
            rellenar(medico, fecha, inicio, fin);
            boton("Habilitar hueco").doClick(0);
        });

        esperarFinOperacion();

        enEdt(() -> {

            assertEquals(valido ? 1 : 0,
                    servicio.habilitaciones.get());

            assertEquals(valido ? 1 : 0,
                    servicio.consultas.get());

            if (valido) {

                comprobarMensaje(
                        "Hueco habilitado correctamente.");

            } else {

                comprobarErrorHabilitacion(
                        !medico.isBlank(), false);
            }
        });
    }

    // ==================================================
    // HABILITACIÓN: CPH06-CPH13
    // ==================================================

    static Stream<Arguments> horasInvalidas() {

        String[] horas = {
                "", "   ", "nueve", "25:00"
        };

        List<Arguments> casos = new ArrayList<>();

        for (int i = 0; i < horas.length; i++) {

            casos.add(Arguments.of(
                    String.format("CPH%02d", i + 6),
                    horas[i], "09:30"));

            casos.add(Arguments.of(
                    String.format("CPH%02d", i + 10),
                    "09:00", horas[i]));
        }

        return casos.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("horasInvalidas")
    void rechazaHorasInvalidas(
            String caso,
            String inicio,
            String fin) throws Exception {

        enEdt(() -> {

            rellenar(MEDICO, FECHA.toString(), inicio, fin);

            boton("Habilitar hueco").doClick(0);

            assertEquals(0,
                    servicio.habilitaciones.get());

            comprobarMensaje(
                    "Introduzca horas válidas con formato HH:mm.");

            assertTrue(boton("Habilitar hueco").isEnabled());
        });
    }

    // ==================================================
    // HABILITACIÓN: CPH14-CPH19
    // ==================================================

    @Test
    void cph14HabilitacionRechazada() throws Exception {

        servicio.errorHabilitacion =
                new IllegalArgumentException("Solapamiento");

        ejecutarHabilitacion();

        enEdt(() -> {
            assertEquals(1, servicio.habilitaciones.get());
            assertEquals(0, servicio.consultas.get());

            comprobarMensaje(
                    "No se pudo habilitar el hueco. Revise el intervalo horario y los solapamientos.");
        });
    }

    @Test
    void cph15ErrorTecnicoHabilitacion() throws Exception {

        servicio.errorHabilitacion =
                new IllegalStateException("Error técnico");

        ejecutarHabilitacion();

        enEdt(() -> {
            assertEquals(1, servicio.habilitaciones.get());
            assertEquals(0, servicio.consultas.get());

            comprobarMensaje(
                    "No se pudo confirmar el resultado. Consulte la agenda antes de repetir la operación.");
        });
    }

    @Test
    void cph16HabilitacionCorrecta() throws Exception {

        ejecutarHabilitacion();

        enEdt(() -> {
            assertEquals(1, servicio.habilitaciones.get());
            assertEquals(1, servicio.consultas.get());

            assertEquals(MEDICO, servicio.ultimoMedico);
            assertEquals(FECHA, servicio.ultimaFecha);

            assertEquals(LocalTime.of(9, 0),
                    servicio.ultimoInicio);

            assertEquals(LocalTime.of(9, 30),
                    servicio.ultimoFin);

            assertEquals(1, tabla().getRowCount());

            comprobarMensaje(
                    "Hueco habilitado correctamente.");
        });
    }

    @Test
    void cph17HabilitaPeroFallaActualizacion() throws Exception {

        servicio.errorConsulta =
                new IllegalStateException("Error de consulta");

        ejecutarHabilitacion();

        enEdt(() -> {
            assertEquals(1, servicio.habilitaciones.get());
            assertEquals(1, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "Hueco habilitado correctamente. No se pudo actualizar la agenda. Consúltela de nuevo.");
        });
    }

    @Test
    void cph18RechazaMedicoVacio() throws Exception {

        enEdt(() -> {

            rellenar("", FECHA.toString(), "09:00", "09:30");

            boton("Habilitar hueco").doClick(0);

            assertEquals(0, servicio.habilitaciones.get());

            comprobarMensaje(
                    "Introduzca el identificador del médico.");
        });
    }

    @Test
    void cph19RechazaFechaInvalida() throws Exception {

        enEdt(() -> {

            rellenar(MEDICO, "2026-02-30", "09:00", "09:30");

            boton("Habilitar hueco").doClick(0);

            assertEquals(0, servicio.habilitaciones.get());

            comprobarMensaje(
                    "Introduzca una fecha válida con formato AAAA-MM-DD.");
        });
    }

    // ==================================================
    // BLOQUEO: CPB01-CPB06
    // ==================================================

    static Stream<Arguments> combinacionesBloqueo() {

        return Stream.of(
                Arguments.of("CPB01", false, ""),
                Arguments.of("CPB02", false, "   "),
                Arguments.of("CPB03", false, "Mantenimiento"),
                Arguments.of("CPB04", true, ""),
                Arguments.of("CPB05", true, "   "),
                Arguments.of("CPB06", true, "Mantenimiento")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("combinacionesBloqueo")
    void bloqueoEachUsePairwise(
            String caso,
            boolean seleccionado,
            String motivo) throws Exception {

        consultarAgendaValida();

        enEdt(() -> {

            if (seleccionado) {
                tabla().setRowSelectionInterval(0, 0);
            }

            campos().get(4).setText(motivo);

            assertEquals(seleccionado,
                    boton("Bloquear hueco").isEnabled());

            boton("Bloquear hueco").doClick(0);
        });

        esperarFinOperacion();

        enEdt(() -> {

            if (seleccionado && !motivo.isBlank()) {

                assertEquals(1, servicio.bloqueos.get());
                assertEquals(2, servicio.consultas.get());

                assertEquals("H-001", servicio.ultimoHueco);
                assertEquals(motivo, servicio.ultimoMotivo);

                assertEquals(EstadoHuecoDto.BLOQUEADO,
                        tabla().getValueAt(0, 3));

                comprobarMensaje(
                        "Hueco bloqueado correctamente.");

            } else {

                assertEquals(0, servicio.bloqueos.get());
                assertEquals(1, servicio.consultas.get());

                assertEquals(EstadoHuecoDto.DISPONIBLE,
                        tabla().getValueAt(0, 3));

                if (seleccionado) {

                    comprobarMensaje(
                            "Introduzca el motivo del bloqueo.");
                }
            }
        });
    }

    // ==================================================
    // BLOQUEO: CPB07-CPB12
    // ==================================================

    @Test
    void cpb07BloqueoDevuelveFalse() throws Exception {

        consultarAgendaValida();

        servicio.resultadoBloqueo = false;

        ejecutarBloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.bloqueos.get());
            assertEquals(1, servicio.consultas.get());

            comprobarMensaje("El hueco no se ha bloqueado.");

            assertEquals(EstadoHuecoDto.DISPONIBLE,
                    tabla().getValueAt(0, 3));
        });
    }

    @Test
    void cpb08BloqueoRechazado() throws Exception {

        consultarAgendaValida();

        servicio.errorBloqueo =
                new IllegalArgumentException("Hueco ocupado");

        ejecutarBloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.bloqueos.get());

            comprobarMensaje(
                    "No se pudo bloquear el hueco. Revise su estado y el motivo indicado.");
        });
    }

    @Test
    void cpb09ErrorTecnicoBloqueo() throws Exception {

        consultarAgendaValida();

        servicio.errorBloqueo =
                new IllegalStateException("Error técnico");

        ejecutarBloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.bloqueos.get());

            comprobarMensaje(
                    "No se pudo confirmar el resultado. Consulte la agenda antes de repetir la operación.");
        });
    }

    @Test
    void cpb10MedicoModificado() throws Exception {

        consultarAgendaValida();

        enEdt(() ->
                campos().get(0).setText("MED-102"));

        ejecutarBloqueo();

        enEdt(() -> {
            assertEquals(0, servicio.bloqueos.get());

            comprobarMensaje(
                    "Consulte la agenda indicada antes de gestionar sus huecos.");
        });
    }

    @Test
    void cpb11FechaModificada() throws Exception {

        consultarAgendaValida();

        enEdt(() ->
                campos().get(1).setText("2026-12-05"));

        ejecutarBloqueo();

        enEdt(() -> {
            assertEquals(0, servicio.bloqueos.get());

            comprobarMensaje(
                    "Consulte la agenda indicada antes de gestionar sus huecos.");
        });
    }

    @Test
    void cpb12BloqueaPeroFallaActualizacion() throws Exception {

        consultarAgendaValida();

        servicio.errorConsulta =
                new IllegalStateException("Error de consulta");

        ejecutarBloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.bloqueos.get());
            assertEquals(2, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "Hueco bloqueado correctamente. No se pudo actualizar la agenda. Consúltela de nuevo.");
        });
    }

    // ==================================================
    // DESBLOQUEO: CPD01-CPD08
    // ==================================================

    @Test
    void cpd01SinSeleccionNoDesbloquea() throws Exception {

        consultarAgendaValida();

        enEdt(() -> {

            assertFalse(
                    boton("Desbloquear hueco").isEnabled());

            boton("Desbloquear hueco").doClick(0);

            assertEquals(0, servicio.desbloqueos.get());
        });
    }

    @Test
    void cpd02DesbloqueaHuecoSeleccionado() throws Exception {

        prepararAgendaBloqueada();

        ejecutarDesbloqueo();

        enEdt(() -> {

            assertEquals(1, servicio.desbloqueos.get());
            assertEquals(2, servicio.consultas.get());

            assertEquals("H-001", servicio.ultimoHueco);

            assertEquals(EstadoHuecoDto.DISPONIBLE,
                    tabla().getValueAt(0, 3));

            comprobarMensaje(
                    "Hueco desbloqueado correctamente.");
        });
    }

    @Test
    void cpd03DesbloqueoDevuelveFalse() throws Exception {

        prepararAgendaBloqueada();

        servicio.resultadoDesbloqueo = false;

        ejecutarDesbloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.desbloqueos.get());
            assertEquals(1, servicio.consultas.get());

            comprobarMensaje(
                    "El hueco no se ha desbloqueado.");

            assertEquals(EstadoHuecoDto.BLOQUEADO,
                    tabla().getValueAt(0, 3));
        });
    }

    @Test
    void cpd04DesbloqueoRechazado() throws Exception {

        prepararAgendaBloqueada();

        servicio.errorDesbloqueo =
                new IllegalArgumentException("Estado incorrecto");

        ejecutarDesbloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.desbloqueos.get());

            comprobarMensaje(
                    "No se pudo desbloquear el hueco. Compruebe que se encuentra bloqueado.");
        });
    }

    @Test
    void cpd05ErrorTecnicoDesbloqueo() throws Exception {

        prepararAgendaBloqueada();

        servicio.errorDesbloqueo =
                new IllegalStateException("Error técnico");

        ejecutarDesbloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.desbloqueos.get());

            comprobarMensaje(
                    "No se pudo confirmar el resultado. Consulte la agenda antes de repetir la operación.");
        });
    }

    @Test
    void cpd06MedicoModificado() throws Exception {

        prepararAgendaBloqueada();

        enEdt(() ->
                campos().get(0).setText("MED-102"));

        ejecutarDesbloqueo();

        enEdt(() -> {
            assertEquals(0, servicio.desbloqueos.get());

            comprobarMensaje(
                    "Consulte la agenda indicada antes de gestionar sus huecos.");
        });
    }

    @Test
    void cpd07FechaModificada() throws Exception {

        prepararAgendaBloqueada();

        enEdt(() ->
                campos().get(1).setText("2026-12-05"));

        ejecutarDesbloqueo();

        enEdt(() -> {
            assertEquals(0, servicio.desbloqueos.get());

            comprobarMensaje(
                    "Consulte la agenda indicada antes de gestionar sus huecos.");
        });
    }

    @Test
    void cpd08DesbloqueaPeroFallaActualizacion() throws Exception {

        prepararAgendaBloqueada();

        servicio.errorConsulta =
                new IllegalStateException("Error de consulta");

        ejecutarDesbloqueo();

        enEdt(() -> {
            assertEquals(1, servicio.desbloqueos.get());
            assertEquals(2, servicio.consultas.get());
            assertEquals(0, tabla().getRowCount());

            comprobarMensaje(
                    "Hueco desbloqueado correctamente. No se pudo actualizar la agenda. Consúltela de nuevo.");
        });
    }


    // ==================================================
    // SESIÓN, PERMISOS Y ASINCRONÍA: CPS01-CPS16
    // ==================================================

    @Test
    void cps01AusenciaSesion() throws Exception {

        enEdt(() -> {
            sesion.set(null);
            controlador.activar();

            comprobarAccesoRechazado();
        });
    }

    @Test
    void cps02RolPaciente() throws Exception {

        enEdt(() -> {
            sesion.set(new SesionUsuario(Rol.PACIENTE));
            controlador.activar();

            comprobarAccesoRechazado();
        });
    }

    @Test
    void cps03RolMedico() throws Exception {

        enEdt(() -> {
            sesion.set(new SesionUsuario(Rol.MEDICO));
            controlador.activar();

            comprobarAccesoRechazado();
        });
    }

    @Test
    void cps04RolAdministrador() throws Exception {

        enEdt(() -> {
            sesion.set(new SesionUsuario(Rol.ADMINISTRADOR));
            controlador.activar();

            comprobarAccesoRechazado();
        });
    }

    @Test
    void cps05RolAdministrativo() throws Exception {

        enEdt(() -> {
            controlador.activar();

            assertTrue(boton("Consultar agenda").isEnabled());
            assertTrue(boton("Habilitar hueco").isEnabled());
        });

        consultarAgendaValida();

        assertEquals(1, servicio.consultas.get());
    }

    @Test
    void cps06ServicioFueraDelEdt() throws Exception {

        consultarAgendaValida();

        assertEquals(1, servicio.consultas.get());
        assertFalse(servicio.consultaEnEdt);
    }

    @Test
    void cps07ControlesDeshabilitadosDuranteOperacion()
            throws Exception {

        iniciarConsultaPendiente();

        try {

            enEdt(() -> {
                assertFalse(boton("Consultar agenda").isEnabled());
                assertFalse(boton("Habilitar hueco").isEnabled());
                assertFalse(boton("Bloquear hueco").isEnabled());
                assertFalse(boton("Desbloquear hueco").isEnabled());

                assertFalse(tabla().isEnabled());

                for (JTextField campo : campos()) {
                    assertFalse(campo.isEnabled());
                }

                comprobarMensaje("Operación en curso...");
            });

        } finally {
            servicio.permitirConsulta.countDown();
        }

        esperarFinOperacion();

        enEdt(() -> {
            assertTrue(boton("Consultar agenda").isEnabled());
            assertTrue(boton("Habilitar hueco").isEnabled());
            assertTrue(tabla().isEnabled());
        });
    }

    @Test
    void cps08ImpidePeticionesSimultaneas()
            throws Exception {

        iniciarConsultaPendiente();

        try {

            enEdt(() -> {
                boton("Consultar agenda").doClick(0);
                boton("Habilitar hueco").doClick(0);
                boton("Bloquear hueco").doClick(0);
                boton("Desbloquear hueco").doClick(0);

                assertEquals(1, servicio.consultas.get());
                assertEquals(0, servicio.habilitaciones.get());
                assertEquals(0, servicio.bloqueos.get());
                assertEquals(0, servicio.desbloqueos.get());
            });

        } finally {
            servicio.permitirConsulta.countDown();
        }

        esperarFinOperacion();

        assertEquals(1, servicio.consultas.get());
    }

    @Test
    void cps09DescartaResultadoAlSalir()
            throws Exception {

        iniciarConsultaPendiente();

        try {

            enEdt(() -> {
                controlador.desactivar();

                comprobarFormularioLimpio();

                assertFalse(
                        boton("Consultar agenda").isEnabled());
            });

        } finally {
            servicio.permitirConsulta.countDown();
        }

        // Reactivar permite comprobar que la petición anterior
        // ha terminado sin mostrar sus resultados obsoletos.
        enEdt(() -> controlador.activar());

        esperarFinOperacion();

        enEdt(() -> {
            comprobarFormularioLimpio();
            assertEquals(0, tabla().getRowCount());
        });
    }

    @Test
    void cps10DescartaResultadoDeSesionAnterior()
            throws Exception {

        iniciarConsultaPendiente();

        try {

            enEdt(() -> {
                sesion.set(
                        new SesionUsuario(Rol.ADMINISTRATIVO));
            });

        } finally {
            servicio.permitirConsulta.countDown();
        }

        esperar(() -> buscarComponentes(vista, JLabel.class)
                .stream()
                .anyMatch(etiqueta ->
                        "Se requiere una sesión de personal administrativo."
                                .equals(etiqueta.getText())));

        enEdt(() -> {
            comprobarFormularioLimpio();

            assertFalse(
                    boton("Consultar agenda").isEnabled());

            assertEquals(0, tabla().getRowCount());
        });
    }

    @Test
    void cps11NuevaEntradaLimpiaFormulario()
            throws Exception {

        consultarAgendaValida();

        enEdt(() -> {
            campos().get(4).setText("Mantenimiento");

            tabla().setRowSelectionInterval(0, 0);

            controlador.desactivar();
            controlador.activar();

            comprobarFormularioLimpio();

            assertTrue(
                    boton("Consultar agenda").isEnabled());

            assertFalse(
                    boton("Bloquear hueco").isEnabled());

            assertFalse(
                    boton("Desbloquear hueco").isEnabled());
        });
    }

    @Test
    void cps12PermiteReintentarDespuesDeError()
            throws Exception {

        servicio.errorConsulta =
                new IllegalStateException("Error técnico");

        ejecutarConsulta();

        enEdt(() -> {
            comprobarMensaje(
                    "No se pudo completar la consulta. Inténtelo más tarde.");

            assertTrue(
                    boton("Consultar agenda").isEnabled());
        });

        servicio.errorConsulta = null;

        ejecutarConsulta();

        enEdt(() -> {
            assertEquals(2, servicio.consultas.get());
            assertEquals(1, tabla().getRowCount());

            comprobarMensaje(
                    "Agenda consultada correctamente.");
        });
    }

    @Test
    void cps13ReentradaConPeticionPendiente()
            throws Exception {

        iniciarConsultaPendiente();

        try {

            enEdt(() -> {
                controlador.desactivar();
                controlador.activar();

                comprobarFormularioLimpio();

                assertFalse(
                        boton("Consultar agenda").isEnabled());

                assertFalse(
                        boton("Habilitar hueco").isEnabled());

                rellenar(MEDICO, FECHA.toString(),
                        "09:00", "09:30");

                boton("Consultar agenda").doClick(0);

                assertEquals(1, servicio.consultas.get());
            });

        } finally {
            servicio.permitirConsulta.countDown();
        }

        esperarFinOperacion();

        enEdt(() -> {
            assertEquals(0, tabla().getRowCount());

            assertTrue(
                    boton("Consultar agenda").isEnabled());
        });

        ejecutarConsulta();

        enEdt(() -> {
            assertEquals(2, servicio.consultas.get());
            assertEquals(1, tabla().getRowCount());
        });
    }

    @Test
    void cps14DependenciasNulas() throws Exception {

        enEdt(() -> {

            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionAgendas(
                            null,
                            servicio,
                            () -> Optional.ofNullable(sesion.get())));

            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionAgendas(
                            vista,
                            null,
                            () -> Optional.ofNullable(sesion.get())));

            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionAgendas(
                            vista,
                            servicio,
                            null));
        });
    }

    @Test
    void cps15CicloDeVidaFueraDelEdt() {

        assertFalse(SwingUtilities.isEventDispatchThread());

        assertThrows(IllegalStateException.class,
                () -> controlador.activar());

        assertThrows(IllegalStateException.class,
                () -> controlador.desactivar());

        assertThrows(IllegalStateException.class,
                () -> new ControladorGestionAgendas(
                        vista,
                        servicio,
                        () -> Optional.ofNullable(sesion.get())));
    }

    @Test
    void cps16PerdidaSesionAntesDeAccion()
            throws Exception {

        enEdt(() -> {
            rellenar(MEDICO, FECHA.toString(),
                    "09:00", "09:30");

            sesion.set(null);

            boton("Consultar agenda").doClick(0);

            comprobarAccesoRechazado();

            comprobarFormularioLimpio();
        });

        assertEquals(0, servicio.consultas.get());
        assertEquals(0, servicio.habilitaciones.get());
        assertEquals(0, servicio.bloqueos.get());
        assertEquals(0, servicio.desbloqueos.get());
    }

    // ==================================================
    // AUXILIARES DE SESIÓN Y ASINCRONÍA
    // ==================================================

    private void comprobarAccesoRechazado() {

        comprobarMensaje(
                "Se requiere una sesión de personal administrativo.");

        assertFalse(boton("Consultar agenda").isEnabled());
        assertFalse(boton("Habilitar hueco").isEnabled());
        assertFalse(boton("Bloquear hueco").isEnabled());
        assertFalse(boton("Desbloquear hueco").isEnabled());

        assertEquals(0, servicio.consultas.get());
        assertEquals(0, servicio.habilitaciones.get());
        assertEquals(0, servicio.bloqueos.get());
        assertEquals(0, servicio.desbloqueos.get());
    }

    private void comprobarFormularioLimpio() {

        for (JTextField campo : campos()) {
            assertEquals("", campo.getText());
        }

        assertEquals(0, tabla().getRowCount());
        assertEquals(-1, tabla().getSelectedRow());
    }

    private void iniciarConsultaPendiente()
            throws Exception {

        servicio.consultaIniciada =
                new CountDownLatch(1);

        servicio.permitirConsulta =
                new CountDownLatch(1);

        try {

            enEdt(() -> {
                rellenar(MEDICO, FECHA.toString(),
                        "09:00", "09:30");

                boton("Consultar agenda").doClick(0);
            });

            assertTrue(
                    servicio.consultaIniciada.await(
                            5, TimeUnit.SECONDS),
                    "La consulta no se inició.");

        } catch (Exception | AssertionError e) {

            servicio.permitirConsulta.countDown();

            throw e;
        }
    }


    // ==================================================
    // MÉTODOS AUXILIARES
    // ==================================================

    private void ejecutarConsulta() throws Exception {

        enEdt(() -> {
            rellenar(MEDICO, FECHA.toString(),
                    "09:00", "09:30");

            boton("Consultar agenda").doClick(0);
        });

        esperarFinOperacion();
    }

    private void consultarAgendaValida() throws Exception {

        ejecutarConsulta();

        enEdt(() ->
                assertEquals(1, tabla().getRowCount()));
    }

    private void ejecutarHabilitacion() throws Exception {

        enEdt(() -> {
            rellenar(MEDICO, FECHA.toString(),
                    "09:00", "09:30");

            boton("Habilitar hueco").doClick(0);
        });

        esperarFinOperacion();
    }

    private void ejecutarBloqueo() throws Exception {

        enEdt(() -> {
            tabla().setRowSelectionInterval(0, 0);
            campos().get(4).setText("Mantenimiento");

            boton("Bloquear hueco").doClick(0);
        });

        esperarFinOperacion();
    }

    private void prepararAgendaBloqueada() throws Exception {

        servicio.huecos = List.of(
                cambiarEstado(EstadoHuecoDto.BLOQUEADO));

        consultarAgendaValida();
    }

    private void ejecutarDesbloqueo() throws Exception {

        enEdt(() -> {
            tabla().setRowSelectionInterval(0, 0);

            boton("Desbloquear hueco").doClick(0);
        });

        esperarFinOperacion();
    }

    private void rellenar(
            String medico,
            String fecha,
            String inicio,
            String fin) {

        campos().get(0).setText(medico);
        campos().get(1).setText(fecha);
        campos().get(2).setText(inicio);
        campos().get(3).setText(fin);
    }

    private void comprobarErrorHabilitacion(
            boolean medicoValido,
            boolean fechaValida) {

        if (!medicoValido) {

            comprobarMensaje(
                    "Introduzca el identificador del médico.");

        } else if (!fechaValida) {

            comprobarMensaje(
                    "Introduzca una fecha válida con formato AAAA-MM-DD.");

        } else {

            comprobarMensaje(
                    "Introduzca horas válidas con formato HH:mm.");
        }
    }

    private void comprobarMensaje(String esperado) {

        boolean encontrado = buscarComponentes(
                vista, JLabel.class)
                .stream()
                .anyMatch(etiqueta ->
                        esperado.equals(etiqueta.getText()));

        assertTrue(encontrado,
                "No se encontró el mensaje: " + esperado);
    }

    private List<JTextField> campos() {

        return buscarComponentes(vista, JTextField.class);
    }

    private JTable tabla() {

        return buscarComponentes(vista, JTable.class)
                .stream()
                .findFirst()
                .orElseThrow();
    }

    private JButton boton(String texto) {

        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static void enEdt(Runnable accion)
            throws Exception {

        SwingUtilities.invokeAndWait(accion);
    }

    private void esperarFinOperacion() throws Exception {

        esperar(() ->
                boton("Consultar agenda").isEnabled());
    }

    private static void esperar(BooleanSupplier condicion)
            throws Exception {

        long limite = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(5);

        AtomicBoolean cumplida = new AtomicBoolean();

        do {

            enEdt(() ->
                    cumplida.set(condicion.getAsBoolean()));

            if (cumplida.get()) {
                return;
            }

            Thread.yield();

        } while (System.nanoTime() < limite);

        fail("No se cumplió la condición en el tiempo previsto.");
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Container contenedor, Class<T> tipo) {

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

    private static HuecoAgendaDto cambiarEstado(
            EstadoHuecoDto estado) {

        return new HuecoAgendaDto(
                HUECO.idHueco(),
                HUECO.idMedico(),
                HUECO.fecha(),
                HUECO.horaInicio(),
                HUECO.horaFin(),
                estado);
    }

    // ==================================================
    // DOBLE DE PRUEBA DEL CONTRATO
    // ==================================================

    private static final class ServicioControlado
            implements GestionAgendas {

        private final AtomicInteger consultas =
                new AtomicInteger();

        private final AtomicInteger habilitaciones =
                new AtomicInteger();

        private final AtomicInteger bloqueos =
                new AtomicInteger();

        private final AtomicInteger desbloqueos =
                new AtomicInteger();

        private volatile List<HuecoAgendaDto> huecos =
                List.of(HUECO);

        private volatile String ultimoMedico;
        private volatile LocalDate ultimaFecha;
        private volatile LocalTime ultimoInicio;
        private volatile LocalTime ultimoFin;
        private volatile String ultimoHueco;
        private volatile String ultimoMotivo;

        private volatile RuntimeException errorConsulta;
        private volatile RuntimeException errorHabilitacion;
        private volatile RuntimeException errorBloqueo;
        private volatile RuntimeException errorDesbloqueo;

        private volatile boolean resultadoBloqueo = true;
        private volatile boolean resultadoDesbloqueo = true;

        private volatile boolean consultaEnEdt;

        private volatile CountDownLatch consultaIniciada;
        private volatile CountDownLatch permitirConsulta;

        @Override
        public List<HuecoAgendaDto> consultarAgendaDiaria(
                String idMedico, LocalDate fecha) {

            consultas.incrementAndGet();

            ultimoMedico = idMedico;
            ultimaFecha = fecha;

            consultaEnEdt =
                    SwingUtilities.isEventDispatchThread();

            if (consultaIniciada != null) {
                consultaIniciada.countDown();
            }

            if (permitirConsulta != null) {

                try {

                    if (!permitirConsulta.await(
                            5, TimeUnit.SECONDS)) {

                        throw new IllegalStateException(
                                "Tiempo de espera agotado");
                    }

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
            }

            if (errorConsulta != null) {
                throw errorConsulta;
            }

            return huecos;
        }

        @Override
        public HuecoAgendaDto habilitarHuecoAgenda(
                String idMedico,
                LocalDate fecha,
                LocalTime horaInicio,
                LocalTime horaFin) {

            habilitaciones.incrementAndGet();

            ultimoMedico = idMedico;
            ultimaFecha = fecha;
            ultimoInicio = horaInicio;
            ultimoFin = horaFin;

            if (errorHabilitacion != null) {
                throw errorHabilitacion;
            }

            huecos = List.of(HUECO);

            return HUECO;
        }

        @Override
        public boolean bloquearHuecoAgenda(
                String idHueco, String motivo) {

            bloqueos.incrementAndGet();

            ultimoHueco = idHueco;
            ultimoMotivo = motivo;

            if (errorBloqueo != null) {
                throw errorBloqueo;
            }

            if (resultadoBloqueo) {

                huecos = List.of(
                        cambiarEstado(EstadoHuecoDto.BLOQUEADO));
            }

            return resultadoBloqueo;
        }

        @Override
        public boolean desbloquearHuecoAgenda(
                String idHueco) {

            desbloqueos.incrementAndGet();

            ultimoHueco = idHueco;

            if (errorDesbloqueo != null) {
                throw errorDesbloqueo;
            }

            if (resultadoDesbloqueo) {

                huecos = List.of(
                        cambiarEstado(EstadoHuecoDto.DISPONIBLE));
            }

            return resultadoDesbloqueo;
        }
    }
}
