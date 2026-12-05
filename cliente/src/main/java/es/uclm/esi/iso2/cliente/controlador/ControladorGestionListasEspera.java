package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera.TipoMensaje.CONFIRMACION;
import static es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera.TipoMensaje.ERROR;
import static es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera.TipoMensaje.INFORMACION;
import static es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera.TipoMensaje.VALIDACION;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionListasEspera;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionListasEspera.AgendaConsultada;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;

/** Coordina el panel de CU15. Su ciclo de vida se invoca en el EDT. */
public final class ControladorGestionListasEspera {

    private static final String FALLO_RECARGA_SOLICITUDES =
            " No se pudo actualizar la lista de espera. Pulse Actualizar lista.";
    private static final String FALLO_RECARGA_HUECOS =
            " No se pudieron actualizar los huecos. Pulse Consultar huecos.";

    private final VistaGestionListasEspera vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionListasEspera>> listasEsperaDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final EstadoGestionListasEspera estado = new EstadoGestionListasEspera();
    private final Set<SesionUsuario> sesionesOcupadas = Collections.newSetFromMap(new IdentityHashMap<>());

    private Contexto activo;
    private long revisionAgenda;
    private boolean iniciado;
    private boolean actualizandoVista;

    public ControladorGestionListasEspera(VistaGestionListasEspera vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionListasEspera>> listasEsperaDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.listasEsperaDe = Objects.requireNonNull(listasEsperaDe);
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alActualizar(this::consultarLista);
        vista.alCambiarPrioridad(this::cambiarPrioridad);
        vista.alConsultarHuecos(this::consultarHuecos);
        vista.alAsignar(this::asignarHueco);
        vista.alCambiarSeleccion(() -> {
            if (!actualizandoVista) {
                actualizarControles();
            }
        });
        vista.alCambiarAgenda(this::invalidarCriterioAgenda);
        actualizarControles();
    }

    public void activar() {
        iniciar();
        desactivar();
        sesionActual.get().filter(sesion -> sesion.rol() == Rol.ADMINISTRATIVO)
                .ifPresent(sesion -> listasEsperaDe.apply(sesion)
                        .ifPresent(contrato -> activo = new Contexto(sesion, contrato)));

        if (!vigente(activo)) {
            vista.mostrarMensaje("Se requiere una sesión administrativa para acceder a las listas de espera.", ERROR);
        } else if (sesionesOcupadas.contains(activo.sesion())) {
            vista.mostrarMensaje("Esperando a que termine la operación en curso…", INFORMACION);
            actualizarControles();
        } else {
            consultarLista();
        }
    }

    public void desactivar() {
        exigirEdt();
        activo = null;
        revisionAgenda = 0;
        estado.limpiar();
        actualizarVista(vista::limpiar);
    }

    private void consultarLista() {
        if (!puedeActuar()) {
            return;
        }
        ejecutar(ControladorGestionListasEspera::consultarPendientes, pendientes -> {
            mostrarSolicitudes(pendientes);
            vista.mostrarMensaje(pendientes.isEmpty() ? "No hay solicitudes pendientes."
                    : "Lista de espera actualizada.", INFORMACION);
        }, fallo -> {
            mostrarSolicitudes(List.of());
            vista.mostrarMensaje("No se pudo consultar la lista de espera. Pulse Actualizar lista.", ERROR);
        });
    }

    private void cambiarPrioridad() {
        if (!puedeActuar()) {
            return;
        }
        String idSolicitud = solicitudSeleccionada();
        PrioridadDto prioridad = vista.leerPrioridad();
        if (idSolicitud == null || prioridad == null) {
            vista.mostrarMensaje("Seleccione una solicitud y una prioridad.", VALIDACION);
            return;
        }

        Contexto contexto = activo;
        ejecutar(contrato -> {
            contrato.cambiarPrioridad(idSolicitud, prioridad);
            return recargar(() -> consultarPendientes(contrato));
        }, pendientes -> {
            if (pendientes.accesoDenegado()) {
                terminarAcceso(contexto, true);
                return;
            }
            String aviso = aplicarPendientes(pendientes);
            vista.mostrarMensaje("Prioridad actualizada." + aviso, aviso.isEmpty() ? CONFIRMACION : ERROR);
        }, fallo -> {
            mostrarSolicitudes(List.of());
            informarFalloEscritura(fallo);
        });
    }

