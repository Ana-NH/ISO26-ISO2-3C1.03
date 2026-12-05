package es.uclm.esi.iso2.integracion.cu07;

import java.awt.Component;
import java.awt.Container;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.swing.*;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.configuracion.PanelClienteCu07Prueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico.EntradaFormulario;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

class SeguimientoPeriodicoClienteCu07IntegracionTest {
    private static final String CU07 = "Prescribir seguimiento periódico";
    private final AtomicLong nanos = new AtomicLong();
    private final AtomicReference<String> referenciaMedica = new AtomicReference<>();
    private final AtomicInteger registros = new AtomicInteger();
    private final AtomicReference<PrescripcionSeguimientoDto> respuesta = new AtomicReference<>();
    private final AtomicReference<String> dniResuelto = new AtomicReference<>();
    private final AtomicReference<AssertionError> errorDecorador = new AtomicReference<>();
    private final RelojPasadas reloj = new RelojPasadas();
    private final ServicioSesionesObservado sesiones = new ServicioSesionesObservado();

    @AfterEach
    void comprobarInfraestructura() {
        assertNull(errorDecorador.get(), () -> "Falló el decorador CU07: " + errorDecorador.get());
        reloj.comprobarSinErrores();
    }

    @Test
    void registraHoyDesdeSwingYPublicaEnCu15() {
        try (var servidor = componer(true)) {
            var lista = listaAdministrativa(servidor);
            assertTrue(lista.consultarListaEspera().isEmpty());
            var pantalla = entrar(servidor);
            enviar(pantalla, PACIENTE, TIPO, HOY, 1);
            String plan = esperarRegistro(pantalla);
            comprobarLista(lista, plan, 1);
        }
    }

