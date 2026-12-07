package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoNotificacionesPaciente;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaNotificacionesPaciente;
import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;

public final class ControladorNotificacionesPaciente {

    private final VistaNotificacionesPaciente vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<NotificacionesPaciente>> notificacionesDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final Runnable volverAlAreaPaciente;
    private final EstadoNotificacionesPaciente estado = new EstadoNotificacionesPaciente();
    private Contexto activo;
    private Trabajo enCurso;
    private boolean actualizado;
    private boolean iniciado;

    public ControladorNotificacionesPaciente(VistaNotificacionesPaciente vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<NotificacionesPaciente>> notificacionesDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, Runnable volverAlAreaPaciente) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.notificacionesDe = Objects.requireNonNull(notificacionesDe);
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado);
        this.volverAlAreaPaciente = Objects.requireNonNull(volverAlAreaPaciente);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alActualizar(this::consultar);
        vista.alCambiarModoConsulta(this::consultar);
        vista.alCambiarSeleccion(() -> {
            estado.seleccionar(vista.idSeleccionado().orElse(null));
            actualizarControles();
        });
        vista.alMarcarComoLeida(this::marcarComoLeida);
        vista.alVolver(this::volver);
        actualizarControles();
    }

    public void activar() {
        exigirEdt();
        desactivar();
        sesionActual.get().ifPresent(sesion ->
                notificacionesDe.apply(sesion).ifPresent(contrato -> activo = new Contexto(sesion, contrato)));
        if (ocupado()) {
            vista.mostrarMensaje("Esperando a que termine la operación en curso…", false);
        } else {
            consultar();
        }
    }

    public void desactivar() {
        exigirEdt();
        activo = null;
        actualizado = false;
        estado.limpiar();
        vista.limpiar();
        actualizarControles();
    }

    private void volver() {
        if (vigente(activo)) {
            desactivar();
            volverAlAreaPaciente.run();
        }
    }

    private void consultar() {
        if (vigente(activo) && !ocupado()) {
            boolean soloPendientes = vista.soloPendientes();
            if (estado.soloPendientes() != soloPendientes) {
                actualizado = false;
                estado.actualizarAvisos(List.of());
                vista.mostrarAvisos(List.of());
            }
            estado.establecerSoloPendientes(soloPendientes);
            ejecutar(new Trabajo(activo, soloPendientes, null));
        }
    }

    private void marcarComoLeida() {
        if (vigente(activo) && actualizado && !ocupado()) {
            avisoPendienteSeleccionado().ifPresent(aviso ->
                    ejecutar(new Trabajo(activo, estado.soloPendientes(), aviso.idNotificacion())));
        }
    }

    private Optional<NotificacionDto> avisoPendienteSeleccionado() {
        return estado.seleccionada().filter(aviso -> !aviso.leida());
    }

    private void ejecutar(Trabajo trabajo) {
        enCurso = trabajo;
        if (trabajo.esMarcado()) {
            vista.mostrarMensaje("Marcando notificación como leída…", false);
        } else {
            vista.mostrarCargando();
        }
        actualizarControles();
        new SwingWorker<Resultado, Void>() {
            @Override
            protected Resultado doInBackground() {
                if (!trabajo.esMarcado()) {
                    return new Resultado(consultarAvisos(trabajo), false, null);
                }

                boolean marcadoConfirmado = trabajo.contexto().contrato().marcarComoLeida(trabajo.idParaMarcar());
                try {
                    return new Resultado(consultarAvisos(trabajo), marcadoConfirmado, null);
                } catch (RuntimeException fallo) {
                    return new Resultado(List.of(), marcadoConfirmado, fallo);
                }
            }

            @Override
            protected void done() {
                if (enCurso != trabajo) {
                    return;
                }
                enCurso = null;
                if (!vigente(trabajo.contexto())) {
                    // Al reabrir con la misma sesión, la consulta nueva espera a la operación anterior.
                    if (vigente(activo) && activo.sesion() == trabajo.contexto().sesion()) {
                        consultar();
                    }
                    return;
                }

                try {
                    aplicar(get(), trabajo);
                } catch (ExecutionException fallo) {
                    informarFallo(fallo.getCause(), trabajo);
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    informarFallo(fallo, trabajo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private static List<NotificacionDto> consultarAvisos(Trabajo trabajo) {
        NotificacionesPaciente contrato = trabajo.contexto().contrato();
        return trabajo.soloPendientes()
                ? contrato.consultarNotificacionesNoLeidas() : contrato.consultarNotificaciones();
    }

    private void aplicar(Resultado resultado, Trabajo trabajo) {
        if (resultado.falloRefresco() instanceof SecurityException) {
            terminarAcceso(trabajo.contexto(), resultado.marcadoConfirmado());
            return;
        }

        String mensajeMarcado = resultado.marcadoConfirmado()
                ? "Notificación marcada como leída."
                : "La notificación ya no está disponible.";
        if (resultado.falloRefresco() != null) {
            actualizado = false;
            vista.mostrarMensaje(mensajeMarcado + " No se pudo actualizar el listado. Pulse Actualizar.", true);
            return;
        }

        estado.actualizarAvisos(resultado.avisos());
        vista.mostrarAvisos(resultado.avisos());
        actualizado = true;
        if (trabajo.esMarcado()) {
            vista.mostrarMensaje(mensajeMarcado, !resultado.marcadoConfirmado());
        }
    }

    private void informarFallo(Throwable fallo, Trabajo trabajo) {
        actualizado = false;
        if (fallo instanceof SecurityException) {
            terminarAcceso(trabajo.contexto(), false);
        } else if (fallo instanceof IllegalArgumentException && trabajo.esMarcado()) {
            vista.mostrarMensaje("La notificación seleccionada no es válida. Pulse Actualizar.", true);
        } else if (trabajo.esMarcado()) {
            vista.mostrarMensaje("No se pudo confirmar el marcado. Pulse Actualizar.", true);
        } else {
            vista.mostrarMensaje("No se pudo consultar el listado. Pulse Actualizar.", true);
        }
    }

    private void terminarAcceso(Contexto contexto, boolean marcadoConfirmado) {
        desactivar();
        accesoTerminado.accept(contexto.sesion(), marcadoConfirmado);
    }

    private boolean vigente(Contexto contexto) {
        return contexto != null && activo == contexto && sesionActual.get().orElse(null) == contexto.sesion();
    }

    private boolean ocupado() {
        return enCurso != null && activo != null && enCurso.contexto().sesion() == activo.sesion();
    }

    private void actualizarControles() {
        boolean consultar = vigente(activo) && !ocupado();
        boolean marcar = consultar && actualizado && avisoPendienteSeleccionado().isPresent();
        vista.actualizarControles(consultar, marcar);
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU02 debe ejecutarse en el EDT.");
        }
    }

    private record Contexto(SesionUsuario sesion, NotificacionesPaciente contrato) { }

    private record Trabajo(Contexto contexto, boolean soloPendientes, String idParaMarcar) {
        boolean esMarcado() {
            return idParaMarcar != null;
        }
    }

    private record Resultado(List<NotificacionDto> avisos, boolean marcadoConfirmado, RuntimeException falloRefresco) { }
}
