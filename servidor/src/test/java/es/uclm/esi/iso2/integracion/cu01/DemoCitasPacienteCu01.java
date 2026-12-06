package es.uclm.esi.iso2.integracion.cu01;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Lanzador de pruebas manuales. Las credenciales y los datos pertenecen al entorno de pruebas. */
public final class DemoCitasPacienteCu01 {

    public static final String PACIENTE = "12345678A";
    public static final String SEGUNDO = "99999999R";
    public static final String SIN_CITAS = "11111111H";
    public static final String CLAVE_PACIENTE = "paciente123";
    public static final String MEDICO = "MED-101";
    public static final LocalDate FECHA = LocalDate.of(2028, 2, 29);

    private DemoCitasPacienteCu01() { }

    public static void main(String[] args) {
        var entorno = preparar();
        Thread.ofPlatform().daemon().name("control-demo-cu01").start(entorno::leerComandos);
        entorno.aplicacion().iniciar();
    }

    public static Entorno preparar() {
        var entorno = new Entorno();
        entorno.cargarDatos();
        return entorno;
    }

    public static final class Entorno {
        private final AtomicLong nanos = new AtomicLong();
        private final AtomicReference<Pausa> pausa = new AtomicReference<>();
        private final ComposicionCitasAdministrativas.ConCitasPaciente servidor;

        private Entorno() {
            var proveedor = new ProveedorSSOMock();
            var autenticacion = new AutenticacionSSOService((dni, contrasena) -> {
                if ((SEGUNDO.equals(dni) || SIN_CITAS.equals(dni)) && CLAVE_PACIENTE.equals(contrasena)) {
                    return Rol.PACIENTE;
                }
                return proveedor.autenticar(dni, contrasena);
            });
            var sesiones = new ServicioSesiones(autenticacion, Clock.systemUTC(), nanos::get, new SecureRandom(),
                    Duration.ofMinutes(30), Duration.ofHours(8));
            servidor = ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                    () -> Optional.of(MEDICO), tipo -> List.of("RX", "ECO", "RM").contains(tipo), sesiones);
        }

        public ComposicionCitasAdministrativas.ConCitasPaciente servidor() {
            return servidor;
        }

        public AplicacionCliente aplicacion() {
            var administracion = servidor.administrativa();
            return AplicacionCliente.conCitasPaciente(servidor.sesiones(), this::vincularCitas,
                    administracion.citas(), administracion.solicitudes(), administracion.pacientes(),
                    administracion.agendas());
        }

        public void expirarPorInactividad() {
            nanos.addAndGet(Duration.ofMinutes(30).toNanos());
        }

        public boolean retenerSiguienteConsulta() {
            return pausa.compareAndSet(null, new Pausa());
        }

        public boolean esperarConsultaRetenida() throws InterruptedException {
            var actual = pausa.get();
            return actual != null && actual.retenida().await(5, TimeUnit.SECONDS);
        }

        public void liberarConsulta() {
            Pausa anterior = pausa.getAndSet(null);
            if (anterior != null) {
                anterior.liberar().countDown();
            }
        }

        private void cargarDatos() {
            var pacientes = servidor.administrativa().pacientes();
            pacientes.darAltaPaciente(PACIENTE, datos("Ana", "Ruiz", "600000001", "ana@example.test"));
            pacientes.darAltaPaciente(SEGUNDO, datos("Eva", "Vega", "600000002", "eva@example.test"));
            pacientes.darAltaPaciente(SIN_CITAS, datos("Luis", "Díaz", "600000003", "luis@example.test"));

            String referencia = servidor.sesiones().abrirSesion(PACIENTE, CLAVE_PACIENTE).orElseThrow().referencia();
            CitasPaciente paciente = servidor.citasPaciente(referencia);
            try {
                asignar(PACIENTE, "RX", 9);
                paciente.confirmarCita(asignar(PACIENTE, "ECO", 10));
                paciente.solicitarCambioCita(asignar(PACIENTE, "RM", 11), "Preferencia de mañana");
                paciente.cancelarCita(asignar(PACIENTE, "RX", 12));
                asignar(SEGUNDO, "ECO", 13);
            } finally {
                servidor.sesiones().cerrarSesion(referencia);
            }
        }

        private DatosPacienteDto datos(String nombre, String apellidos, String telefono, String correo) {
            return new DatosPacienteDto(nombre, apellidos, LocalDate.of(1990, 4, 12), telefono, correo);
        }

        private String asignar(String dni, String tipo, int hora) {
            var administrativo = servidor.administrativa();
            var solicitud = administrativo.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                    dni, tipo, "Indicación ficticia", "Prueba de interfaz", PrioridadDto.ORDINARIO));
            var hueco = administrativo.agendas().habilitarHuecoAgenda(MEDICO, FECHA,
                    LocalTime.of(hora, 0), LocalTime.of(hora, 30));
            return administrativo.citas().asignarCita(solicitud.idSolicitud(), hueco.idHueco()).idCita();
        }

        private CitasPaciente vincularCitas(String referencia) {
            var real = servidor.citasPaciente(referencia);
            return new CitasPaciente() {
                @Override public List<CitaPacienteDto> consultarCitas() {
                    var citas = real.consultarCitas();
                    Pausa activa = pausa.get();
                    if (activa != null && activa.usada().compareAndSet(false, true)) {
                        activa.retenida().countDown();
                        System.out.println("Respuesta real retenida. Escriba liberar al terminar el cambio de usuario.");
                        try {
                            if (!activa.liberar().await(2, TimeUnit.MINUTES)) {
                                pausa.compareAndSet(activa, null);
                            }
                        } catch (InterruptedException fallo) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException("Consulta interrumpida");
                        }
                    }
                    return citas;
                }
                @Override public boolean confirmarCita(String id) { return real.confirmarCita(id); }
                @Override public boolean solicitarCambioCita(String id, String motivo) {
                    return real.solicitarCambioCita(id, motivo);
                }
                @Override public boolean cancelarCita(String id) { return real.cancelarCita(id); }
            };
        }

        private void leerComandos() {
            System.out.println("Controles de prueba: expirar, retener, liberar");
            // System.in pertenece al proceso. El hilo daemon termina al llegar a EOF o al salir de la JVM.
            @SuppressWarnings("resource")
            var entrada = new Scanner(System.in);
            while (entrada.hasNextLine()) {
                switch (entrada.nextLine().strip()) {
                    case "expirar" -> {
                        expirarPorInactividad();
                        System.out.println("Reloj avanzado 30 minutos. Pulse Actualizar en la ventana.");
                    }
                    case "retener" -> {
                        boolean armada = retenerSiguienteConsulta();
                        System.out.println(armada ? "Pulse Actualizar para retener la próxima respuesta."
                                : "Primero libere la pausa anterior.");
                    }
                    case "liberar" -> liberarConsulta();
                    default -> System.out.println("Controles de prueba: expirar, retener, liberar");
                }
            }
        }
    }

    private record Pausa(AtomicBoolean usada, CountDownLatch retenida, CountDownLatch liberar) {
        Pausa() { this(new AtomicBoolean(), new CountDownLatch(1), new CountDownLatch(1)); }
    }
}
