package es.uclm.esi.iso2.cliente.controlador;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina el panel de informes operativos. Su montaje se realiza en el EDT. */
public final class ControladorInformesOperativos {
    private final VistaInformesOperativos vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionInformesOperativos>> informesDe;

    private Acceso acceso;
    private boolean bloqueadoPorDenegacion;
    private SwingWorker<InformeOperativoDto, Void> enCurso;

    public ControladorInformesOperativos(VistaInformesOperativos vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionInformesOperativos>> informesDe,
            Runnable volver, Runnable cerrarSesion) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.informesDe = Objects.requireNonNull(informesDe);
        Objects.requireNonNull(volver);
        Objects.requireNonNull(cerrarSesion);
        vista.alActualizar(this::actualizar);
        vista.alVolver(() -> salir(volver));
        vista.alCerrarSesion(() -> salir(cerrarSesion));
    }

    public boolean disponible() {
        return obtenerAcceso().isPresent();
    }

    public void activar() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::activar);
            return;
        }
        if (enCurso != null && sigueVigente(acceso)) {
            return;
        }
        desactivar();
        obtenerAcceso().ifPresent(nuevo -> {
            acceso = nuevo;
            consultar(nuevo);
        });
    }

    public void desactivar() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::desactivar);
            return;
        }
        var anterior = enCurso;
        enCurso = null;
        acceso = null;
        bloqueadoPorDenegacion = false;
        vista.limpiar();
        if (anterior != null) {
            anterior.cancel(true);
        }
    }

    private Optional<Acceso> obtenerAcceso() {
        return sesionActual.get()
                .filter(sesion -> sesion.rol() == Rol.ADMINISTRATIVO)
                .flatMap(sesion -> informesDe.apply(sesion).map(fachada -> new Acceso(sesion, fachada)));
    }

    private boolean sigueVigente(Acceso esperado) {
        return sesionActual.get().orElse(null) == esperado.sesion()
                && informesDe.apply(esperado.sesion()).orElse(null) == esperado.fachada();
    }

    private void actualizar() {
        if (acceso == null || bloqueadoPorDenegacion || enCurso != null) {
            return;
        }
        if (!sigueVigente(acceso)) {
            desactivar();
            return;
        }
        consultar(acceso);
    }

    private void consultar(Acceso consultado) {
        var worker = new SwingWorker<InformeOperativoDto, Void>() {
            @Override
            protected InformeOperativoDto doInBackground() {
                return Objects.requireNonNull(consultado.fachada().generarInforme(new FiltroInformeOperativoDto()));
            }

            @Override
            protected void done() {
                if (enCurso != this) {
                    return;
                }
                enCurso = null;
                if (!sigueVigente(consultado)) {
                    desactivar();
                    return;
                }
                try {
                    vista.mostrarInforme(get());
                } catch (ExecutionException fallo) {
                    if (fallo.getCause() instanceof SecurityException) {
                        bloqueadoPorDenegacion = true;
                        vista.mostrarAccesoDenegado();
                    } else {
                        vista.mostrarError();
                    }
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    vista.mostrarError();
                }
            }
        };
        enCurso = worker;
        vista.mostrarCarga();
        worker.execute();
    }

    private void salir(Runnable accion) {
        desactivar();
        accion.run();
    }

    private record Acceso(SesionUsuario sesion, GestionInformesOperativos fachada) { }
}
