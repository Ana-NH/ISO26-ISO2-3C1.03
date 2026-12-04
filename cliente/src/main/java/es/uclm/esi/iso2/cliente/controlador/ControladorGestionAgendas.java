
package es.uclm.esi.iso2.cliente.controlador;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionAgendas;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina las operaciones de gestión de agendas desde el EDT. */
public final class ControladorGestionAgendas {

    private static final String ERROR_ACCESO =
            "Se requiere una sesión de personal administrativo.";

    private static final String ERROR_CONSULTA =
            "No se pudo completar la consulta. Inténtelo más tarde.";

    private static final String ERROR_ESCRITURA =
            "No se pudo confirmar el resultado. Consulte la agenda "
            + "antes de repetir la operación.";

    private final VistaGestionAgendas vista;
    private final GestionAgendas servicio;
    private final EstadoGestionAgendas estado =
            new EstadoGestionAgendas();

    private final Supplier<Optional<SesionUsuario>> proveedorSesion;

    private boolean ocupado;
    private boolean activo;
    private long contexto;

    private SesionUsuario sesionDeLaVista;

    public ControladorGestionAgendas(
            VistaGestionAgendas vista,
            GestionAgendas servicio,
            Supplier<Optional<SesionUsuario>> proveedorSesion) {

        this.vista = Objects.requireNonNull(vista);
        this.servicio = Objects.requireNonNull(servicio);
        this.proveedorSesion = Objects.requireNonNull(proveedorSesion);

        exigirEdt();

        vista.alConsultar(this::consultarAgenda);
        vista.alHabilitar(this::habilitarHueco);
        vista.alBloquear(this::bloquearHueco);
        vista.alDesbloquear(this::desbloquearHueco);

        actualizarControles();
    }

    public void activar() {

        exigirEdt();

        contexto++;

        sesionDeLaVista = proveedorSesion.get()
                .filter(sesion -> sesion.rol() == Rol.ADMINISTRATIVO)
                .orElse(null);

        activo = sesionDeLaVista != null;

        estado.limpiar();
        vista.limpiarFormulario();

        actualizarControles();

        if (!activo) {
            vista.mostrarMensajeError(ERROR_ACCESO);
        }
    }

    public void desactivar() {

        exigirEdt();

        contexto++;
        activo = false;
        sesionDeLaVista = null;

        estado.limpiar();
        vista.limpiarFormulario();

        actualizarControles();
    }

    private void consultarAgenda() {

        if (!puedeActuar()) {
            return;
        }

        estado.limpiar();
        vista.mostrarHuecos(List.of());

        String idMedico = vista.getIdMedico().strip();

        if (idMedico.isBlank()) {
            vista.mostrarMensajeError(
                    "Introduzca el identificador del médico.");
            return;
        }

        LocalDate fecha;

        try {
            fecha = LocalDate.parse(vista.getFecha().strip());
        } catch (DateTimeParseException excepcion) {
            vista.mostrarMensajeError(
                    "Introduzca una fecha válida con formato AAAA-MM-DD.");
            return;
        }

        ejecutar(
                () -> servicio.consultarAgendaDiaria(idMedico, fecha),
                huecos -> {
                    mostrarAgenda(idMedico, fecha, huecos);

                    vista.mostrarMensajeExito(huecos.isEmpty()
                            ? "No hay huecos para el médico y la fecha indicados."
                            : "Agenda consultada correctamente.");
                },
                "La consulta fue rechazada. Revise los datos.",
                ERROR_CONSULTA
        );
    }

    private void habilitarHueco() {

        if (!puedeActuar()) {
            return;
        }

        String idMedico = vista.getIdMedico().strip();

        if (idMedico.isBlank()) {
            vista.mostrarMensajeError(
                    "Introduzca el identificador del médico.");
            return;
        }

        LocalDate fecha;
        LocalTime horaInicio;
        LocalTime horaFin;

        try {
            fecha = LocalDate.parse(vista.getFecha().strip());
        } catch (DateTimeParseException excepcion) {
            vista.mostrarMensajeError(
                    "Introduzca una fecha válida con formato AAAA-MM-DD.");
            return;
        }

        try {
            horaInicio = LocalTime.parse(
                    vista.getHoraInicio().strip());

            horaFin = LocalTime.parse(
                    vista.getHoraFin().strip());

        } catch (DateTimeParseException excepcion) {
            vista.mostrarMensajeError(
                    "Introduzca horas válidas con formato HH:mm.");
            return;
        }

        ejecutar(
                () -> servicio.habilitarHuecoAgenda(
                        idMedico, fecha, horaInicio, horaFin),

                hueco -> refrescarAgenda(
                        idMedico, fecha,
                        "Hueco habilitado correctamente."),

                "No se pudo habilitar el hueco. "
                        + "Revise el intervalo horario y los solapamientos.",

                ERROR_ESCRITURA
        );
    }

    private void bloquearHueco() {

        if (!puedeActuar()) {
            return;
        }

        String idHueco = vista.getIdHuecoSeleccionado();

        if (idHueco == null) {
            vista.mostrarMensajeError(
                    "Seleccione el hueco que desea bloquear.");
            return;
        }

        if (!coincideAgendaConsultada()) {
            return;
        }

        String motivo = vista.getMotivo().strip();

        if (motivo.isBlank()) {
            vista.mostrarMensajeError(
                    "Introduzca el motivo del bloqueo.");
            return;
        }

        String idMedico = estado.getIdMedico();
        LocalDate fecha = estado.getFecha();

        ejecutar(
                () -> servicio.bloquearHuecoAgenda(idHueco, motivo),

                resultado -> {
                    if (resultado) {
                        refrescarAgenda(
                                idMedico, fecha,
                                "Hueco bloqueado correctamente.");
                    } else {
                        vista.mostrarMensajeError(
                                "El hueco no se ha bloqueado.");
                    }
                },

                "No se pudo bloquear el hueco. "
                        + "Revise su estado y el motivo indicado.",

                ERROR_ESCRITURA
        );
    }

