package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaAuditoria;
import es.uclm.esi.iso2.contratos.CodigoErrorAuditoria;
import es.uclm.esi.iso2.contratos.ErrorAuditoria;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.contratos.Rol;

public final class ControladorAuditoria {
    private final VistaAuditoria vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionAuditoria>> auditoriaDe;

    private SesionUsuario sesionActiva;
    private GestionAuditoria contratoActivo;
    private long generacion;
    private boolean bloqueadaPorDenegacion;
    private SwingWorker<List<EventoAuditoriaDto>, Void> enCurso;

    public ControladorAuditoria(VistaAuditoria vista, Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionAuditoria>> auditoriaDe) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.auditoriaDe = Objects.requireNonNull(auditoriaDe);
        vista.alActualizar(this::actualizar);
    }

    public boolean disponible() {
        return sesionActual.get().filter(sesion -> sesion.rol() == Rol.ADMINISTRADOR)
                .flatMap(auditoriaDe).isPresent();
    }

    public void activar() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::activar);
            return;
        }
        desactivar();
        var sesion = sesionActual.get().filter(actual -> actual.rol() == Rol.ADMINISTRADOR).orElse(null);
        if (sesion == null) {
            return;
        }
        sesionActiva = sesion;
        contratoActivo = auditoriaDe.apply(sesion).orElse(null);
        actualizar();
    }

    public void desactivar() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::desactivar);
            return;
        }
        generacion++;
        sesionActiva = null;
        contratoActivo = null;
        bloqueadaPorDenegacion = false;
        var anterior = enCurso;
        enCurso = null;
        vista.limpiar();
        if (anterior != null) {
            anterior.cancel(true);
        }
    }

    private void actualizar() {
        var sesion = sesionActiva;
        var contrato = contratoActivo;
        if (contrato == null || bloqueadaPorDenegacion || enCurso != null) {
            return;
        }
        if (!coincideAcceso(sesion, contrato)) {
            desactivar();
            return;
        }
        long activa = generacion;
        var worker = new SwingWorker<List<EventoAuditoriaDto>, Void>() {
            @Override
            protected List<EventoAuditoriaDto> doInBackground() {
                return List.copyOf(contrato.consultarEventos());
            }

            @Override
            protected void done() {
                if (!sigueVigente(sesion, contrato, activa, this)) {
                    return;
                }
                enCurso = null;
                try {
                    vista.mostrarEventos(get());
                } catch (CancellationException cancelada) {
                    vista.limpiar();
                } catch (ExecutionException fallo) {
                    presentarError(fallo.getCause());
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    presentarError(fallo);
                }
            }
        };
        enCurso = worker;
        vista.mostrarCarga();
        worker.execute();
    }

    private boolean sigueVigente(SesionUsuario sesion, GestionAuditoria contrato, long activa,
            SwingWorker<List<EventoAuditoriaDto>, Void> worker) {
        return generacion == activa && enCurso == worker && sesionActiva == sesion && contratoActivo == contrato
                && coincideAcceso(sesion, contrato);
    }

    private boolean coincideAcceso(SesionUsuario sesion, GestionAuditoria contrato) {
        return sesionActual.get().orElse(null) == sesion && auditoriaDe.apply(sesion).orElse(null) == contrato;
    }

    private void presentarError(Throwable fallo) {
        if (!(fallo instanceof ErrorAuditoria error)) {
            vista.mostrarError("No se ha podido consultar el registro de auditoría.", true);
            return;
        }
        CodigoErrorAuditoria codigo = error.codigo();
        if (codigo == CodigoErrorAuditoria.ACCESO_DENEGADO) {
            bloqueadaPorDenegacion = true;
            generacion++;
        }
        String mensaje = switch (codigo) {
            case ACCESO_DENEGADO -> "No tienes acceso al registro de auditoría.";
            case ADMISION_NO_DISPONIBLE -> "No se ha podido comprobar el acceso. Inténtalo de nuevo.";
            case LECTURA_NO_DISPONIBLE -> "El registro de auditoría no está disponible en este momento.";
            case REGISTRO_NO_DISPONIBLE -> "No se ha podido completar la consulta de auditoría. Inténtalo de nuevo.";
        };
        vista.mostrarError(mensaje, !bloqueadaPorDenegacion);
    }
}