    @Test
    void emiteAlVencerYSinSesionMedica() throws InterruptedException {
        var servidor = componer(true);
        try (servidor) {
            var lista = listaAdministrativa(servidor);
            var pantalla = entrar(servidor);
            enviar(pantalla, PACIENTE, TIPO, MANANA, 2);
            String plan = esperarRegistro(pantalla);
            assertTrue(lista.consultarListaEspera().isEmpty());
            enEdt(() -> boton(pantalla.vista().getParent(), "Cerrar sesión").doClick(0));
            hasta(() -> pantalla.inicio().isVisible()
                    && boton(pantalla.inicio(), "Iniciar sesión").isEnabled());
            assertTrue(sesiones.real.admitirMedico(referenciaMedica.get()).isEmpty());

            try {
                reloj.observar = true;
                servidor.iniciar();
                reloj.siguiente().countDown();  // Permite la primera revisión del 31/01.
                verificarPasada(lista, plan, 0, MANANA);
                verificarPasada(lista, plan, 1, MANANA);
                verificarPasada(lista, plan, 1, MANANA.plusMonths(1));
                verificarPasada(lista, plan, 2, MANANA.plusMonths(1));
                verificarPasada(lista, plan, 2, MANANA.plusMonths(1));
                assertEquals(1, registros.get());
                assertTrue(sesiones.real.admitirMedico(referenciaMedica.get()).isEmpty());
            } finally {
                reloj.liberar();
            }
        }
        reloj.comprobarSinErrores();
        assertThrows(IllegalStateException.class, servidor::iniciar);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rechazaReferenciasClinicasReales(boolean paciente) {
        try (var servidor = componer(true)) {
            var pantalla = entrar(servidor);
            var datos = enviar(pantalla, paciente ? "00000000T" : PACIENTE,
                    paciente ? TIPO : "NO-EXISTE", HOY, 3);
            hasta(() -> mensaje(pantalla).contains("fue rechazada"));
            enEdt(() -> {
                assertEquals(datos, pantalla.vista().leerFormulario());
                assertTrue(boton(pantalla.vista(), "Registrar prescripción").isEnabled());
                assertFalse(mensaje(pantalla).contains("Identificador:"));
            });
            comprobarSinRegistro(servidor);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rechazaSesionRevocadaOExpiradaDesdeSwing(boolean revocar) {
        try (var servidor = componer(true)) {
            var pantalla = entrar(servidor);
            String referencia = referenciaMedica.get();
            assertEquals(0, nanos.get());
            assertEquals(Optional.of(DNI_MEDICO), sesiones.real.admitirMedico(referencia));
            assertNull(dniResuelto.get());
            if (revocar) {
                sesiones.real.cerrarSesion(referencia);
            } else {
                nanos.addAndGet(INACTIVIDAD.toNanos());
            }
            enviar(pantalla, PACIENTE, TIPO, HOY, 3);
            comprobarDenegacion(pantalla);
            assertNull(dniResuelto.get(), "La referencia inválida no debe llegar al resolutor profesional");
            comprobarSinRegistro(servidor);
        }
    }

    @Test
    void rechazaIdentidadProfesionalAusente() {
        try (var servidor = componer(false)) {
            var pantalla = entrar(servidor);
            enviar(pantalla, PACIENTE, TIPO, HOY, 3);
            comprobarDenegacion(pantalla);
            assertEquals(DNI_MEDICO, dniResuelto.get());
            comprobarSinRegistro(servidor);
        }
    }

    private ComposicionCitasAdministrativas.ConSeguimientoPeriodico componer(boolean profesionalDisponible) {
        ResolutorIdentidadProfesional resolver = dni -> {
            dniResuelto.set(dni);
            return profesionalDisponible && DNI_MEDICO.equals(dni) ? Optional.of(MEDICO) : Optional.empty();
        };
        var servidor = ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(
                Optional::empty, TIPO::equals, sesiones.real, resolver, reloj, Duration.ofMillis(20));
        servidor.citasConSesiones().administrativa().pacientes().darAltaPaciente(PACIENTE,
                new DatosPacienteDto("Ana", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "ana@example.test"));
        return servidor;
    }

    private Pantalla entrar(ComposicionCitasAdministrativas.ConSeguimientoPeriodico servidor) {
        var aplicacion = AplicacionCliente.conCitasPaciente(sesiones, servidor.citasConSesiones()::citasPaciente,
                null, null, null, null, null, null, servidor.citasConSesiones()::listasEspera, ref -> {
                    var contrato = servidor.seguimientoPeriodico(ref);
                    return datos -> {
                        registros.incrementAndGet();
                        try {
                            assertFalse(SwingUtilities.isEventDispatchThread());
                            var resultado = contrato.prescribirSeguimientoPeriodico(datos);
                            respuesta.set(resultado);
                            return resultado;
                        } catch (AssertionError error) {
                            errorDecorador.compareAndSet(null, error);
                            throw error;
                        }
                    };
                });
        var pantalla = edt(() -> {
            var panel = PanelClienteCu07Prueba.montar(aplicacion);
            var inicio = componentes(panel, VistaInicioSesion.class).getFirst();
            componentes(inicio, JTextField.class).stream().filter(c -> !(c instanceof JPasswordField))
                    .findFirst().orElseThrow().setText(DNI_MEDICO);
            componentes(inicio, JPasswordField.class).getFirst().setText(CLAVE);
            boton(inicio, "Iniciar sesión").doClick(0);
            return new Pantalla(panel, inicio, componentes(panel, VistaSeguimientoPeriodico.class).getFirst());
        });
        hasta(() -> boton(pantalla.panel(), CU07).isVisible());
        enEdt(() -> boton(pantalla.panel(), CU07).doClick(0));
        return pantalla;
    }

    private static EntradaFormulario enviar(Pantalla pantalla, String dni, String tipo, LocalDate fecha, int total) {
        var entrada = new EntradaFormulario(dni, tipo, "Control ficticio", "Seguimiento de prueba",
                PrioridadDto.ORDINARIO, fecha.toString(), "1", UnidadPeriodicidadDto.MESES, Integer.toString(total));
        enEdt(() -> {
            var vista = pantalla.vista();
            var campos = componentes(vista, JTextField.class);
            campos.get(0).setText(entrada.dniPaciente());
            campos.get(1).setText(entrada.codigoTipoPrueba());
            campos.get(2).setText(entrada.fechaInicio());
            campos.get(3).setText(entrada.intervalo());
            campos.get(4).setText(entrada.numeroPruebas());
            var areas = componentes(vista, JTextArea.class).stream().filter(JTextArea::isEditable).toList();
            areas.get(0).setText(entrada.indicacionClinica());
            areas.get(1).setText(entrada.justificacion());
            componentes(vista, JRadioButton.class).get(entrada.prioridad().ordinal()).setSelected(true);
            componentes(vista, JComboBox.class).getFirst().setSelectedItem(entrada.unidad());
            assertEquals(entrada, vista.leerFormulario());
            boton(vista, "Registrar prescripción").doClick(0);
        });
        return entrada;
    }

    private String esperarRegistro(Pantalla pantalla) {
        hasta(() -> respuesta.get() != null
                && mensaje(pantalla).equals("Prescripción registrada. Identificador: " + respuesta.get().idPrescripcion()));
        assertEquals(1, registros.get());
        String id = respuesta.get().idPrescripcion();
        assertFalse(id.isBlank());
        assertEquals("Prescripción registrada. Identificador: " + id, edt(() -> mensaje(pantalla)));
        return id;
    }

    private static void comprobarDenegacion(Pantalla pantalla) {
        hasta(() -> pantalla.inicio().isVisible()
                && componentes(pantalla.inicio(), JTextArea.class).getFirst().getText().contains("denegado el acceso")
                && boton(pantalla.inicio(), "Iniciar sesión").isEnabled());
        enEdt(() -> {
            assertFalse(pantalla.vista().getParent().isVisible());
            assertFalse(mensaje(pantalla).contains("Identificador:"));
        });
    }

    private void comprobarSinRegistro(ComposicionCitasAdministrativas.ConSeguimientoPeriodico servidor) {
        assertEquals(1, registros.get());
        assertNull(respuesta.get());
        assertTrue(listaAdministrativa(servidor).consultarListaEspera().isEmpty());
    }

    private GestionListasEspera listaAdministrativa(ComposicionCitasAdministrativas.ConSeguimientoPeriodico servidor) {
        String referencia = sesiones.real.abrirSesion(ADMIN, CLAVE).orElseThrow().referencia();
        return servidor.citasConSesiones().listasEspera(referencia);
    }

    private void verificarPasada(GestionListasEspera lista, String plan, int cantidad, LocalDate fechaSiguiente)
            throws InterruptedException {
        var lectura = reloj.siguiente();
        try {
            comprobarLista(lista, plan, cantidad);
            reloj.fijar(fechaSiguiente);
        } finally {
            lectura.countDown();
        }
    }

    private static void comprobarLista(GestionListasEspera lista, String plan, int cantidad) {
        var solicitudes = lista.consultarListaEspera();
        var esperados = new ArrayList<String>();
        for (int ocurrencia = 1; ocurrencia <= cantidad; ocurrencia++) {
            esperados.add("SOL-SEG-" + plan + "-" + ocurrencia);
        }
        assertEquals(esperados, solicitudes.stream().map(SolicitudPendienteDto::idSolicitud).sorted().toList());
        for (var solicitud : solicitudes) {
            assertEquals(PACIENTE, solicitud.dniPaciente());
            assertEquals(TIPO, solicitud.codigoTipoPrueba());
            assertEquals(MEDICO, solicitud.idMedicoSolicitante());
            assertEquals(PrioridadDto.ORDINARIO, solicitud.prioridad());
        }
    }

    private static String mensaje(Pantalla pantalla) {
        return componentes(pantalla.vista(), JTextArea.class).stream().filter(a -> !a.isEditable())
                .findFirst().orElseThrow().getText();
    }

    private static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText()))
                .findFirst().orElseThrow(() -> new AssertionError("Botón ausente: " + texto));
    }

