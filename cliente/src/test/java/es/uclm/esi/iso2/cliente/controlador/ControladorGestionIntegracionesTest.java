package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.event.ActionEvent;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Function;

import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.contratos.ConfiguracionIntegracionDto;
import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.ResultadoIntegracionDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;

class ControladorGestionIntegracionesTest {

    private static final long LIMITE_SEGUNDOS = 5;
    private static final SesionUsuario ADMIN = new SesionUsuario(Rol.ADMINISTRADOR);

    @Test
    @DisplayName("CTL-01")
    void activaYConsultaFueraDelEdtYActualizaLaVistaEnElEdt() throws Exception {
        var servicio = new ServicioControlado();
        IntegracionDto resultado = integracion("CTL-01", EstadoIntegracionDto.PENDIENTE);
        servicio.consultas = rol -> List.of(resultado);
        var h = crear(servicio, Optional.of(ADMIN), false);
        var mensajeEnEdt = new AtomicBoolean();
        enEdt(() -> {
            mensajes(h.vista).getDocument().addDocumentListener(new DocumentListener() {
                private void registrar() {
                    if ("Listado de integraciones actualizado.".equals(mensajes(h.vista).getText())) {
                        mensajeEnEdt.set(SwingUtilities.isEventDispatchThread());
                    }
                }

                @Override
                public void insertUpdate(DocumentEvent evento) {
                    registrar();
                }

                @Override
                public void removeUpdate(DocumentEvent evento) {
                    registrar();
                }

                @Override
                public void changedUpdate(DocumentEvent evento) {
                    registrar();
                }
            });
            h.controlador.activar();
        });

        esperarListado(h.vista, "CTL-01");
        assertAll(
                () -> assertEquals(1, servicio.contar("consultar")),
                () -> assertEquals(Rol.ADMINISTRADOR, servicio.llamadas.getFirst().rol()),
                () -> assertFalse(servicio.llamadas.getFirst().enEdt()),
                () -> assertTrue(mensajeEnEdt.get()));
    }

    @Test
    @DisplayName("CTL-02")
    void deniegaAusenciaDeSesionYRolesNoAdministradores() throws Exception {
        for (Rol rol : new Rol[] {null, Rol.PACIENTE, Rol.MEDICO, Rol.ADMINISTRATIVO}) {
            var servicio = new ServicioControlado();
            Optional<SesionUsuario> sesion = rol == null
                    ? Optional.empty()
                    : Optional.of(new SesionUsuario(rol));
            var h = crear(servicio, sesion, true);

            enEdt(() -> {
                assertEquals(0, servicio.llamadas.size());
                assertEquals("Se requiere una sesión de administrador.", mensajes(h.vista).getText());
                assertFalse(boton(h.vista, "Consultar").isEnabled());
                assertFalse(boton(h.vista, "Registrar").isEnabled());
            });
        }
    }

    @Test
    @DisplayName("CTL-03")
    void rechazaCamposObligatoriosSinLlamarAlContrato() throws Exception {
        for (int variante = 0; variante < 6; variante++) {
            int escenario = variante;
            var servicio = new ServicioControlado();
            var h = crearActiva(servicio, Optional.of(ADMIN));
            enEdt(() -> {
                rellenarFormulario(h.vista, "CTL-03", "https://hospital.example.test/CTL-03");
                switch (escenario) {
                    case 0 -> campo(h.vista, "Identificador").setText("");
                    case 1 -> campo(h.vista, "Identificador").setText("   ");
                    case 2 -> campo(h.vista, "URL del endpoint").setText("");
                    case 3 -> campo(h.vista, "URL del endpoint").setText("   ");
                    case 4 -> combo(h.vista, 0).setSelectedIndex(-1);
                    case 5 -> combo(h.vista, 1).setSelectedIndex(-1);
                    default -> throw new AssertionError("Variante no esperada");
                }
                boton(h.vista, "Registrar").doClick(0);

                assertEquals("Complete el identificador, el tipo, el estándar y la URL del endpoint.",
                        mensajes(h.vista).getText());
                assertEquals(0, servicio.contar("registrar"));
            });
        }
    }

