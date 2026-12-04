package es.uclm.esi.iso2.cliente.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas.AgendaConsultada;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas.PacienteConsultado;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;

/** Coordina el panel de CU13. Su ciclo de vida se invoca en el EDT. */
public final class ControladorGestionCitasAdministrativas {

    private static final String ERROR_ACCESO = "Se requiere una sesión de personal administrativo.";
    private static final String ERROR_CONSULTA = "No se pudo completar la consulta. Inténtelo de nuevo.";
    private static final String ERROR_ESCRITURA =
            "No se pudo confirmar la operación. Consulte los listados antes de repetirla.";

    private final VistaGestionCitasAdministrativas vista;
    private final GestionCitasAdministrativas servicio;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final EstadoGestionCitasAdministrativas estado = new EstadoGestionCitasAdministrativas();
    private SesionUsuario sesionDeLaVista;
    private long contexto;
    private boolean iniciado;
    private boolean confirmando;
    private boolean operacionEnCurso;

    public ControladorGestionCitasAdministrativas(VistaGestionCitasAdministrativas vista,
            GestionCitasAdministrativas servicio, Supplier<Optional<SesionUsuario>> sesionActual) {
        this.vista = Objects.requireNonNull(vista);
        this.servicio = Objects.requireNonNull(servicio);
        this.sesionActual = Objects.requireNonNull(sesionActual);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alBuscarPaciente(this::buscarPaciente);
        vista.alBuscarHuecos(this::buscarHuecos);
        vista.alAsignar(this::asignar);
        vista.alReprogramar(this::reprogramar);
        vista.alCancelar(this::cancelar);
        vista.alCambiarSeleccion(this::actualizarControles);
        vista.alCambiarDni(() -> {
            mostrarPaciente(null);
            vista.mostrarMensaje(" ", false);
        });
        vista.alCambiarAgenda(() -> mostrarAgenda(null));
    }

    public void activar() {
        iniciar();
        contexto++;
        sesionDeLaVista = sesionActual.get()
                .filter(sesion -> sesion.rol() == Rol.ADMINISTRATIVO)
                .orElse(null);
        limpiar();
        if (sesionDeLaVista == null) {
            vista.mostrarMensaje(ERROR_ACCESO, true);
        }
    }

    public void desactivar() {
        exigirEdt();
        contexto++;
        sesionDeLaVista = null;
        limpiar();
    }

    private void buscarPaciente() {
        if (!puedeActuar()) {
            return;
        }
        String dni = vista.leerDni();
        mostrarPaciente(null);
        if (dni.isBlank()) {
            vista.mostrarMensaje("Introduzca el DNI del paciente.", true);
            return;
        }
        ejecutar(() -> consultarPaciente(dni), resultado -> {
            mostrarPaciente(resultado);
            vista.mostrarMensaje("Solicitudes pendientes: " + resultado.solicitudes().size()
                    + ". Citas: " + resultado.citas().size() + ".", false);
        }, "La consulta fue rechazada. Revise el DNI.", ERROR_CONSULTA);
    }

    private void buscarHuecos() {
        if (!puedeActuar()) {
            return;
        }
        mostrarAgenda(null);
        String idMedico = vista.leerIdMedico();
        if (idMedico.isBlank()) {
            vista.mostrarMensaje("Introduzca el ID del médico.", true);
            return;
        }
        LocalDate fecha;
        try {
            fecha = LocalDate.parse(vista.leerFecha());
        } catch (DateTimeParseException excepcion) {
            vista.mostrarMensaje("Introduzca una fecha válida con formato AAAA-MM-DD.", true);
            return;
        }
        ejecutar(() -> consultarAgenda(idMedico, fecha), resultado -> {
            mostrarAgenda(resultado);
            vista.mostrarMensaje("Huecos disponibles: " + resultado.huecos().size() + ".", false);
        }, "La consulta fue rechazada. Revise el médico y la fecha.", ERROR_CONSULTA);
    }

    private void asignar() {
        if (!puedeActuar()) {
            return;
        }
        SolicitudPendienteDto solicitud = solicitudSeleccionada();
        HuecoAgendaDto hueco = huecoSeleccionado();
        if (solicitud != null && hueco != null) {
            modificar(() -> servicio.asignarCita(solicitud.idSolicitud(), hueco.idHueco()), "Cita asignada.");
        }
    }

    private void reprogramar() {
        if (!puedeActuar()) {
            return;
        }
        CitaDto cita = citaSeleccionada();
        HuecoAgendaDto hueco = huecoSeleccionado();
        if (cita != null && hueco != null) {
            modificar(() -> servicio.reprogramarCita(cita.idCita(), hueco.idHueco()), "Cita reprogramada.");
        }
    }

    private void cancelar() {
        if (!puedeActuar()) {
            return;
        }
        CitaDto cita = citaSeleccionada();
        if (cita == null) {
            return;
        }
        long contextoConfirmacion = contexto;
        boolean aceptada;
        confirmando = true;
        actualizarControles();
        try {
            aceptada = vista.confirmarCancelacion(cita);
        } finally {
            confirmando = false;
            actualizarControles();
        }
        if (contextoConfirmacion == contexto && puedeActuar() && aceptada && cita == citaSeleccionada()) {
            modificar(() -> servicio.cancelarCita(cita.idCita()), "Cita cancelada.");
        }
    }

