package es.uclm.esi.iso2.integracion.cu05;

import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas.ConSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosPrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudSeguimientoDto;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Lanzador gráfico de los recorridos MAN01–MAN09 de CU05. */
public final class DemoConsultaSeguimientoPacienteCu05 {
    private static final String A = "CU05-A";
    private static final String B = "CU05-B";
    private static final String C = "CU05-C";
    private static final String MEDICO = "CU05-MEDICO";
    private static final String CLAVE = "cu05-demo";
    private static final String RX = "RX-DEMO";
    private static final String ECO = "ECO-DEMO";
    private static final LocalDate INICIO = LocalDate.of(2026, 3, 3);
    private static final LocalDateTime CITA_INICIAL = INICIO.plusDays(3).atTime(10, 0);
    private static final LocalDateTime CITA_REPROGRAMADA = INICIO.plusDays(4).atTime(11, 0);
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private DemoConsultaSeguimientoPacienteCu05() {
    }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("La demostración de CU05 requiere un entorno gráfico.");
        }

        var reloj = new RelojClinico();
        var sesiones = new ServicioSesiones(DemoConsultaSeguimientoPacienteCu05::autenticar);
        try (var flujo = ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(
                () -> Optional.of(MEDICO), Set.of(RX, ECO)::contains, sesiones,
                DemoConsultaSeguimientoPacienteCu05::resolverMedico, reloj, Duration.ofMillis(100), 2)) {
            var administrativa = flujo.citasConSesiones().administrativa();
            for (String paciente : List.of(A, B, C)) {
                administrativa.pacientes().darAltaPaciente(paciente, new DatosPacienteDto(
                        paciente, "Paciente sintético", LocalDate.of(1990, 1, 1),
                        "000000000", paciente + "@example.test"));
            }

            var cambio = preparar(flujo, sesiones, reloj);
            System.out.printf("CU05 preparado. Accesos: %s, %s, %s y %s. Clave: %s%n", A, B, C, MEDICO, CLAVE);
            var aplicacion = AplicacionCliente.conConsultaSeguimientoPaciente(sesiones, flujo::consultaSeguimientoPaciente);
            esperarCierre(aplicacion, administrativa.citas(), cambio);
        }
    }

    private static CambioCita preparar(ConSeguimientoPeriodico flujo, ServicioSesiones sesiones, RelojClinico reloj)
            throws InterruptedException {
        String medico = sesiones.abrirSesion(MEDICO, CLAVE).orElseThrow().referencia();
        String paciente = sesiones.abrirSesion(A, CLAVE).orElseThrow().referencia();
        try {
            var seguimiento = flujo.seguimientoPeriodico(medico);
            String a1 = prescribir(seguimiento, A, RX, INICIO, 1, UnidadPeriodicidadDto.DIAS, 5);
            prescribir(seguimiento, A, RX, INICIO.plusWeeks(1), 2, UnidadPeriodicidadDto.SEMANAS, 4);
            prescribir(seguimiento, B, ECO, LocalDate.of(2026, 4, 1), 1, UnidadPeriodicidadDto.MESES, 2);

            var consulta = flujo.consultaSeguimientoPaciente(paciente);
            var administrativa = flujo.citasConSesiones().administrativa();
            var primera = administrativa.citas().asignarCita(esperarSolicitud(consulta, a1, 1),
                    hueco(administrativa, INICIO.atTime(9, 0)));
            reloj.fijar(INICIO.atTime(9, 5));
            var realizacion = flujo.citasConSesiones().conRealizacionPruebas(
                    DemoConsultaSeguimientoPacienteCu05::resolverMedico,
                    codigo -> RX.equals(codigo)
                            ? Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.RADIOGRAFIA, "Radiografía sintética"))
                            : Optional.empty(),
                    reloj).realizacionPruebas(medico);
            var citaRealizable = realizacion.consultarCitas(INICIO).stream()
                    .filter(cita -> primera.idCita().equals(cita.idCita())).findFirst().orElseThrow();
            realizacion.registrarRealizacion(new DatosRealizacionPruebaDto(citaRealizable.idCita(),
                    citaRealizable.idHueco(), citaRealizable.fechaProgramada(), null));

            reloj.fijar(INICIO.plusDays(2).atTime(8, 0));
            flujo.iniciar();
            var segunda = administrativa.citas().asignarCita(esperarSolicitud(consulta, a1, 2),
                    hueco(administrativa, CITA_INICIAL));
            esperarSolicitud(consulta, a1, 3);
            return new CambioCita(segunda.idCita(), hueco(administrativa, CITA_REPROGRAMADA));
        } finally {
            sesiones.cerrarSesion(paciente);
            sesiones.cerrarSesion(medico);
        }
    }

    private static String prescribir(GestionSeguimientoPeriodico seguimiento, String paciente, String tipo,
            LocalDate inicio, int intervalo, UnidadPeriodicidadDto unidad, int cantidad) {
        return seguimiento.prescribirSeguimientoPeriodico(new DatosPrescripcionSeguimientoDto(
                paciente, tipo, "Indicación sintética", "Demostración de CU05", PrioridadDto.ORDINARIO,
                inicio, intervalo, unidad, cantidad)).idPrescripcion();
    }

    private static String esperarSolicitud(ConsultaSeguimientoPaciente consulta, String plan, int ordinal)
            throws InterruptedException {
        long inicio = System.nanoTime();
        while (System.nanoTime() - inicio < TimeUnit.SECONDS.toNanos(5)) {
            var solicitud = consulta.consultarOcurrencias(plan, ordinal).orElseThrow()
                    .ocurrencias().getFirst().solicitud();
            if (solicitud.isPresent()) {
                return solicitud.map(SolicitudSeguimientoDto::idSolicitud).orElseThrow();
            }
            Thread.sleep(25);
        }
        throw new IllegalStateException("CU07 no emitió la solicitud del ordinal " + ordinal + ".");
    }

    private static String hueco(ComposicionCitasAdministrativas administrativa, LocalDateTime fecha) {
        return administrativa.agendas().habilitarHuecoAgenda(MEDICO, fecha.toLocalDate(),
                fecha.toLocalTime(), fecha.plusMinutes(15).toLocalTime()).idHueco();
    }

    private static void esperarCierre(AplicacionCliente aplicacion, GestionCitasAdministrativas citas, CambioCita cambio)
            throws Exception {
        var cerrada = new CountDownLatch(1);
        var ventanasPrevias = Set.of(Frame.getFrames());
        aplicacion.iniciar();
        SwingUtilities.invokeAndWait(() -> {
            var ventana = Arrays.stream(Frame.getFrames())
                    .filter(JFrame.class::isInstance).map(JFrame.class::cast)
                    .filter(frame -> !ventanasPrevias.contains(frame))
                    .findFirst().orElseThrow(() -> new IllegalStateException("No se abrió la ventana de CU05."));
            ventana.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent evento) {
                    cerrada.countDown();
                }
            });
            instalarMenu(ventana, citas, cambio);
            if (!ventana.isDisplayable()) {
                cerrada.countDown();
            }
        });
        cerrada.await();
    }

    private static void instalarMenu(JFrame ventana, GestionCitasAdministrativas citas, CambioCita cambio) {
        var accion = new JMenuItem("Reprogramar cita de A1, ordinal 2");
        accion.addActionListener(evento -> {
            try {
                var cita = citas.reprogramarCita(cambio.idCita(), cambio.huecoDestino());
                System.out.printf("MAN06 | CU13 | A1/2 | %s -> %s%n", CITA_INICIAL, cita.fecha());
                accion.setEnabled(false);
                JOptionPane.showMessageDialog(ventana, "Cita reprogramada. Pulse Actualizar en Seguimientos.");
            } catch (RuntimeException error) {
                JOptionPane.showMessageDialog(ventana, error.getMessage(), "Reprogramación de demostración",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        var menu = new JMenu("Demostración");
        menu.add(accion);
        var barra = new JMenuBar();
        barra.add(menu);
        ventana.setJMenuBar(barra);
    }

    private static Rol autenticar(String dni, String clave) {
        if (!CLAVE.equals(clave)) {
            return null;
        }
        return switch (dni) {
            case A, B, C -> Rol.PACIENTE;
            case MEDICO -> Rol.MEDICO;
            default -> null;
        };
    }

    private static Optional<String> resolverMedico(String dni) {
        return MEDICO.equals(dni) ? Optional.of(MEDICO) : Optional.empty();
    }

    private record CambioCita(String idCita, String huecoDestino) {
    }

    private static final class RelojClinico extends Clock {
        private volatile Instant instante = INICIO.atTime(8, 0).atZone(MADRID).toInstant();

        void fijar(LocalDateTime fecha) {
            instante = fecha.atZone(MADRID).toInstant();
        }

        @Override public ZoneId getZone() {
            return MADRID;
        }

        @Override public Clock withZone(ZoneId zona) {
            return Clock.fixed(instante, zona);
        }

        @Override public Instant instant() {
            return instante;
        }
    }
}