    @Test
    @DisplayName("CTL-04")
    void registraUnaIntegracionYActualizaElListado() throws Exception {
        var servicio = new ServicioControlado();
        IntegracionDto registrada = integracion("CTL-04", EstadoIntegracionDto.PENDIENTE);
        servicio.registro = (rol, config) -> registrada;
        servicio.consultas = rol -> servicio.contar("registrar") == 0 ? List.of() : List.of(registrada);
        var h = crearActiva(servicio, Optional.of(ADMIN));

        enEdt(() -> {
            rellenarFormulario(h.vista, "CTL-04", registrada.endpointUrl());
            boton(h.vista, "Registrar").doClick(0);
        });
        esperarMensaje(h.vista, "Integración registrada y listado actualizado.");

        var llamada = servicio.llamadas.stream()
                .filter(invocacion -> "registrar".equals(invocacion.operacion()))
                .findFirst().orElseThrow();
        assertEquals(Rol.ADMINISTRADOR, llamada.rol());
        assertEquals(new ConfiguracionIntegracionDto(
                "CTL-04",
                TipoSistemaHospitalarioDto.HCE,
                EstandarInteroperabilidadDto.FHIR,
                registrada.endpointUrl()), llamada.configuracion());
        enEdt(() -> {
            assertEquals("CTL-04", valor(tabla(h.vista), 0, 0));
            assertEquals("", campo(h.vista, "Identificador").getText());
            assertEquals("", campo(h.vista, "URL del endpoint").getText());
        });
    }

    @Test
    @DisplayName("CTL-05")
    void diferenciaRechazoAutorizacionYFalloTecnico() throws Exception {
        List<Throwable> fallos = List.of(
                new IllegalArgumentException("detalle de validación"),
                new SecurityException("detalle de autorización"),
                new IllegalStateException("detalle técnico"));
        List<String> esperados = List.of(
                "El registro fue rechazado. Revise los datos y si el identificador ya existe.",
                "Se requiere una sesión de administrador.",
                "No se pudo completar la operación. Consulte el estado antes de volver a actuar.");

        for (int indice = 0; indice < fallos.size(); indice++) {
            int escenario = indice;
            var servicio = new ServicioControlado();
            Throwable fallo = fallos.get(escenario);
            servicio.registro = (rol, config) -> {
                throw (RuntimeException) fallo;
            };
            var h = crearActiva(servicio, Optional.of(ADMIN));
            enEdt(() -> {
                rellenarFormulario(h.vista, "CTL-05-" + escenario, "https://hospital.example.test/CTL-05");
                boton(h.vista, "Registrar").doClick(0);
            });
            esperarMensaje(h.vista, esperados.get(escenario));
            enEdt(() -> {
                assertEquals(esperados.get(escenario), mensajes(h.vista).getText());
                assertFalse(mensajes(h.vista).getText().contains("detalle"));
            });
        }
    }

    @Test
    @DisplayName("CTL-06")
    void presentaVerificacionPositivaYNegativa() throws Exception {
        for (boolean exito : new boolean[] {true, false}) {
            var servicio = new ServicioControlado();
            IntegracionDto pendiente = integracion("CTL-06", EstadoIntegracionDto.PENDIENTE);
            IntegracionDto actualizada = integracion(
                    "CTL-06", exito ? EstadoIntegracionDto.ACTIVA : EstadoIntegracionDto.ERROR_CONEXION);
            servicio.consultas = rol -> servicio.contar("activar") == 0
                    ? List.of(pendiente)
                    : List.of(actualizada);
            servicio.verificacion = (rol, id) -> new ResultadoIntegracionDto(
                    exito, actualizada.estado(), exito ? "Disponible" : "No disponible");
            var h = crearActiva(servicio, Optional.of(ADMIN));
            enEdt(() -> {
                seleccionarFila(h.vista, 0);
                boton(h.vista, "Activar / verificar").doClick(0);
            });

            esperarEstado(h.vista, actualizada.estado());
            enEdt(() -> assertEquals(
                    exito ? "Conexión verificada y activada."
                            : "No se pudo verificar la conexión. El listado refleja el estado actualizado.",
                    mensajes(h.vista).getText()));
            assertEquals(1, servicio.contar("activar"));
        }
    }

