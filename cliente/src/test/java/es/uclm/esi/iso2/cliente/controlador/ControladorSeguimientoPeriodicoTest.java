package es.uclm.esi.iso2.cliente.controlador;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico.EntradaFormulario;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

class ControladorSeguimientoPeriodicoTest {
    private static final PrescripcionSeguimientoDto P1 = new PrescripcionSeguimientoDto("PLAN-01");
    private static final PrescripcionSeguimientoDto P2 = new PrescripcionSeguimientoDto("PLAN-02");
    private static final EntradaFormulario F2 = new EntradaFormulario("12345678Z", "ECO", "Control alternativo",
            "Seguimiento de prueba", PrioridadDto.ORDINARIO, "2027-02-01", "2", UnidadPeriodicidadDto.MESES, "2");
    private static final DatosPrescripcionSeguimientoDto DTO_F2 = new DatosPrescripcionSeguimientoDto(
            "12345678Z", "ECO", "Control alternativo", "Seguimiento de prueba", PrioridadDto.ORDINARIO,
            LocalDate.of(2027, 2, 1), 2, UnidadPeriodicidadDto.MESES, 2);
    private final SesionUsuario a = new SesionUsuario(Rol.MEDICO);
    private final SesionUsuario b = new SesionUsuario(Rol.MEDICO);
    private final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(a);
    private final AtomicReference<CountDownLatch> llegadaResultado = new AtomicReference<>();
    private final List<DatosPrescripcionSeguimientoDto> llamadas = new CopyOnWriteArrayList<>();
    private final List<AssertionError> erroresDobles = new CopyOnWriteArrayList<>();
    private final Semaphore nuevosEnvios = new Semaphore(0);
    private int enviosObservados;
    private final List<Cierre> cierres = new ArrayList<>();
    private final AtomicInteger enlaces = new AtomicInteger();
    private final VistaSeguimientoPeriodico vista = edt(VistaSeguimientoPeriodico::new);
    private GestionSeguimientoPeriodico contratoA = datos -> P1;
    private GestionSeguimientoPeriodico contratoB = datos -> P2;
    private final ControladorSeguimientoPeriodico control = new ControladorSeguimientoPeriodico(vista, () -> {
        var senal = llegadaResultado.getAndSet(null);
        if (senal != null) {
            senal.countDown();
        }
        return Optional.ofNullable(sesion.get());
    }, usuario -> {
        enlaces.incrementAndGet();
        var contrato = usuario == b ? contratoB : contratoA;
        return Optional.ofNullable(contrato).map(destino -> datos -> {
            llamadas.add(datos);
            nuevosEnvios.release();
            try {
                assertFalse(SwingUtilities.isEventDispatchThread(), "El contrato se ejecutó en el EDT");
                return destino.prescribirSeguimientoPeriodico(datos);
            } catch (AssertionError error) {
                erroresDobles.add(error);
                throw error;
            }
        });
    }, (usuario, completada) -> cierres.add(new Cierre(usuario, completada)));

