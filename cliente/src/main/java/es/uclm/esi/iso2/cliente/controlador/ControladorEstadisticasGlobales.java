package es.uclm.esi.iso2.cliente.controlador;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.Rol;

/**
 * Coordina el panel de estadísticas globales del CU21.
 * Su montaje se realiza en el EDT.
 */
public final class ControladorEstadisticasGlobales {

    private final VistaEstadisticasGlobales vista;

    private final Supplier<Optional<SesionUsuario>> sesionActual;

    private final Function<SesionUsuario,
            Optional<GestionEstadisticasGlobales>> estadisticasDe;

    private Acceso acceso;

    private boolean bloqueadoPorDenegacion;

    private SwingWorker<EstadisticasGlobalesDto, Void> enCurso;

    public ControladorEstadisticasGlobales(
            VistaEstadisticasGlobales vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario,
                    Optional<GestionEstadisticasGlobales>> estadisticasDe,
            Runnable volver,
            Runnable cerrarSesion) {

        this.vista = Objects.requireNonNull(vista);

        this.sesionActual =
                Objects.requireNonNull(sesionActual);

        this.estadisticasDe =
                Objects.requireNonNull(estadisticasDe);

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

        obtenerAcceso().ifPresentOrElse(
                nuevo -> {
                    acceso = nuevo;
                    consultar(nuevo);
                },
                vista::mostrarAccesoDenegado);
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

                .filter(sesion ->
                        sesion.rol() == Rol.ADMINISTRADOR)

                .flatMap(sesion ->
                        estadisticasDe.apply(sesion)

                                .map(fachada ->
                                        new Acceso(sesion, fachada)));
    }

    private boolean sigueVigente(Acceso esperado) {

        return sesionActual.get().orElse(null)
                == esperado.sesion()

                && estadisticasDe.apply(esperado.sesion())
                        .orElse(null) == esperado.fachada();
    }

    private void actualizar() {

        if (acceso == null
                || bloqueadoPorDenegacion
                || enCurso != null) {

            return;
        }

        if (!sigueVigente(acceso)) {
            desactivar();
            return;
        }

        consultar(acceso);
    }

    private void consultar(Acceso consultado) {

        var worker =
                new SwingWorker<EstadisticasGlobalesDto, Void>() {

            @Override
            protected EstadisticasGlobalesDto doInBackground() {

                return Objects.requireNonNull(
                        consultado.fachada()
                                .generarEstadisticas());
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

                    vista.mostrarEstadisticas(get());

                } catch (ExecutionException fallo) {

                    if (fallo.getCause()
                            instanceof SecurityException) {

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

    private record Acceso(
            SesionUsuario sesion,
            GestionEstadisticasGlobales fachada) {
    }
}