    @Test
    @DisplayName("CTL-07")
    void deshabilitaLaSeleccionYRefrescaElListado() throws Exception {
        var servicio = new ServicioControlado();
        IntegracionDto pendiente = integracion("CTL-07", EstadoIntegracionDto.PENDIENTE);
        IntegracionDto deshabilitada = integracion("CTL-07", EstadoIntegracionDto.DESHABILITADA);
        servicio.consultas = rol -> servicio.contar("deshabilitar") == 0
                ? List.of(pendiente)
                : List.of(deshabilitada);
        var h = crearActiva(servicio, Optional.of(ADMIN));

        enEdt(() -> {
            seleccionarFila(h.vista, 0);
            boton(h.vista, "Deshabilitar").doClick(0);
        });
        esperarEstado(h.vista, EstadoIntegracionDto.DESHABILITADA);

        assertEquals(1, servicio.contar("deshabilitar"));
        assertEquals("CTL-07", servicio.llamadas.stream()
                .filter(invocacion -> "deshabilitar".equals(invocacion.operacion()))
                .findFirst().orElseThrow().id());
    }

    @Test
    @DisplayName("CTL-08")
    void noEscribeSinSeleccionYConservaSoloSeleccionesPresentes() throws Exception {
        var servicio = new ServicioControlado();
        IntegracionDto primera = integracion("CTL-08", EstadoIntegracionDto.PENDIENTE);
        AtomicInteger ronda = new AtomicInteger();
        servicio.consultas = rol -> switch (ronda.getAndIncrement()) {
            case 0, 1 -> List.of(primera);
            default -> List.of(integracion("OTRA", EstadoIntegracionDto.PENDIENTE));
        };
        var h = crearActiva(servicio, Optional.of(ADMIN));

        enEdt(() -> {
            var listener = boton(h.vista, "Deshabilitar").getActionListeners()[0];
            listener.actionPerformed(new ActionEvent(
                    h.vista, ActionEvent.ACTION_PERFORMED, "Deshabilitar"));
            assertEquals(0, servicio.contar("deshabilitar"));

            seleccionarFila(h.vista, 0);
            boton(h.vista, "Consultar").doClick(0);
        });
        esperarMensaje(h.vista, "Listado de integraciones actualizado.");
        enEdt(() -> {
            assertEquals("CTL-08", h.vista.obtenerIntegracionSeleccionada().idIntegracion());
            boton(h.vista, "Consultar").doClick(0);
        });
        esperarEnEdt(() -> tabla(h.vista).getRowCount() == 1
                && "OTRA".equals(valor(tabla(h.vista), 0, 0))
                && h.vista.obtenerIntegracionSeleccionada() == null);
    }

