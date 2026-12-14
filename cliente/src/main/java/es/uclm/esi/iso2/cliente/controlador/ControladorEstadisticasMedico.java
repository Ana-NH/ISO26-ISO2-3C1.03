package es.uclm.esi.iso2.cliente.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasMedico;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasMedico;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;

/**
 * Controlador MVC de la consulta de estadísticas del médico (CU11 / RF11).
 */
public final class ControladorEstadisticasMedico {

    private static final String MENSAJE_SIN_SESION =
            "Se necesita una sesión activa de médico para consultar estadísticas.";
    private static final String MENSAJE_ERROR_CONSULTA =
            "No se pudieron consultar las estadísticas. Inténtelo de nuevo.";

    private final VistaEstadisticasMedico vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<Function<FiltroEstadisticasMedicoDto,
            EstadisticasSolicitudesMedicoDto>>> estadisticasDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final Consumer<SwingWorker<?, ?>> lanzarTrabajo;

    private Contexto activo;
    private Trabajo trabajoVisible;
    private boolean ocupado;
    private boolean iniciado;

    public ControladorEstadisticasMedico(
            VistaEstadisticasMedico vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<Function<FiltroEstadisticasMedicoDto,
                    EstadisticasSolicitudesMedicoDto>>> estadisticasDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado) {
        this(vista, sesionActual, estadisticasDe, accesoTerminado, SwingWorker::execute);
    }

