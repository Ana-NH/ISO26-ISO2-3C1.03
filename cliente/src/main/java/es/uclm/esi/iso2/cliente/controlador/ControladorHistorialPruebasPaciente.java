package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaRealizadaDto;
import es.uclm.esi.iso2.contratos.Rol;

/**
 * Controlador MVC para la consulta del historial de pruebas realizadas del paciente (CU03 / RF03).
 * Coordina la vista Swing con el contrato compartido ejecutando las llamadas fuera del EDT.
 */
public class ControladorHistorialPruebasPaciente {

    private final VistaHistorialPruebasPaciente vista;
    private final HistorialPruebasPaciente servicio;
    private final Supplier<Optional<SesionUsuario>> proveedorSesion;
    private boolean activo;
    private boolean ocupado;

    public ControladorHistorialPruebasPaciente(
            VistaHistorialPruebasPaciente vista,
            HistorialPruebasPaciente servicio,
            Supplier<Optional<SesionUsuario>> proveedorSesion) {
        this.vista = Objects.requireNonNull(vista, "vista no puede ser nula");
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.proveedorSesion = Objects.requireNonNull(proveedorSesion, "proveedorSesion no puede ser nulo");

        this.vista.alRefrescar(this::cargarHistorialCompleto);
        this.vista.alFiltrar(this::filtrarPorModalidad);
        this.vista.alVerDetalle(this::consultarDetalleSeleccionado);
        this.vista.alLimpiar(this::limpiar);
    }

    public void activar() {
        activo = true;
        vista.limpiarVista();
        if (verificarSesionPaciente()) {
            cargarHistorialCompleto();
        }
    }

    public void desactivar() {
        activo = false;
        vista.limpiarVista();
    }

    public boolean estaOcupado() {
        return ocupado;
    }

    private void limpiar() {
        if (!ocupado) {
            vista.limpiarVista();
        }
    }

    private void cargarHistorialCompleto() {
        if (!puedeEjecutar()) {
            return;
        }
        vista.seleccionarModalidad(null);
        vista.limpiarDetalle();

        ejecutarEnSegundoPlano(
                servicio::consultarHistorialPruebas,
                pruebas -> {
                    vista.mostrarPruebas(pruebas);
                    if (pruebas.isEmpty()) {
                        vista.mostrarMensajeExito("No hay pruebas realizadas en tu historial.");
                    } else {
                        vista.mostrarMensajeExito("Pruebas cargadas: " + pruebas.size() + ".");
                    }
                });
    }

    private void filtrarPorModalidad() {
        if (!puedeEjecutar()) {
            return;
        }
        Optional<ModalidadPruebaDto> modalidad = vista.getModalidadSeleccionada();
        if (modalidad.isEmpty()) {
            cargarHistorialCompleto();
            return;
        }
        vista.limpiarDetalle();

        ModalidadPruebaDto seleccionada = modalidad.get();
        ejecutarEnSegundoPlano(
                () -> servicio.consultarHistorialPorModalidad(seleccionada),
                pruebas -> {
                    vista.mostrarPruebas(pruebas);
                    if (pruebas.isEmpty()) {
                        vista.mostrarMensajeExito("No hay pruebas registradas para la modalidad " + seleccionada + ".");
                    } else {
                        vista.mostrarMensajeExito("Pruebas encontradas (" + seleccionada + "): " + pruebas.size() + ".");
                    }
                });
    }

    private void consultarDetalleSeleccionado() {
        if (!puedeEjecutar()) {
            return;
        }
        Optional<String> idSeleccionado = vista.getIdPruebaSeleccionada();
        if (idSeleccionado.isEmpty()) {
            vista.mostrarMensajeError("Selecciona una prueba de la tabla para ver su detalle.");
            return;
        }

        String idPrueba = idSeleccionado.get();
        ejecutarEnSegundoPlano(
                () -> servicio.consultarDetallePrueba(idPrueba),
                detalle -> {
                    if (detalle.isPresent()) {
                        vista.mostrarDetalle(detalle.get());
                        vista.mostrarMensajeExito("Detalle cargado correctamente.");
                    } else {
                        vista.limpiarDetalle();
                        vista.mostrarMensajeError("No se encontró el detalle de la prueba seleccionada.");
                    }
                });
    }

    private boolean puedeEjecutar() {
        if (!activo || ocupado) {
            return false;
        }
        return verificarSesionPaciente();
    }

    private boolean verificarSesionPaciente() {
        Optional<SesionUsuario> sesion = proveedorSesion.get();
        if (sesion == null || sesion.isEmpty() || sesion.get().rol() != Rol.PACIENTE) {
            vista.mostrarMensajeError("Acceso restringido: se requiere sesión de PACIENTE.");
            return false;
        }
        return true;
    }

    private <T> void ejecutarEnSegundoPlano(Supplier<T> tarea, Consumer<T> alCompletar) {
        ocupado = true;
        vista.establecerCargando(true);

        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return tarea.get();
            }

            @Override
            protected void done() {
                ocupado = false;
                vista.establecerCargando(false);
                if (!activo) {
                    return;
                }
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    vista.mostrarMensajeError("Operación interrumpida.");
                } catch (ExecutionException ex) {
                    Throwable causa = ex.getCause();
                    String detalle = (causa != null && causa.getMessage() != null && !causa.getMessage().isBlank())
                            ? causa.getMessage()
                            : "Error inesperado al consultar el historial de pruebas.";
                    vista.mostrarMensajeError(detalle);
                }
            }
        };
        worker.execute();
    }
}