package es.uclm.esi.iso2.integracion.cu07;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.ADMIN;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.CLAVE;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.DNI_MEDICO;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.INACTIVIDAD;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.MEDICO;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.PACIENTE;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.TIPO;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.VIDA;
import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.ZONA;

import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.InvocationTargetException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Lanzador gráfico del escenario manual MAN-01 de CU07. */
public final class DemostracionSeguimientoPeriodicoCu07 {

    private DemostracionSeguimientoPeriodicoCu07() {
    }

    public static void main(String[] args) throws InterruptedException, InvocationTargetException {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("MAN-01 requiere un entorno gráfico.");
        }

        Clock reloj = Clock.system(ZONA);
        var sso = new AutenticacionSSOService(DemostracionSeguimientoPeriodicoCu07::autenticar);
        var sesiones = new ServicioSesiones(sso, reloj, new SecureRandom(), INACTIVIDAD, VIDA);
        var accesoCliente = new SesionesDemostracion(sesiones);
        ResolutorIdentidadProfesional resolutor = dni -> DNI_MEDICO.equals(dni)
                ? Optional.of(MEDICO) : Optional.empty();

        try (var servidor = ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(
                () -> sesiones.admitirMedico(accesoCliente.referenciaMedica.get())
                        .flatMap(resolutor::resolverIdMedicoAutorizado),
                TIPO::equals, sesiones, resolutor, reloj, Duration.ofSeconds(1))) {
            var citas = servidor.citasConSesiones();
            var administrativa = citas.administrativa();
            administrativa.pacientes().darAltaPaciente(PACIENTE,
                    new DatosPacienteDto("Ana", "Paciente ficticia", LocalDate.of(1990, 1, 1),
                            "600000001", "cu07@example.test"));

            var aplicacion = AplicacionCliente.conCitasPaciente(accesoCliente, citas::citasPaciente,
                    administrativa.citas(), administrativa.solicitudes(), administrativa.pacientes(),
                    administrativa.agendas(), null, null, citas::listasEspera, servidor::seguimientoPeriodico);
            servidor.iniciar();
            System.out.printf("MAN-01 · Fecha clínica al iniciar (%s): %s%n", ZONA, LocalDate.now(reloj));
            esperarCierreVentana(aplicacion);
        }
    }

    private static Rol autenticar(String dni, String clave) {
        if (!CLAVE.equals(clave)) {
            return null;
        }
        return switch (dni) {
            case DNI_MEDICO -> Rol.MEDICO;
            case ADMIN -> Rol.ADMINISTRATIVO;
            default -> null;
        };
    }

    private static void esperarCierreVentana(AplicacionCliente aplicacion)
            throws InterruptedException, InvocationTargetException {
        var cerrada = new CountDownLatch(1);
        var ventanasPrevias = Set.of(Frame.getFrames());
        aplicacion.iniciar();
        // iniciar() encola la creación antes que esta tarea en el EDT.
        SwingUtilities.invokeAndWait(() -> {
            var ventana = Arrays.stream(Frame.getFrames())
                    .filter(JFrame.class::isInstance)
                    .filter(frame -> !ventanasPrevias.contains(frame))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No se abrió la ventana de MAN-01."));
            ventana.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent evento) {
                    cerrada.countDown();
                }
            });
            if (!ventana.isDisplayable()) {
                cerrada.countDown();
            }
        });
        cerrada.await();
    }

    /** Conserva la referencia real de acceso para la identidad que utiliza CU06. */
    private static final class SesionesDemostracion implements GestionSesiones {
        private final ServicioSesiones servicio;
        private final AtomicReference<String> referenciaMedica = new AtomicReference<>();

        private SesionesDemostracion(ServicioSesiones servicio) {
            this.servicio = servicio;
        }

        @Override
        public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
            var resultado = servicio.abrirSesion(dni, contrasena);
            resultado.filter(sesion -> sesion.rol() == Rol.MEDICO)
                    .ifPresent(sesion -> referenciaMedica.set(sesion.referencia()));
            return resultado;
        }

        @Override
        public void cerrarSesion(String referencia) {
            servicio.cerrarSesion(referencia);
            referenciaMedica.compareAndSet(referencia, null);
        }
    }
}