    private void desbloquearHueco() {

        if (!puedeActuar()) {
            return;
        }

        String idHueco = vista.getIdHuecoSeleccionado();

        if (idHueco == null) {
            vista.mostrarMensajeError(
                    "Seleccione el hueco que desea desbloquear.");
            return;
        }

        if (!coincideAgendaConsultada()) {
            return;
        }

        String idMedico = estado.getIdMedico();
        LocalDate fecha = estado.getFecha();

        ejecutar(
                () -> servicio.desbloquearHuecoAgenda(idHueco),

                resultado -> {
                    if (resultado) {
                        refrescarAgenda(
                                idMedico, fecha,
                                "Hueco desbloqueado correctamente.");
                    } else {
                        vista.mostrarMensajeError(
                                "El hueco no se ha desbloqueado.");
                    }
                },

                "No se pudo desbloquear el hueco. "
                        + "Compruebe que se encuentra bloqueado.",

                ERROR_ESCRITURA
        );
    }

    private boolean coincideAgendaConsultada() {

        boolean coincide = estado.getIdMedico() != null
                && estado.getFecha() != null
                && estado.getIdMedico().equals(
                        vista.getIdMedico().strip())
                && estado.getFecha().toString().equals(
                        vista.getFecha().strip());

        if (!coincide) {
            vista.mostrarMensajeError(
                    "Consulte la agenda indicada antes de gestionar sus huecos.");
        }

        return coincide;
    }

    private void mostrarAgenda(
            String idMedico,
            LocalDate fecha,
            List<HuecoAgendaDto> huecos) {

        estado.actualizarAgenda(idMedico, fecha, huecos);
        vista.mostrarHuecos(estado.getHuecos());
    }

    private void refrescarAgenda(
            String idMedico,
            LocalDate fecha,
            String mensaje) {

        estado.limpiar();
        vista.mostrarHuecos(List.of());

        String errorActualizacion = mensaje
                + " No se pudo actualizar la agenda. "
                + "Consúltela de nuevo.";

        ejecutar(
                () -> servicio.consultarAgendaDiaria(idMedico, fecha),

                huecos -> {
                    mostrarAgenda(idMedico, fecha, huecos);
                    vista.mostrarMensajeExito(mensaje);
                },

                errorActualizacion,
                errorActualizacion
        );
    }

    private <T> void ejecutar(
            Supplier<T> llamada,
            Consumer<T> alCompletar,
            String rechazo,
            String errorTecnico) {

        long contextoSolicitud = contexto;

        ocupado = true;
        vista.mostrarMensajeExito("Operación en curso...");
        actualizarControles();

        new SwingWorker<T, Void>() {

            @Override
            protected T doInBackground() {
                return llamada.get();
            }

            @Override
            protected void done() {

                T resultado;

                try {

                    resultado = get();

                } catch (InterruptedException excepcion) {

                    Thread.currentThread().interrupt();

                    finalizarOperacion();

                    if (contextoSolicitud == contexto
                            && verificarSesionAdministrativo()) {

                        vista.mostrarMensajeError(errorTecnico);
                    }

                    return;

                } catch (ExecutionException excepcion) {

                    finalizarOperacion();

                    if (contextoSolicitud == contexto
                            && verificarSesionAdministrativo()) {

                        vista.mostrarMensajeError(
                                excepcion.getCause()
                                        instanceof IllegalArgumentException
                                        ? rechazo : errorTecnico);
                    }

                    return;
                }

                finalizarOperacion();

                if (contextoSolicitud != contexto) {
                    return;
                }

                if (!verificarSesionAdministrativo()) {
                    desactivar();
                    vista.mostrarMensajeError(ERROR_ACCESO);
                    return;
                }

                try {
                    alCompletar.accept(resultado);
                } catch (RuntimeException excepcion) {
                    estado.limpiar();
                    vista.mostrarHuecos(List.of());
                    vista.mostrarMensajeError(errorTecnico);
                }
            }

        }.execute();
    }

    private void finalizarOperacion() {

        ocupado = false;
        actualizarControles();
    }

    private boolean puedeActuar() {

        exigirEdt();

        if (!verificarSesionAdministrativo()) {

            desactivar();
            vista.mostrarMensajeError(ERROR_ACCESO);

            return false;
        }

        return !ocupado;
    }

    private boolean verificarSesionAdministrativo() {

        return activo
                && sesionDeLaVista != null
                && sesionDeLaVista.rol() == Rol.ADMINISTRATIVO
                && proveedorSesion.get().orElse(null)
                        == sesionDeLaVista;
    }

    private void actualizarControles() {

        vista.establecerCargando(
                ocupado || !verificarSesionAdministrativo());
    }

    private static void exigirEdt() {

        if (!SwingUtilities.isEventDispatchThread()) {

            throw new IllegalStateException(
                    "El controlador de CU14 debe ejecutarse en el EDT.");
        }
    }
}
