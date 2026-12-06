package es.uclm.esi.iso2.cliente.util;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;

import javax.swing.*;

import es.uclm.esi.iso2.cliente.controlador.ControladorRealizacionPruebas;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaRealizacionPruebas;
import es.uclm.esi.iso2.contratos.*;

public final class EntornoRealizacion {
    public static final String OPCION = "Registrar realización de pruebas";
    public static final String REGISTRAR = "Registrar realización";
    public static final LocalDate DIA = LocalDate.of(2026, 2, 10);
    public static final LocalDate BISIESTO = LocalDate.of(2028, 2, 29);
    public static final LocalDateTime FECHA_C1 = DIA.atTime(9, 15, 12, 123456789);
    public static final RegistroRealizacionDto RESULTADO =
            new RegistroRealizacionDto("PRUEBA-51", DIA.atTime(15, 16, 17));
    public static final CitaRealizacionDto C1 = cita("C1", DIA, EstadoCitaDto.PROGRAMADA);
    public static final CitaRealizacionDto C2 = cita("C2", DIA, EstadoCitaDto.CONFIRMADA);

    public static final class Contrato implements GestionRealizacionPruebas {
        public final List<LocalDate> consultas = new CopyOnWriteArrayList<>();
        public final List<DatosRealizacionPruebaDto> registros = new CopyOnWriteArrayList<>();
        public volatile Function<LocalDate, List<CitaRealizacionDto>> responderConsulta = fecha -> List.of(C1, C2);
        public volatile Function<DatosRealizacionPruebaDto, RegistroRealizacionDto> responderRegistro = datos -> {
            throw new AssertionError("Registro inesperado");
        };

        @Override public List<CitaRealizacionDto> consultarCitas(LocalDate fecha) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            consultas.add(fecha);
            return responderConsulta.apply(fecha);
        }

        @Override public RegistroRealizacionDto registrarRealizacion(DatosRealizacionPruebaDto datos) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            registros.add(datos);
            return responderRegistro.apply(datos);
        }
    }

    public final VistaRealizacionPruebas vista;
    public final Contrato contrato = new Contrato();
    public SesionUsuario sesion = new SesionUsuario(Rol.MEDICO);
    public GestionRealizacionPruebas enlace = contrato;
    public final List<Boolean> accesosTerminados = new CopyOnWriteArrayList<>();
    public final List<CountDownLatch> completados = new CopyOnWriteArrayList<>();
    public Predicate<CitaRealizacionDto> confirmar = cita -> true;
    public boolean rechazarLanzamiento;
    public final ControladorRealizacionPruebas control;

    public EntornoRealizacion() {
        this(Instant.parse("2026-02-10T10:00:00Z"));
    }

    public EntornoRealizacion(Instant instante) {
        this(null, instante);
    }

    public EntornoRealizacion(VistaRealizacionPruebas vista, Instant instante) {
        this.vista = vista != null ? vista : edt(() -> new VistaRealizacionPruebas(cita -> confirmar.test(cita)));
        control = edt(() -> new ControladorRealizacionPruebas(this.vista, () -> Optional.ofNullable(sesion),
                solicitada -> solicitada == sesion ? Optional.ofNullable(enlace) : Optional.empty(),
                (anterior, confirmada) -> {
                    assertTrue(SwingUtilities.isEventDispatchThread());
                    assertSame(sesion, anterior);
                    accesosTerminados.add(confirmada);
                    sesion = null;
                }, Clock.fixed(instante, ZoneOffset.UTC), trabajo -> {
                    if (rechazarLanzamiento) {
                        throw new java.util.concurrent.RejectedExecutionException("Fallo local de prueba");
                    }
                    var fin = new CountDownLatch(1);
                    trabajo.addPropertyChangeListener(evento -> {
                        if ("state".equals(evento.getPropertyName())
                                && evento.getNewValue() == SwingWorker.StateValue.DONE) {
                            assertTrue(SwingUtilities.isEventDispatchThread());
                            fin.countDown();
                        }
                    });
                    completados.add(fin);
                    trabajo.execute();
                }));
        enEdt(control::activar);
    }

    public void esperarTrabajo(int indice) {
        hasta(() -> completados.size() > indice);
        esperar(completados.get(indice));
    }

    public static CitaRealizacionDto cita(String id, LocalDate fecha, EstadoCitaDto estado) {
        return new CitaRealizacionDto(id, "H-" + id, "PAC-" + id, "TIPO-" + id,
                fecha.atTime(FECHA_C1.toLocalTime()), estado);
    }

    public static DatosRealizacionPruebaDto datos(CitaRealizacionDto cita, String incidencia) {
        return new DatosRealizacionPruebaDto(cita.idCita(), cita.idHueco(), cita.fechaProgramada(), incidencia);
    }

    public static JTable tabla(VistaRealizacionPruebas vista) {
        return componentes(vista, JTable.class).getFirst();
    }

    public static JTextField fecha(VistaRealizacionPruebas vista) {
        return componentes(vista, JTextField.class).getFirst();
    }

    public static JTextArea incidencias(VistaRealizacionPruebas vista) {
        return componentes(vista, JTextArea.class).stream().filter(JTextArea::isEditable).findFirst().orElseThrow();
    }

    public static String mensaje(VistaRealizacionPruebas vista) {
        return componentes(vista, JTextArea.class).stream().filter(a -> !a.isEditable())
                .findFirst().orElseThrow().getText();
    }

    public void consultar() {
        enEdt(() -> boton(vista, "Consultar").doClick(0));
    }

    public void cargar() {
        consultar();
        hasta(() -> tabla(vista).getRowCount() == 2 && boton(vista, "Consultar").isEnabled());
    }

    public void seleccionar(int fila, String texto) {
        enEdt(() -> {
            tabla(vista).setRowSelectionInterval(fila, fila);
            incidencias(vista).setText(texto);
        });
    }

    public void registrar() {
        enEdt(() -> boton(vista, REGISTRAR).doClick(0));
    }

    public void esperarMensaje(String texto) {
        hasta(() -> mensaje(vista).contains(texto));
    }
}