    @Test
    @DisplayName("CTL-09")
    void eliminaDatosAntiguosYClasificaErroresDeConsulta() throws Exception {
        for (RuntimeException fallo : List.of(
                new IllegalArgumentException("rechazo interno"),
                new IllegalStateException("detalle técnico"))) {
            var servicio = new ServicioControlado();
            servicio.consultas = rol -> List.of(integracion("OLD", EstadoIntegracionDto.PENDIENTE));
            var h = crearActiva(servicio, Optional.of(ADMIN));
            servicio.consultas = rol -> {
                throw fallo;
            };

            enEdt(() -> boton(h.vista, "Consultar").doClick(0));
            esperarEnEdt(() -> tabla(h.vista).getRowCount() == 0
                    && !mensajes(h.vista).getText().equals("Consultando integraciones..."));
            enEdt(() -> {
                assertEquals(0, tabla(h.vista).getRowCount());
                assertEquals(
                        fallo instanceof IllegalArgumentException
                                ? "La consulta fue rechazada por el servidor."
                                : "No se pudieron consultar las integraciones. Inténtelo más tarde.",
                        mensajes(h.vista).getText());
            });
        }
    }

    @Test
    @DisplayName("CTL-10")
    void informaEscrituraCompletadaSiFallaConsultaPosterior() throws Exception {
        for (RuntimeException fallo : List.of(
                new IllegalStateException("detalle interno"),
                new SecurityException("autorización perdida"))) {
            var servicio = new ServicioControlado();
            AtomicInteger consultas = new AtomicInteger();
            servicio.consultas = rol -> {
                if (consultas.incrementAndGet() == 1) {
                    return List.of(integracion("OLD", EstadoIntegracionDto.PENDIENTE));
                }
                throw fallo;
            };
            var h = crearActiva(servicio, Optional.of(ADMIN));
            enEdt(() -> {
                rellenarFormulario(h.vista, "CTL-10", "https://hospital.example.test/CTL-10");
                boton(h.vista, "Registrar").doClick(0);
            });

            String esperado = fallo instanceof SecurityException
                    ? "La operación se completó, pero se perdió la autorización para actualizar el listado. "
                            + "Recupere el acceso y consulte el estado antes de otra acción."
                    : "La operación se completó, pero no se pudo actualizar el listado. "
                            + "Consulte el estado antes de otra acción.";
            esperarMensaje(h.vista, esperado);
            enEdt(() -> {
                assertEquals(esperado, mensajes(h.vista).getText());
                assertEquals(0, tabla(h.vista).getRowCount());
                assertFalse(mensajes(h.vista).getText().contains("rechazado"));
            });
            assertEquals(1, servicio.contar("registrar"));
        }
    }