    private static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo) {
        List<T> resultado = new ArrayList<>();
        if (tipo.isInstance(raiz)) {
            resultado.add(tipo.cast(raiz));
        }
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                resultado.addAll(componentes(hijo, tipo));
            }
        }
        return resultado;
    }

    private static <T> T edt(Supplier<T> tarea) {
        assertFalse(SwingUtilities.isEventDispatchThread(), "La espera debe realizarse fuera del EDT");
        FutureTask<T> futuro = new FutureTask<>(tarea::get);
        SwingUtilities.invokeLater(futuro);
        try {
            return futuro.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            futuro.cancel(false);
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof AssertionError error) {
                throw error;
            }
            throw new AssertionError(ex.getCause());
        } catch (TimeoutException ex) {
            futuro.cancel(false);
            throw new AssertionError("El EDT no respondió", ex);
        }
    }

    private static void enEdt(Runnable tarea) {
        edt(() -> {
            tarea.run();
            return null;
        });
    }

    private static void hasta(BooleanSupplier condicion) {
        assertFalse(SwingUtilities.isEventDispatchThread(), "La espera debe realizarse fuera del EDT");
        var lista = new CompletableFuture<Void>();
        var timer = new AtomicReference<Timer>();
        FutureTask<Void> inicio = new FutureTask<>(() -> {
            try {
                if (!lista.isDone()) {
                    Timer sondeo = new Timer(10, e -> {
                        if (!lista.isDone()) {
                            try {
                                if (condicion.getAsBoolean()) {
                                    lista.complete(null);
                                }
                            } catch (AssertionError | RuntimeException ex) {
                                lista.completeExceptionally(ex);
                            }
                        }
                    });
                    timer.set(sondeo);
                    sondeo.start();
                }
            } catch (AssertionError | RuntimeException ex) {
                lista.completeExceptionally(ex);
            }
            return null;
        });
        SwingUtilities.invokeLater(inicio);
        try {
            lista.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new AssertionError("No se observó el estado esperado", ex);
        } finally {
            lista.cancel(false);
            inicio.cancel(false);
            // La limpieza queda detrás de cualquier creación que ya hubiera comenzado.
            SwingUtilities.invokeLater(() -> {
                Timer sondeo = timer.getAndSet(null);
                if (sondeo != null) {
                    sondeo.stop();
                }
            });
        }
    }

    private record Pantalla(JPanel panel, VistaInicioSesion inicio, VistaSeguimientoPeriodico vista) { }

    private final class ServicioSesionesObservado implements GestionSesiones {
        private final es.uclm.esi.iso2.servicio.ServicioSesiones real = sesiones(nanos);

        @Override
        public Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
            var resultado = real.abrirSesion(dni, clave);
            resultado.filter(sesion -> sesion.rol() == Rol.MEDICO)
                    .ifPresent(sesion -> referenciaMedica.set(sesion.referencia()));
            return resultado;
        }

        @Override
        public void cerrarSesion(String referencia) {
            real.cerrarSesion(referencia);
        }
    }

    private static final class RelojPasadas extends RelojCu07 {
        private static final String HILO_PROGRAMADOR = "cu07-seguimiento-periodico";
        private final LinkedBlockingQueue<CountDownLatch> entradas = new LinkedBlockingQueue<>();
        private final AtomicReference<Throwable> error = new AtomicReference<>();
        private Thread programador;
        private CountDownLatch lecturaActiva;
        private volatile boolean observar;

        @Override
        public Instant instant() {
            CountDownLatch lectura;
            synchronized (this) {
                Thread actual = Thread.currentThread();
                if (!observar || !HILO_PROGRAMADOR.equals(actual.getName())) {
                    return super.instant();
                }
                if (programador == null) {
                    programador = actual;
                }
                if (programador != actual) {
                    throw registrarError(new AssertionError("Cambió el hilo del programador"));
                }
                lectura = new CountDownLatch(1);
                lecturaActiva = lectura;
                entradas.add(lectura);
            }
            try {
                if (!lectura.await(30, TimeUnit.SECONDS)) {
                    throw registrarError(new AssertionError("Venció la retención del reloj clínico"));
                }
                return super.instant();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw registrarError(new AssertionError(ex));
            } catch (RuntimeException ex) {
                throw registrarError(new AssertionError(ex));
            }
        }

        CountDownLatch siguiente() throws InterruptedException {
            // Una sola lectura clínica inicia cada pasada y el ejecutor usa un hilo con demora fija.
            var lectura = entradas.poll(5, TimeUnit.SECONDS);
            comprobarSinErrores();
            assertNotNull(lectura, "El programador no inició la siguiente revisión");
            return lectura;
        }

        private AssertionError registrarError(AssertionError fallo) {
            error.compareAndSet(null, fallo);
            return fallo;
        }

        void comprobarSinErrores() {
            assertNull(error.get(), () -> "Falló el reloj del programador: " + error.get());
        }

        synchronized void liberar() {
            observar = false;
            if (lecturaActiva != null) {
                lecturaActiva.countDown();
            }
        }
    }
}