    public ControladorEstadisticasMedico(
            VistaEstadisticasMedico vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<Function<FiltroEstadisticasMedicoDto,
                    EstadisticasSolicitudesMedicoDto>>> estadisticasDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado,
            Consumer<SwingWorker<?, ?>> lanzarTrabajo) {
        this.vista = Objects.requireNonNull(vista, "vista no puede ser nula");
        this.sesionActual = Objects.requireNonNull(sesionActual, "sesionActual no puede ser nula");
        this.estadisticasDe = Objects.requireNonNull(estadisticasDe, "estadisticasDe no puede ser nula");
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado, "accesoTerminado no puede ser nulo");
        this.lanzarTrabajo = Objects.requireNonNull(lanzarTrabajo, "lanzarTrabajo no puede ser nulo");
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alConsultar(this::consultar);
        vista.alLimpiar(this::limpiar);
        vista.limpiarResultados();
        vista.renderizar(null, "Inicie sesión como médico para consultar estadísticas.");
    }

    public void activar() {
        exigirEdt();
        iniciar();
        desactivar();

        SesionUsuario sesion = sesionActual.get()
                .filter(usuario -> usuario.rol() == Rol.MEDICO)
                .orElse(null);
        if (sesion == null) {
            vista.mostrarMensajeError(MENSAJE_SIN_SESION);
            return;
        }

        Optional<Function<FiltroEstadisticasMedicoDto, EstadisticasSolicitudesMedicoDto>> consulta =
                estadisticasDe.apply(sesion);
        if (consulta.isEmpty()) {
            vista.mostrarMensajeError(MENSAJE_SIN_SESION);
            return;
        }

        activo = new Contexto(sesion, consulta.get());
        vista.limpiarFiltros();
        vista.limpiarResultados();
        consultar();
    }

    public void desactivar() {
        exigirEdt();
        activo = null;
        trabajoVisible = null;
        ocupado = false;
        vista.establecerCargando(false);
        vista.limpiarFiltros();
        vista.limpiarResultados();
        vista.mostrarMensajeInformacion("La consulta de estadísticas está inactiva.");
    }

    public boolean estaOcupado() {
        return ocupado;
    }

    private void consultar() {
        exigirEdt();
        if (estaOcupado()) {
            return;
        }

        Contexto contexto = activo;
        if (!vigente(contexto)) {
            vista.mostrarMensajeError(MENSAJE_SIN_SESION);
            return;
        }

        LocalDate desde;
        LocalDate hasta;
        try {
            desde = parsearFecha(vista.leerFechaDesde(), "Fecha desde");
            hasta = parsearFecha(vista.leerFechaHasta(), "Fecha hasta");
        } catch (IllegalArgumentException excepcion) {
            vista.mostrarMensajeError(excepcion.getMessage());
            return;
        }

        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            vista.mostrarMensajeError("La fecha desde no puede ser posterior a la fecha hasta.");
            return;
        }

        FiltroEstadisticasMedicoDto filtro = new FiltroEstadisticasMedicoDto(
                null,
                desde,
                hasta,
                vista.modalidadSeleccionada(),
                vista.prioridadSeleccionada());
        Trabajo trabajo = new Trabajo(contexto, filtro);
        trabajoVisible = trabajo;
        ocupado = true;
        vista.establecerCargando(true);

        SwingWorker<EstadisticasSolicitudesMedicoDto, Void> trabajador =
                new SwingWorker<>() {
                    @Override
                    protected EstadisticasSolicitudesMedicoDto doInBackground() {
                        return trabajo.contexto().consulta().apply(trabajo.filtro());
                    }

                    @Override
                    protected void done() {
                        terminar(trabajo, this);
                    }
                };

        try {
            lanzarTrabajo.accept(trabajador);
        } catch (RuntimeException excepcion) {
            trabajoVisible = null;
            ocupado = false;
            vista.establecerCargando(false);
            vista.mostrarMensajeError("No se pudo iniciar la consulta de estadísticas.");
        }
    }

    private void terminar(
            Trabajo trabajo,
            SwingWorker<EstadisticasSolicitudesMedicoDto, Void> trabajador) {
        if (trabajoVisible != trabajo) {
            return;
        }
        if (!vigente(trabajo.contexto())) {
            trabajoVisible = null;
            ocupado = false;
            return;
        }

        EstadisticasSolicitudesMedicoDto resultado = null;
        Throwable fallo = null;
        try {
            resultado = trabajador.get();
        } catch (ExecutionException excepcion) {
            fallo = excepcion.getCause();
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
            fallo = excepcion;
        } catch (CancellationException excepcion) {
            fallo = excepcion;
        }

        trabajoVisible = null;
        ocupado = false;

        if (fallo instanceof SecurityException) {
            accesoTerminado.accept(trabajo.contexto().sesion(), false);
            return;
        }
        if (!vigente(trabajo.contexto())) {
            return;
        }

        vista.establecerCargando(false);
        if (fallo != null) {
            vista.mostrarMensajeError(mensajeError(fallo));
        } else if (resultado == null) {
            vista.mostrarMensajeError(MENSAJE_ERROR_CONSULTA);
        } else {
            vista.renderizar(resultado, "Estadísticas actualizadas correctamente.");
        }
    }

    private void limpiar() {
        exigirEdt();
        if (estaOcupado()) {
            return;
        }
        vista.limpiarFiltros();
        vista.limpiarResultados();
        if (vigente(activo)) {
            vista.mostrarMensajeInformacion("Filtros y resultados limpiados.");
        } else {
            vista.mostrarMensajeError(MENSAJE_SIN_SESION);
        }
    }

    private boolean vigente(Contexto contexto) {
        return contexto != null
                && contexto == activo
                && sesionActual.get().orElse(null) == contexto.sesion()
                && estadisticasDe.apply(contexto.sesion()).isPresent();
    }

    private static LocalDate parsearFecha(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException excepcion) {
            throw new IllegalArgumentException(
                    campo + " debe tener formato AAAA-MM-DD.",
                    excepcion);
        }
    }

    private static String mensajeError(Throwable fallo) {
        if (fallo instanceof IllegalArgumentException
                || fallo instanceof IllegalStateException) {
            String mensaje = fallo.getMessage();
            if (mensaje != null && !mensaje.isBlank()) {
                return mensaje;
            }
        }
        if (fallo instanceof InterruptedException) {
            return "La consulta de estadísticas fue interrumpida.";
        }
        if (fallo instanceof CancellationException) {
            return "La consulta de estadísticas fue cancelada.";
        }
        return MENSAJE_ERROR_CONSULTA;
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU11 debe ejecutarse en el EDT.");
        }
    }

    private record Contexto(
            SesionUsuario sesion,
            Function<FiltroEstadisticasMedicoDto, EstadisticasSolicitudesMedicoDto> consulta) {
    }

    private record Trabajo(Contexto contexto, FiltroEstadisticasMedicoDto filtro) {
    }
}