    @Test
    @DisplayName("CTL-11")
    void bloqueaLlamadasSimultaneasSinBloquearElEdt() throws Exception {
        var servicio = new ServicioControlado();
        var iniciada = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        servicio.consultas = rol -> {
            if (servicio.contar("consultar") > 1) {
                iniciada.countDown();
                await(liberar);
            }
            return List.of();
        };
        var h = crearActiva(servicio, Optional.of(ADMIN));
        try {
            enEdt(() -> boton(h.vista, "Consultar").doClick(0));
            assertTrue(iniciada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            enEdt(() -> {
                assertFalse(boton(h.vista, "Consultar").isEnabled());
                boton(h.vista, "Consultar").getActionListeners()[0].actionPerformed(
                        new ActionEvent(h.vista, ActionEvent.ACTION_PERFORMED, "Consultar"));
            });
            assertEquals(2, servicio.contar("consultar"));
        } finally {
            liberar.countDown();
        }
        esperarMensaje(h.vista, "No hay integraciones registradas.");
    }

    @Test
    @DisplayName("CTL-12")
    void aplazaConsultaTrasReentradaMientrasConsultaAnteriorSiguePendiente() throws Exception {
        var servicio = new ServicioControlado();
        var primeraIniciada = new CountDownLatch(1);
        var liberarPrimera = new CountDownLatch(1);
        servicio.consultas = rol -> {
            if (servicio.contar("consultar") == 1) {
                primeraIniciada.countDown();
                await(liberarPrimera);
                return List.of(integracion("OBSOLETA", EstadoIntegracionDto.PENDIENTE));
            }
            return List.of(integracion("FRESCA", EstadoIntegracionDto.ACTIVA));
        };
        var h = crear(servicio, Optional.of(ADMIN), true);
        try {
            assertTrue(primeraIniciada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            enEdt(() -> {
                h.controlador.desactivar();
                h.controlador.activar();
                assertEquals(1, servicio.contar("consultar"));
                assertTrue(mensajes(h.vista).getText().contains("Finalizando"));
                assertEquals(0, tabla(h.vista).getRowCount());
            });
        } finally {
            liberarPrimera.countDown();
        }

        esperarListado(h.vista, "FRESCA");
        enEdt(() -> {
            assertEquals(1, tabla(h.vista).getRowCount());
            assertEquals("FRESCA", valor(tabla(h.vista), 0, 0));
        });
        assertEquals(2, servicio.contar("consultar"));
    }

    @Test
    @DisplayName("CTL-13")
    void aplazaConsultaFrescaHastaFinalizarEscrituraObsoleta() throws Exception {
        var servicio = new ServicioControlado();
        IntegracionDto antigua = integracion("ANTIGUA", EstadoIntegracionDto.PENDIENTE);
        IntegracionDto resultadoEscritura = integracion("ESCRITURA", EstadoIntegracionDto.PENDIENTE);
        IntegracionDto fresca = integracion("FRESCA", EstadoIntegracionDto.ACTIVA);
        AtomicInteger lecturas = new AtomicInteger();
        servicio.consultas = rol -> switch (lecturas.incrementAndGet()) {
            case 1 -> List.of(antigua);
            case 2 -> List.of(resultadoEscritura);
            default -> List.of(fresca);
        };
        var escrituraIniciada = new CountDownLatch(1);
        var liberarEscritura = new CountDownLatch(1);
        servicio.registro = (rol, config) -> {
            escrituraIniciada.countDown();
            await(liberarEscritura);
            return resultadoEscritura;
        };
        var h = crearActiva(servicio, Optional.of(ADMIN));
        try {
            enEdt(() -> {
                rellenarFormulario(h.vista, "WRITE-OLD", "https://hospital.example.test/write");
                boton(h.vista, "Registrar").doClick(0);
            });
            assertTrue(escrituraIniciada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            enEdt(() -> {
                h.controlador.desactivar();
                h.controlador.activar();
                assertEquals(1, servicio.contar("registrar"));
                assertEquals(1, servicio.contar("consultar"));
                assertEquals(0, tabla(h.vista).getRowCount());
            });
        } finally {
            liberarEscritura.countDown();
        }

        esperarListado(h.vista, "FRESCA");
        enEdt(() -> {
            assertEquals(1, tabla(h.vista).getRowCount());
            assertEquals("FRESCA", valor(tabla(h.vista), 0, 0));
            assertFalse(mensajes(h.vista).getText().contains("WRITE-OLD"));
        });
        assertEquals(3, servicio.contar("consultar"));
        assertEquals(1, servicio.contar("registrar"));
    }

    @Test
    @DisplayName("CTL-14")
    void descartaResultadosSiLaSesionDesapareceOCambia() throws Exception {
        for (Optional<SesionUsuario> sesionPosterior : List.of(
                Optional.<SesionUsuario>empty(),
                Optional.of(new SesionUsuario(Rol.PACIENTE)),
                Optional.of(new SesionUsuario(Rol.ADMINISTRADOR)))) {
            var servicio = new ServicioControlado();
            var consultaIniciada = new CountDownLatch(1);
            var liberar = new CountDownLatch(1);
            servicio.consultas = rol -> {
                consultaIniciada.countDown();
                await(liberar);
                return List.of(integracion("OBSOLETA", EstadoIntegracionDto.ACTIVA));
            };
            var sesionActual = new AtomicReference<>(Optional.of(ADMIN));
            Harness actual = crear(servicio, sesionActual, false);
            try {
                enEdt(actual.controlador::activar);
                assertTrue(consultaIniciada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
                sesionActual.set(sesionPosterior);
            } finally {
                liberar.countDown();
            }
            esperarMensaje(actual.vista, "Se requiere una sesión de administrador.");
            enEdt(() -> {
                assertEquals(0, tabla(actual.vista).getRowCount());
                assertFalse(boton(actual.vista, "Consultar").isEnabled());
            });
            assertEquals(1, servicio.contar("consultar"));
        }
    }

    @Test
    @DisplayName("CTL-15")
    void registraListenersUnaSolaVezTrasRepetirElCicloDeVida() throws Exception {
        var servicio = new ServicioControlado();
        var h = crearActiva(servicio, Optional.of(ADMIN));
        enEdt(() -> {
            h.controlador.iniciar();
            h.controlador.iniciar();
            h.controlador.desactivar();
            h.controlador.activar();
            assertEquals(1, boton(h.vista, "Consultar").getActionListeners().length);
        });
        esperarConsultaActiva(h.vista, servicio, 2);
        enEdt(() -> boton(h.vista, "Consultar").doClick(0));
        esperarMensaje(h.vista, "No hay integraciones registradas.");
        assertEquals(3, servicio.contar("consultar"));
    }

    private static Harness crearActiva(ServicioControlado servicio, Optional<SesionUsuario> sesion)
            throws Exception {
        Harness h = crear(servicio, sesion, true);
        if (sesion.isPresent() && sesion.get().rol() == Rol.ADMINISTRADOR) {
            esperarConsultaActiva(h.vista, servicio, 1);
        }
        return h;
    }

    private static Harness crear(
            ServicioControlado servicio,
            Optional<SesionUsuario> sesion,
            boolean activar) throws Exception {
        return crear(servicio, new AtomicReference<>(sesion), activar);
    }

    private static Harness crear(
            ServicioControlado servicio,
            AtomicReference<Optional<SesionUsuario>> sesionActual,
            boolean activar) throws Exception {
        return enEdt(() -> {
            var vista = new VistaGestionIntegraciones();
            var controlador = new ControladorGestionIntegraciones(vista, servicio, sesionActual::get);
            controlador.iniciar();
            if (activar) {
                controlador.activar();
            }
            return new Harness(vista, controlador, sesionActual);
        });
    }

    private static void rellenarFormulario(VistaGestionIntegraciones vista, String id, String endpoint) {
        campo(vista, "Identificador").setText(id);
        campo(vista, "URL del endpoint").setText(endpoint);
        combo(vista, 0).setSelectedItem(TipoSistemaHospitalarioDto.HCE);
        combo(vista, 1).setSelectedItem(EstandarInteroperabilidadDto.FHIR);
    }

    private static JComboBox<?> combo(VistaGestionIntegraciones vista, int indice) {
        return componentes(vista).filter(JComboBox.class::isInstance)
                .map(JComboBox.class::cast).toList().get(indice);
    }

    private static JTable tabla(VistaGestionIntegraciones vista) {
        return componentes(vista).filter(JTable.class::isInstance)
                .map(JTable.class::cast).findFirst().orElseThrow();
    }

    private static void seleccionarFila(VistaGestionIntegraciones vista, int indice) {
        tabla(vista).setRowSelectionInterval(indice, indice);
    }

    private static String valor(JTable tabla, int fila, int columna) {
        return String.valueOf(tabla.getValueAt(fila, columna));
    }

    private static void esperarMensaje(VistaGestionIntegraciones vista, String esperado) throws Exception {
        esperarEnEdt(() -> esperado.equals(mensajes(vista).getText()));
    }

    private static void esperarConsultaActiva(
            VistaGestionIntegraciones vista,
            ServicioControlado servicio,
            int consultasEsperadas) throws Exception {
        esperarEnEdt(() -> servicio.contar("consultar") >= consultasEsperadas
                && !"Consultando integraciones...".equals(mensajes(vista).getText())
                && boton(vista, "Consultar").isEnabled());
    }

    private static void esperarListado(VistaGestionIntegraciones vista, String id) throws Exception {
        esperarEnEdt(() -> {
            JTable tabla = tabla(vista);
            for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                if (id.equals(valor(tabla, fila, 0))) {
                    return true;
                }
            }
            return false;
        });
    }

    private static void esperarEstado(VistaGestionIntegraciones vista, EstadoIntegracionDto estado)
            throws Exception {
        esperarEnEdt(() -> {
            JTable tabla = tabla(vista);
            for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                if (estado.name().equals(valor(tabla, fila, 4))) {
                    return true;
                }
            }
            return false;
        });
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS)) {
                throw new AssertionError("La operación controlada no se liberó a tiempo");
            }
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(excepcion);
        }
    }

    private static IntegracionDto integracion(String id, EstadoIntegracionDto estado) {
        return new IntegracionDto(
                id,
                TipoSistemaHospitalarioDto.HCE,
                EstandarInteroperabilidadDto.FHIR,
                "https://hospital.example.test/" + id,
                estado);
    }

    private record Harness(
            VistaGestionIntegraciones vista,
            ControladorGestionIntegraciones controlador,
            AtomicReference<Optional<SesionUsuario>> sesion) {
    }

    private record Invocacion(
            String operacion,
            Rol rol,
            ConfiguracionIntegracionDto configuracion,
            String id,
            boolean enEdt) {
    }

    private static final class ServicioControlado implements GestionIntegraciones {
        private final List<Invocacion> llamadas = new CopyOnWriteArrayList<>();
        private volatile Function<Rol, List<IntegracionDto>> consultas = rol -> List.of();
        private volatile BiFunction<Rol, ConfiguracionIntegracionDto, IntegracionDto> registro =
                (rol, configuracion) -> new IntegracionDto(
                        configuracion.idIntegracion(),
                        configuracion.tipoSistema(),
                        configuracion.estandar(),
                        configuracion.endpointUrl(),
                        EstadoIntegracionDto.PENDIENTE);
        private volatile BiFunction<Rol, String, ResultadoIntegracionDto> verificacion =
                (rol, id) -> new ResultadoIntegracionDto(true, EstadoIntegracionDto.ACTIVA, "Disponible");
        private volatile BiFunction<Rol, String, EstadoIntegracionDto> deshabilitacion =
                (rol, id) -> EstadoIntegracionDto.DESHABILITADA;

        @Override
        public IntegracionDto registrarIntegracion(Rol rolActor, ConfiguracionIntegracionDto configuracion) {
            llamadas.add(new Invocacion(
                    "registrar", rolActor, configuracion, null, SwingUtilities.isEventDispatchThread()));
            return registro.apply(rolActor, configuracion);
        }

        @Override
        public ResultadoIntegracionDto activarYVerificar(Rol rolActor, String idIntegracion) {
            llamadas.add(new Invocacion(
                    "activar", rolActor, null, idIntegracion, SwingUtilities.isEventDispatchThread()));
            return verificacion.apply(rolActor, idIntegracion);
        }

        @Override
        public EstadoIntegracionDto deshabilitarIntegracion(Rol rolActor, String idIntegracion) {
            llamadas.add(new Invocacion(
                    "deshabilitar", rolActor, null, idIntegracion, SwingUtilities.isEventDispatchThread()));
            return deshabilitacion.apply(rolActor, idIntegracion);
        }

        @Override
        public List<IntegracionDto> consultarIntegraciones(Rol rolActor) {
            llamadas.add(new Invocacion(
                    "consultar", rolActor, null, null, SwingUtilities.isEventDispatchThread()));
            return consultas.apply(rolActor);
        }

        private int contar(String operacion) {
            return (int) llamadas.stream().filter(llamada -> operacion.equals(llamada.operacion())).count();
        }
    }
}