    private void consultarHuecos() {
        if (!puedeActuar()) {
            return;
        }
        String idMedico = vista.leerIdMedico();
        if (idMedico.isBlank()) {
            vista.mostrarMensaje("Introduzca el ID del médico.", VALIDACION);
            return;
        }
        LocalDate fecha;
        try {
            fecha = LocalDate.parse(vista.leerFecha());
        } catch (DateTimeParseException fallo) {
            vista.mostrarMensaje("Introduzca una fecha válida con formato AAAA-MM-DD.", VALIDACION);
            return;
        }

        long revision = revisionAgenda;
        ejecutar(contrato -> consultarAgenda(contrato, idMedico, fecha), agenda -> {
            if (revision == revisionAgenda) {
                mostrarAgenda(agenda);
                vista.mostrarMensaje(agenda.huecos().isEmpty() ? "No hay huecos disponibles."
                        : "Huecos disponibles actualizados.", INFORMACION);
            }
        }, fallo -> {
            if (revision == revisionAgenda) {
                mostrarAgenda(null);
                vista.mostrarMensaje(fallo instanceof IllegalArgumentException
                        ? "La consulta fue rechazada. Revise el médico y la fecha."
                        : "No se pudieron consultar los huecos. Pulse Consultar huecos.", ERROR);
            }
        });
    }

    private void asignarHueco() {
        if (!puedeActuar()) {
            return;
        }
        String idSolicitud = solicitudSeleccionada();
        String idHueco = huecoSeleccionado();
        if (idSolicitud == null || idHueco == null) {
            vista.mostrarMensaje("Seleccione una solicitud y un hueco de la consulta actual.", VALIDACION);
            return;
        }

        Contexto contexto = activo;
        AgendaConsultada agenda = estado.agenda();
        long revision = revisionAgenda;
        ejecutar(contrato -> asignarYRecargar(contrato, idSolicitud, idHueco, agenda),
                resultado -> aplicarAsignacion(resultado, contexto, revision), fallo -> {
                    mostrarSolicitudes(List.of());
                    if (revision == revisionAgenda) {
                        mostrarAgenda(null);
                    }
                    informarFalloEscritura(fallo);
                });
    }

    private static Asignacion asignarYRecargar(GestionListasEspera contrato, String idSolicitud,
            String idHueco, AgendaConsultada agenda) {
        CitaDto cita = Objects.requireNonNull(contrato.asignarHueco(idSolicitud, idHueco));
        var pendientes = recargar(() -> consultarPendientes(contrato));
        var huecos = pendientes.accesoDenegado() ? null
                : recargar(() -> consultarAgenda(contrato, agenda.idMedico(), agenda.fecha()));
        return new Asignacion(cita, pendientes, huecos);
    }

    private void aplicarAsignacion(Asignacion resultado, Contexto contexto, long revision) {
        if (resultado.pendientes().accesoDenegado() || resultado.huecos().accesoDenegado()) {
            terminarAcceso(contexto, true);
            return;
        }
        String aviso = aplicarPendientes(resultado.pendientes());
        if (revision == revisionAgenda) {
            mostrarAgenda(resultado.huecos().datos());
            if (resultado.huecos().fallo() != null) {
                aviso += FALLO_RECARGA_HUECOS;
            }
        }
        vista.mostrarMensaje("Cita " + resultado.cita().idCita() + " asignada." + aviso,
                aviso.isEmpty() ? CONFIRMACION : ERROR);
    }

    private String aplicarPendientes(Recarga<List<SolicitudPendienteDto>> pendientes) {
        if (pendientes.fallo() != null) {
            mostrarSolicitudes(List.of());
            return FALLO_RECARGA_SOLICITUDES;
        }
        mostrarSolicitudes(pendientes.datos());
        return "";
    }

    private void informarFalloEscritura(Throwable fallo) {
        vista.mostrarMensaje(fallo instanceof IllegalArgumentException
                ? "La operación fue rechazada. Actualice los listados y revise la selección."
                : "No se pudo confirmar la operación. Consulte los listados antes de repetirla.", ERROR);
    }

    private void invalidarCriterioAgenda() {
        if (actualizandoVista || !vigente(activo)) {
            return;
        }
        revisionAgenda++;
        mostrarAgenda(null);
        vista.mostrarMensaje("Consulte los huecos para el médico y la fecha indicados.", INFORMACION);
        actualizarControles();
    }