    @AfterEach
    void comprobarDobles() {
        assertTrue(erroresDobles.isEmpty(), erroresDobles::toString);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"PW-01,URGENTE,DIAS,2027-01-31", "PW-02,URGENTE,SEMANAS,' 2028-02-29 '",
            "PW-03,URGENTE,MESES,2000-01-01", "PW-04,PREFERENTE,DIAS,' 2028-02-29 '",
            "PW-05,PREFERENTE,SEMANAS,2000-01-01", "PW-06,PREFERENTE,MESES,2027-01-31",
            "PW-07,ORDINARIO,DIAS,2000-01-01", "PW-08,ORDINARIO,SEMANAS,2027-01-31",
            "PW-09,ORDINARIO,MESES,' 2028-02-29 '"})
    void delegaMatrizValida(String caso, PrioridadDto prioridad, UnidadPeriodicidadDto unidad, String fecha) {
        activar();
        enEdt(() -> {
            rellenar(vista, new EntradaFormulario(" " + F.dniPaciente() + " ", " " + F.codigoTipoPrueba() + " ",
                    " " + F.indicacionClinica() + " ", " " + F.justificacion() + " ", prioridad, fecha,
                    F.intervalo(), unidad, F.numeroPruebas()));
            registrar(vista).doClick(0);
        });
        confirmado(P1);
        assertEquals(List.of(dto(prioridad, unidad, fecha.strip(), 1, 3)), llamadas);
    }

    static Stream<Arguments> textosInvalidos() {
        return Stream.of("", "   ").flatMap(valor -> Stream.of(
                Arguments.of(0, valor, "DNI"), Arguments.of(1, valor, "tipo de prueba"),
                Arguments.of(2, valor, "indicación clínica"), Arguments.of(3, valor, "justificación")));
    }

    @ParameterizedTest
    @MethodSource("textosInvalidos")
    void rechazaTextoObligatorio(int campo, String valor, String aviso) {
        validar(() -> texto(vista, campo).setText(valor), aviso);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rechazaSeleccionAusente(boolean prioridad) {
        validar(() -> rellenar(vista, new EntradaFormulario(F.dniPaciente(), F.codigoTipoPrueba(),
                F.indicacionClinica(), F.justificacion(), prioridad ? null : F.prioridad(),
                F.fechaInicio(), F.intervalo(), prioridad ? F.unidad() : null, F.numeroPruebas())),
                prioridad ? "Seleccione una prioridad" : "Seleccione una unidad");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "31/01/2027", "2027-1-31", "2027-04-31", "2027-02-29"})
    void rechazaFechaInvalida(String fecha) {
        validar(() -> texto(vista, 4).setText(fecha), "fecha inicial válida con formato AAAA-MM-DD");
    }

    static Stream<Arguments> enterosInvalidos() {
        return Stream.of("", "   ", "abc", "1.5", "-1", "0", "2147483648")
                .flatMap(valor -> Stream.of(Arguments.of(5, valor, "El intervalo"),
                        Arguments.of(6, valor, "El número total de pruebas")));
    }

    @ParameterizedTest
    @MethodSource("enterosInvalidos")
    void rechazaEnteroInvalido(int campo, String valor, String aviso) {
        validar(() -> texto(vista, campo).setText(valor), aviso + " debe ser un entero positivo entre 1 y 2147483647");
    }

    @ParameterizedTest
    @CsvSource({"5,1,1", "5,' 2147483647 ',2147483647", "6,1,1", "6,' 2147483647 ',2147483647"})
    void delegaLimitesEnterosValidos(int campo, String entrada, int valor) {
        activar();
        enEdt(() -> {
            rellenar(vista, F);
            texto(vista, campo).setText(entrada);
            registrar(vista).doClick(0);
        });
        confirmado(P1);
        assertEquals(List.of(dto(F.prioridad(), F.unidad(), F.fechaInicio(), campo == 5 ? valor : 1,
                campo == 6 ? valor : 3)), llamadas);
    }

    @Test
    void conservaFormularioAnteRechazo() {
        contratoA = datos -> { throw new IllegalArgumentException("DETALLE-PRIVADO"); };
        activar();
        enviar();
        comprobarRechazo("fue rechazada");
        assertEquals(List.of(dtoF()), llamadas);
    }

    static Stream<Arguments> incompletas() {
        return Stream.of(Arguments.of((Object) null), Arguments.of(new PrescripcionSeguimientoDto(null)),
                Arguments.of(new PrescripcionSeguimientoDto("")), Arguments.of(new PrescripcionSeguimientoDto("   ")));
    }

    @ParameterizedTest
    @MethodSource("incompletas")
    void informaRespuestaIncompleta(PrescripcionSeguimientoDto respuesta) {
        contratoA = datos -> respuesta;
        activar();
        enviar();
        comprobarRechazo("podría crear otra prescripción");
        assertEquals(List.of(dtoF()), llamadas);
    }

    @Test
    void soloRepiteTrasNuevoEnvioExplicito() throws InterruptedException {
        var intentos = new AtomicInteger();
        var intentoAdicional = new CountDownLatch(1);
        contratoA = datos -> switch (intentos.incrementAndGet()) {
            case 1 -> throw new IllegalStateException("DETALLE-PRIVADO");
            case 2 -> {
                intentoAdicional.countDown();
                yield P2;
            }
            default -> throw new AssertionError("Envío adicional");
        };
        activar();
        enviar();
        comprobarRechazo("podría crear otra prescripción");
        assertFalse(intentoAdicional.await(150, TimeUnit.MILLISECONDS), "Hubo un reintento sin pulsar Registrar");
        assertEquals(List.of(dtoF()), llamadas);
        enEdt(() -> registrar(vista).doClick(0));
        confirmado(P2);
        assertEquals(List.of(dtoF(), dtoF()), llamadas);
    }

    @Test
    void iniciaUnaSolaVez() {
        enEdt(() -> {
            int registrarAntes = registrar(vista).getActionListeners().length;
            int limpiarAntes = boton(vista, "Limpiar").getActionListeners().length;
            control.iniciar();
            control.iniciar();
            control.activar();
            assertEquals(registrarAntes + 1, registrar(vista).getActionListeners().length);
            assertEquals(limpiarAntes + 1, boton(vista, "Limpiar").getActionListeners().length);
        });
        enviar();
        confirmado(P1);
        assertEquals(List.of(dtoF()), llamadas);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ausente", "paciente", "sin contrato"})
    void exigeSesionMedicaConContrato(String escenario) {
        switch (escenario) {
            case "ausente" -> sesion.set(null);
            case "paciente" -> sesion.set(new SesionUsuario(Rol.PACIENTE));
            case "sin contrato" -> contratoA = null;
            default -> throw new AssertionError(escenario);
        }
        activar();
        enEdt(() -> {
            disponibilidad(vista, false);
            String aviso = mensaje();
            assertTrue(aviso.contains("requiere una sesión médica"));
            rellenar(vista, F);
            disponibilidad(vista, false);
            registrar(vista).doClick(0);
            evento(registrar(vista));
            assertEquals(aviso, mensaje());
            assertEquals(F, vista.leerFormulario());
            disponibilidad(vista, false);
        });
        comprobarEnvios();
        assertEquals(escenario.equals("sin contrato") ? 1 : 0, enlaces.get());
    }

    @Test
    void desactivaYLimpiaAlVolver() {
        activar();
        enEdt(() -> {
            registrar(vista).doClick(0);
            assertFalse(mensaje().isEmpty());
            rellenar(vista, F);
            control.desactivar();
            assertEquals(VACIO, vista.leerFormulario());
            assertEquals("", mensaje());
            disponibilidad(vista, false);
            control.activar();
            assertEquals(VACIO, vista.leerFormulario());
            assertEquals("", mensaje());
            disponibilidad(vista, true);
        });
        assertTrue(llamadas.isEmpty());
    }

    @Test
    void bloqueaDobleEnvioYLimpiezaSinBloquearEdt() {
        try (var bloqueado = new RegistroRetenido(Resultado.EXITO)) {
            contratoA = bloqueado;
            activar();
            enviar();
            bloqueado.retencion.esperarEntrada();
            enEdt(() -> intentarAccionesOcupadas(F));
            comprobarEnvios(dtoF());
            bloqueado.retencion.comprobarRetenida();
            bloqueado.close();
            confirmado(P1);
            bloqueado.retencion.comprobarResultadoNominal();
        }
        comprobarEnvios(dtoF());
    }

    @ParameterizedTest
    @EnumSource(value = Resultado.class, names = {"EXITO", "RECHAZO", "TECNICO"})
    void descartaResultadoAlReentrarConLaMismaSesion(Resultado resultado) {
        var registroExplicito = new AtomicBoolean();
        try (var bloqueado = new RegistroRetenido(resultado)) {
            contratoA = datos -> {
                if (dtoF().equals(datos)) {
                    return bloqueado.prescribirSeguimientoPeriodico(datos);
                }
                assertEquals(DTO_F2, datos);
                assertTrue(registroExplicito.compareAndSet(true, false), "F2 requiere el clic explícito");
                return P2;
            };
            activar();
            enviar();
            bloqueado.retencion.esperarEntrada();
            enEdt(() -> {
                control.desactivar();
                control.activar();
                assertEquals(VACIO, vista.leerFormulario());
                disponibilidad(vista, false);
                rellenar(vista, F2);
                intentarAccionesOcupadas(F2);
            });
            comprobarEnvios(dtoF());
            liberarYEsperarResultado(bloqueado);
            comprobarEnvios(dtoF());
            enEdt(() -> {
                disponibilidad(vista, true);
                assertEquals("", mensaje());
                assertEquals(F2, vista.leerFormulario());
                registroExplicito.set(true);
                registrar(vista).doClick(0);
            });
        }
        confirmado(P2);
        assertFalse(registroExplicito.get(), "El contrato debe consumir la autorización del envío explícito");
        comprobarEnvios(dtoF(), DTO_F2);
    }

    @ParameterizedTest
    @EnumSource(Resultado.class)
    void separaOperacionesDeSesionesIgualesPorValor(Resultado resultado) {
        assertNotSame(a, b);
        assertEquals(a, b);
        try (var primera = new RegistroRetenido(resultado);
                var segunda = new RegistroRetenido(Resultado.EXITO)) {
            contratoA = primera;
            contratoB = datos -> {
                segunda.prescribirSeguimientoPeriodico(datos);
                return P2;
            };
            activar();
            enviar();
            primera.retencion.esperarEntrada();
            enEdt(() -> {
                control.desactivar();
                sesion.set(b);
                control.activar();
                disponibilidad(vista, true);
            });
            enviar(F2);
            segunda.retencion.esperarEntrada();
            comprobarEnvios(dtoF(), DTO_F2);
            assertEquals(List.of(dtoF()), primera.datosRecibidos);
            assertEquals(List.of(DTO_F2), segunda.datosRecibidos);
            String mensajeB = edt(this::mensaje);
            liberarYEsperarResultado(primera);
            enEdt(() -> {
                disponibilidad(vista, false);
                assertEquals(F2, vista.leerFormulario());
                assertEquals(mensajeB, mensaje());
                assertTrue(cierres.isEmpty());
            });
            comprobarEnvios(dtoF(), DTO_F2);
            segunda.retencion.comprobarRetenida();
            segunda.close();
            confirmado(P2);
            segunda.retencion.comprobarResultadoNominal();
            assertEquals(List.of(dtoF()), primera.datosRecibidos);
            assertEquals(List.of(DTO_F2), segunda.datosRecibidos);
        }
        comprobarEnvios(dtoF(), DTO_F2);
        enEdt(() -> assertTrue(cierres.isEmpty()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void terminaAccesoVigenteAunqueCambieElContexto(boolean reentrar) {
        try (var bloqueado = new RegistroRetenido(Resultado.DENEGADO)) {
            contratoA = bloqueado;
            activar();
            enviar();
            bloqueado.retencion.esperarEntrada();
            if (reentrar) {
                enEdt(() -> {
                    control.desactivar();
                    control.activar();
                    rellenar(vista, F);
                });
            }
            liberarYEsperarResultado(bloqueado);
            enEdt(() -> {
                assertEquals(1, cierres.size());
                assertSame(a, cierres.getFirst().sesion());
                assertFalse(cierres.getFirst().completada());
                disponibilidad(vista, false);
                assertEquals(VACIO, vista.leerFormulario());
                assertEquals("", mensaje());
            });
        }
        assertEquals(List.of(dtoF()), llamadas);
    }

    private void liberarYEsperarResultado(RegistroRetenido bloqueado) {
        bloqueado.retencion.comprobarRetenida();
        var terminado = new CountDownLatch(1);
        // Con la entrada retenida y sin otras acciones EDT, la próxima consulta corresponde a done().
        llegadaResultado.set(terminado);
        bloqueado.close();
        esperar(terminado);
        bloqueado.retencion.comprobarResultadoNominal();
    }

    private void intentarAccionesOcupadas(EntradaFormulario esperado) {
        disponibilidad(vista, false);
        assertEquals("Registrando...", registrar(vista).getText());
        registrar(vista).doClick(0);
        boton(vista, "Limpiar").doClick(0);
        evento(registrar(vista));
        evento(boton(vista, "Limpiar"));
        disponibilidad(vista, false);
        assertEquals(esperado, vista.leerFormulario());
    }

    private void activar() {
        enEdt(control::activar);
    }

    private void enviar() {
        enviar(F);
    }

    private void enviar(EntradaFormulario formulario) {
        enEdt(() -> {
            rellenar(vista, formulario);
            registrar(vista).doClick(0);
        });
    }

    private String mensaje() {
        return areaMensaje(vista).getText();
    }

    private void confirmado(PrescripcionSeguimientoDto respuesta) {
        String esperado = "Prescripción registrada. Identificador: " + respuesta.idPrescripcion();
        hasta(() -> mensaje().equals(esperado));
        enEdt(() -> {
            assertEquals(esperado, mensaje());
            disponibilidad(vista, true);
            assertEquals(VACIO, vista.leerFormulario());
        });
    }

    private void comprobarRechazo(String aviso) {
        hasta(() -> mensaje().contains(aviso));
        enEdt(() -> {
            assertFalse(mensaje().contains("DETALLE-PRIVADO"));
            assertFalse(mensaje().contains("Identificador:"));
            assertEquals(F, vista.leerFormulario());
            disponibilidad(vista, true);
        });
    }

    private void validar(Runnable cambio, String aviso) {
        activar();
        enEdt(() -> {
            rellenar(vista, F);
            cambio.run();
            var anterior = vista.leerFormulario();
            registrar(vista).doClick(0);
            assertTrue(mensaje().contains(aviso), mensaje());
            assertEquals(anterior, vista.leerFormulario());
            disponibilidad(vista, true);
        });
        comprobarEnvios();
    }

    private void comprobarEnvios(DatosPrescripcionSeguimientoDto... esperados) {
        try {
            int pendientes = esperados.length - enviosObservados;
            assertTrue(nuevosEnvios.tryAcquire(pendientes, 5, TimeUnit.SECONDS), "Faltan envíos esperados");
            enviosObservados = esperados.length;
            assertEquals(List.of(esperados), llamadas);
            assertFalse(nuevosEnvios.tryAcquire(150, TimeUnit.MILLISECONDS), "Se observó un envío adicional");
            assertEquals(List.of(esperados), llamadas);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    private static DatosPrescripcionSeguimientoDto dtoF() {
        return dto(F.prioridad(), F.unidad(), F.fechaInicio(), 1, 3);
    }

    private static DatosPrescripcionSeguimientoDto dto(PrioridadDto prioridad, UnidadPeriodicidadDto unidad,
            String fecha, int intervalo, int numero) {
        return new DatosPrescripcionSeguimientoDto(F.dniPaciente(), F.codigoTipoPrueba(), F.indicacionClinica(),
                F.justificacion(), prioridad, LocalDate.parse(fecha), intervalo, unidad, numero);
    }

    private record Cierre(SesionUsuario sesion, boolean completada) { }

    private enum Resultado { EXITO, RECHAZO, TECNICO, DENEGADO }

    private static final class RegistroRetenido implements GestionSeguimientoPeriodico, AutoCloseable {
        private final Retencion retencion = new Retencion();
        private final List<DatosPrescripcionSeguimientoDto> datosRecibidos = new CopyOnWriteArrayList<>();
        private final Resultado resultado;

        RegistroRetenido(Resultado resultado) {
            this.resultado = resultado;
        }

        @Override
        public PrescripcionSeguimientoDto prescribirSeguimientoPeriodico(DatosPrescripcionSeguimientoDto datos) {
            datosRecibidos.add(datos);
            retencion.esperarLiberacion();
            return switch (resultado) {
                case EXITO -> P1;
                case RECHAZO -> throw new IllegalArgumentException();
                case TECNICO -> throw new IllegalStateException();
                case DENEGADO -> throw new SecurityException();
            };
        }

        @Override
        public void close() {
            retencion.close();
        }
    }
}