    private void modificar(Supplier<CitaDto> operacion, String mensaje) {
        String dni = estado.paciente().dni();
        AgendaConsultada agenda = estado.agenda();
        mostrarPaciente(null);
        mostrarAgenda(null);
        ejecutar(() -> {
            operacion.get();
            return refrescar(dni, agenda);
        }, resultado -> {
            mostrarPaciente(resultado.paciente());
            mostrarAgenda(resultado.agenda());
            String aviso = resultado.aviso();
            vista.mostrarMensaje(mensaje + aviso, !aviso.isEmpty());
        }, "La operación fue rechazada. Actualice los listados y revise la selección.", ERROR_ESCRITURA);
    }

    private Actualizacion refrescar(String dni, AgendaConsultada agenda) {
        PacienteConsultado pacienteActualizado = null;
        AgendaConsultada agendaActualizada = null;
        String aviso = "";
        try {
            pacienteActualizado = consultarPaciente(dni);
        } catch (RuntimeException excepcion) {
            aviso = " Vuelva a consultar las solicitudes y citas del paciente.";
        }
        if (agenda != null) {
            try {
                agendaActualizada = consultarAgenda(agenda.idMedico(), agenda.fecha());
            } catch (RuntimeException excepcion) {
                aviso += " Vuelva a consultar los huecos disponibles.";
            }
        }
        return new Actualizacion(pacienteActualizado, agendaActualizada, aviso);
    }

    private PacienteConsultado consultarPaciente(String dni) {
        return new PacienteConsultado(dni, servicio.consultarSolicitudesPendientes(dni),
                servicio.consultarCitasPorPaciente(dni));
    }

    private AgendaConsultada consultarAgenda(String idMedico, LocalDate fecha) {
        return new AgendaConsultada(idMedico, fecha, servicio.consultarHuecosDisponibles(idMedico, fecha));
    }

    private <T> void ejecutar(Supplier<T> llamada, Consumer<T> alCompletar, String rechazo, String fallo) {
        long contextoSolicitud = contexto;
        operacionEnCurso = true;
        vista.mostrarMensaje("Operación en curso…", false);
        actualizarControles();

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return llamada.get();
            }

            @Override
            protected void done() {
                try {
                    if (contextoSolicitud == contexto && comprobarAcceso()) {
                        alCompletar.accept(get());
                    }
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    vista.mostrarMensaje(fallo, true);
                } catch (ExecutionException excepcion) {
                    vista.mostrarMensaje(excepcion.getCause() instanceof IllegalArgumentException ? rechazo : fallo,
                            true);
                } finally {
                    operacionEnCurso = false;
                    actualizarControles();
                }
            }
        }.execute();
    }

    private boolean puedeActuar() {
        exigirEdt();
        return comprobarAcceso() && !operacionEnCurso && !confirmando;
    }

    private boolean comprobarAcceso() {
        if (tieneAcceso()) {
            return true;
        }
        desactivar();
        vista.mostrarMensaje(ERROR_ACCESO, true);
        return false;
    }

    private boolean tieneAcceso() {
        return sesionDeLaVista != null && sesionActual.get().orElse(null) == sesionDeLaVista;
    }

    private void limpiar() {
        estado.limpiar();
        vista.limpiar();
        actualizarControles();
    }

    private void mostrarPaciente(PacienteConsultado resultado) {
        estado.actualizarPaciente(resultado);
        vista.mostrarPaciente(resultado);
        actualizarControles();
    }

    private void mostrarAgenda(AgendaConsultada resultado) {
        estado.actualizarAgenda(resultado);
        vista.mostrarAgenda(resultado);
        actualizarControles();
    }

    private void actualizarControles() {
        boolean habilitado = tieneAcceso() && !operacionEnCurso && !confirmando;
        boolean cita = citaSeleccionada() != null;
        boolean hueco = huecoSeleccionado() != null;
        vista.actualizarControles(habilitado, habilitado,
                habilitado && hueco && solicitudSeleccionada() != null, habilitado && cita && hueco,
                habilitado && cita);
    }

    private SolicitudPendienteDto solicitudSeleccionada() {
        var paciente = estado.paciente();
        return paciente == null ? null : seleccionado(paciente.solicitudes(), vista.solicitudSeleccionada());
    }

    private CitaDto citaSeleccionada() {
        var paciente = estado.paciente();
        return paciente == null ? null : seleccionado(paciente.citas(), vista.citaSeleccionada());
    }

    private HuecoAgendaDto huecoSeleccionado() {
        var agenda = estado.agenda();
        return agenda == null ? null : seleccionado(agenda.huecos(), vista.huecoSeleccionado());
    }

    private static <T> T seleccionado(List<T> lista, int fila) {
        return fila >= 0 && fila < lista.size() ? lista.get(fila) : null;
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU13 debe ejecutarse en el EDT.");
        }
    }

    private record Actualizacion(PacienteConsultado paciente, AgendaConsultada agenda, String aviso) {
    }
}