    private void mostrarSolicitudes(List<SolicitudPendienteDto> pendientes) {
        estado.actualizarSolicitudes(pendientes);
        actualizarVista(() -> vista.mostrarSolicitudes(estado.solicitudes()));
    }

    private void mostrarAgenda(AgendaConsultada agenda) {
        estado.actualizarAgenda(agenda);
        actualizarVista(() -> vista.mostrarHuecos(agenda == null ? List.of() : agenda.huecos()));
    }

    private void actualizarVista(Runnable cambio) {
        actualizandoVista = true;
        try {
            cambio.run();
        } finally {
            actualizandoVista = false;
        }
    }

    private <T> void ejecutar(Function<GestionListasEspera, T> operacion,
            Consumer<T> alCompletar, Consumer<Throwable> alFallar) {
        Contexto contexto = activo;
        sesionesOcupadas.add(contexto.sesion());
        vista.mostrarMensaje("Operación en curso…", INFORMACION);
        actualizarControles();

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return operacion.apply(contexto.contrato());
            }

            @Override
            protected void done() {
                sesionesOcupadas.remove(contexto.sesion());
                if (!vigente(contexto)) {
                    if (vigente(activo) && activo.sesion() == contexto.sesion()) {
                        consultarLista();
                    }
                    return;
                }
                try {
                    alCompletar.accept(get());
                } catch (ExecutionException fallo) {
                    if (fallo.getCause() instanceof SecurityException) {
                        terminarAcceso(contexto, false);
                    } else {
                        alFallar.accept(fallo.getCause());
                    }
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    alFallar.accept(fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void terminarAcceso(Contexto contexto, boolean operacionCompletada) {
        desactivar();
        accesoTerminado.accept(contexto.sesion(), operacionCompletada);
    }

    private boolean puedeActuar() {
        exigirEdt();
        return !actualizandoVista && vigente(activo) && !sesionesOcupadas.contains(activo.sesion());
    }

    private boolean vigente(Contexto contexto) {
        return contexto != null && contexto == activo && sesionActual.get().orElse(null) == contexto.sesion();
    }

    private void actualizarControles() {
        boolean habilitado = vigente(activo);
        boolean cargando = habilitado && sesionesOcupadas.contains(activo.sesion());
        boolean solicitudValida = habilitado && !cargando && solicitudSeleccionada() != null;
        vista.actualizarControles(cargando, habilitado, habilitado,
                solicitudValida && vista.leerPrioridad() != null, solicitudValida && huecoSeleccionado() != null);
    }

    private String solicitudSeleccionada() {
        String id = vista.idSolicitudSeleccionada();
        return id != null && estado.solicitudes().stream().anyMatch(solicitud -> id.equals(solicitud.idSolicitud()))
                ? id : null;
    }

    private String huecoSeleccionado() {
        String id = vista.idHuecoSeleccionado();
        AgendaConsultada agenda = estado.agenda();
        return id != null && agenda != null && agenda.huecos().stream().anyMatch(hueco -> id.equals(hueco.idHueco()))
                ? id : null;
    }

    private static List<SolicitudPendienteDto> consultarPendientes(GestionListasEspera contrato) {
        return List.copyOf(contrato.consultarListaEspera());
    }

    private static AgendaConsultada consultarAgenda(GestionListasEspera contrato, String idMedico, LocalDate fecha) {
        return new AgendaConsultada(idMedico, fecha, contrato.consultarHuecosDisponibles(idMedico, fecha));
    }

    private static <T> Recarga<T> recargar(Supplier<T> consulta) {
        try {
            return new Recarga<>(consulta.get(), null);
        } catch (RuntimeException fallo) {
            return new Recarga<>(null, fallo);
        }
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU15 debe ejecutarse en el EDT.");
        }
    }

    private record Contexto(SesionUsuario sesion, GestionListasEspera contrato) { }

    private record Asignacion(CitaDto cita, Recarga<List<SolicitudPendienteDto>> pendientes,
            Recarga<AgendaConsultada> huecos) { }

    private record Recarga<T>(T datos, RuntimeException fallo) {
        boolean accesoDenegado() {
            return fallo instanceof SecurityException;
        }
    }
}
