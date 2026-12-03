package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.ParametroSistemaDto;
import es.uclm.esi.iso2.contratos.Rol;

/**
 * Controlador MVC para la configuración de parámetros del sistema (CU17 / RF17).
 * Coordina la vista Swing con el contrato compartido ejecutando las llamadas fuera del EDT.
 */
public class ControladorConfiguracionParametros {

    private final VistaConfiguracionParametros vista;
    private final GestionParametrosSistema servicio;
    private final Supplier<Optional<SesionUsuario>> proveedorSesion;
    private boolean activo;
    private boolean ocupado;

    public ControladorConfiguracionParametros(
            VistaConfiguracionParametros vista,
            GestionParametrosSistema servicio,
            Supplier<Optional<SesionUsuario>> proveedorSesion) {
        this.vista = Objects.requireNonNull(vista, "vista no puede ser nula");
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.proveedorSesion = Objects.requireNonNull(proveedorSesion, "proveedorSesion no puede ser nulo");

        this.vista.alGuardar(this::guardarParametro);
        this.vista.alConsultar(this::consultarParametro);
        this.vista.alEliminar(this::eliminarParametro);
        this.vista.alRefrescar(this::cargarTodosLosParametros);
        this.vista.alLimpiar(this::limpiar);
    }

    public void activar() {
        activo = true;
        vista.limpiarFormulario();
        if (verificarSesionAdministrador()) {
            cargarTodosLosParametros();
        }
    }

    public void desactivar() {
        activo = false;
        vista.limpiarFormulario();
    }

    public boolean estaOcupado() {
        return ocupado;
    }

    private void limpiar() {
        if (!ocupado) {
            vista.limpiarFormulario();
        }
    }

    private void guardarParametro() {
        if (!puedeEjecutar()) {
            return;
        }
        String clave = vista.getClave();
        String valor = vista.getValor();
        String descripcion = vista.getDescripcion();
        String categoria = vista.getCategoria();

        if (clave == null || clave.trim().isEmpty()) {
            vista.mostrarMensajeError("La clave del parámetro es obligatoria.");
            return;
        }
        if (categoria == null || categoria.trim().isEmpty()) {
            vista.mostrarMensajeError("La categoría del parámetro es obligatoria.");
            return;
        }

        ejecutarEnSegundoPlano(
                () -> {
                    boolean guardado = servicio.establecerParametro(clave, valor, descripcion, categoria);
                    List<ParametroSistemaDto> lista = guardado ? servicio.obtenerTodosLosParametros() : null;
                    return new ResultadoGuardar(guardado, lista);
                },
                resultado -> {
                    if (resultado.guardado()) {
                        vista.mostrarParametros(resultado.parametros());
                        vista.mostrarMensajeExito("Parámetro guardado correctamente.");
                    } else {
                        vista.mostrarMensajeError("No se pudo guardar el parámetro. Revisa los datos introducidos.");
                    }
                });
    }

    private void consultarParametro() {
        if (!puedeEjecutar()) {
            return;
        }
        String clave = vista.getClave();
        if (clave == null || clave.trim().isEmpty()) {
            vista.mostrarMensajeError("Introduce la clave del parámetro a consultar.");
            return;
        }

        ejecutarEnSegundoPlano(
                () -> servicio.obtenerParametro(clave),
                encontrado -> {
                    if (encontrado.isPresent()) {
                        vista.mostrarParametroEnFormulario(encontrado.get());
                        vista.mostrarMensajeExito("Parámetro encontrado.");
                    } else {
                        vista.mostrarMensajeError("No existe ningún parámetro con la clave indicada.");
                    }
                });
    }

    private void eliminarParametro() {
        if (!puedeEjecutar()) {
            return;
        }
        String clave = vista.getClave();
        if (clave == null || clave.trim().isEmpty()) {
            vista.mostrarMensajeError("Introduce la clave del parámetro a eliminar.");
            return;
        }

        ejecutarEnSegundoPlano(
                () -> {
                    boolean eliminado = servicio.eliminarParametro(clave);
                    List<ParametroSistemaDto> lista = eliminado ? servicio.obtenerTodosLosParametros() : null;
                    return new ResultadoEliminar(eliminado, lista);
                },
                resultado -> {
                    if (resultado.eliminado()) {
                        vista.limpiarFormulario();
                        vista.mostrarParametros(resultado.parametros());
                        vista.mostrarMensajeExito("Parámetro eliminado correctamente.");
                    } else {
                        vista.mostrarMensajeError("No se encontró el parámetro a eliminar.");
                    }
                });
    }

    private void cargarTodosLosParametros() {
        if (!puedeEjecutar()) {
            return;
        }

        ejecutarEnSegundoPlano(
                servicio::obtenerTodosLosParametros,
                parametros -> {
                    vista.mostrarParametros(parametros);
                    vista.mostrarMensajeExito("Parámetros cargados: " + parametros.size() + ".");
                });
    }

    private boolean puedeEjecutar() {
        if (!activo || ocupado) {
            return false;
        }
        return verificarSesionAdministrador();
    }

    private boolean verificarSesionAdministrador() {
        Optional<SesionUsuario> sesion = proveedorSesion.get();
        if (sesion == null || sesion.isEmpty() || sesion.get().rol() != Rol.ADMINISTRADOR) {
            vista.mostrarMensajeError("Acceso restringido: se requiere sesión de ADMINISTRADOR.");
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
                            : "Error inesperado al comunicarse con el servidor.";
                    vista.mostrarMensajeError(detalle);
                }
            }
        };
        worker.execute();
    }

    private record ResultadoGuardar(boolean guardado, List<ParametroSistemaDto> parametros) {
    }

    private record ResultadoEliminar(boolean eliminado, List<ParametroSistemaDto> parametros) {
    }
}