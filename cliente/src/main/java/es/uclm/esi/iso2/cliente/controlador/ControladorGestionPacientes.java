package es.uclm.esi.iso2.cliente.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionPacientes;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionPacientes.Modo;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina el formulario y sus operaciones. Su ciclo de vida se invoca en el EDT. */
public final class ControladorGestionPacientes {

    private static final String ERROR_ACCESO = "Se requiere una sesión de personal administrativo.";
    private static final String ERROR_CONSULTA = "No se pudo completar la consulta. Inténtelo más tarde.";
    private static final String ERROR_ESCRITURA =
            "No se pudo confirmar el resultado. Consulte el DNI antes de repetir la operación.";

    private final VistaGestionPacientes vista;
    private final GestionPacientes servicio;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final EstadoGestionPacientes estado = new EstadoGestionPacientes();
    private boolean iniciado;
    private SesionUsuario sesionDeLaVista;
    private long contexto;

    public ControladorGestionPacientes(VistaGestionPacientes vista, GestionPacientes servicio,
            Supplier<Optional<SesionUsuario>> sesionActual) {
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
        vista.agregarListenerConsulta(evento -> consultar());
        vista.agregarListenerPrepararAlta(evento -> prepararAlta());
        vista.agregarListenerGuardar(evento -> guardar());
        vista.agregarListenerBaja(evento -> solicitarBaja());
        vista.agregarListenerLimpiar(evento -> limpiar());
    }

    /** Prepara la pantalla cuando la navegación entra en CU12. */
    public void activar() {
        iniciar();
        contexto++;
        sesionDeLaVista = sesionActual.get()
                .filter(sesion -> sesion.rol() == Rol.ADMINISTRATIVO)
                .orElse(null);
        restablecerFormulario();
        if (sesionDeLaVista == null) {
            vista.mostrarError(ERROR_ACCESO);
        }
    }

    /** Invalida los resultados pendientes cuando la navegación abandona CU12. */
    public void desactivar() {
        exigirEdt();
        contexto++;
        sesionDeLaVista = null;
        restablecerFormulario();
    }

    private void consultar() {
        if (!puedeActuar()) {
            return;
        }
        String dni = vista.leerDniBusqueda();
        estado.limpiar();
        vista.limpiarFicha();
        if (dni.isBlank()) {
            vista.mostrarError("Introduzca el DNI que desea consultar.");
            actualizarControles();
            return;
        }
        ejecutar(() -> servicio.consultarPaciente(dni), this::mostrarConsulta,
                "La consulta fue rechazada. Revise el DNI.", ERROR_CONSULTA);
    }

    private void mostrarConsulta(Optional<PacienteDto> resultado) {
        if (resultado.isEmpty()) {
            vista.mostrarMensaje("No se encontró un paciente con ese DNI.");
            return;
        }
        mostrarFicha(resultado.orElseThrow());
        vista.mostrarMensaje("Paciente encontrado.");
    }

    private void prepararAlta() {
        if (puedeActuar()) {
            estado.prepararAlta();
            vista.prepararFormularioAlta(vista.leerDniBusqueda());
            vista.mostrarMensaje("");
            actualizarControles();
        }
    }

    private void guardar() {
        if (!puedeActuar()) {
            return;
        }
        boolean alta = estado.modo() == Modo.ALTA;
        PacienteDto seleccionado = estado.pacienteSeleccionado();
        if (!alta && (seleccionado == null || !seleccionado.activo())) {
            return;
        }
        var entrada = vista.leerFormulario();
        String dni = alta ? entrada.dni() : seleccionado.dni();
        if (dni.isBlank() || entrada.nombre().isBlank() || entrada.apellidos().isBlank()
                || entrada.fechaNacimiento().isBlank() || entrada.telefono().isBlank() || entrada.email().isBlank()) {
            vista.mostrarError("Rellene todos los campos del formulario.");
            return;
        }
        LocalDate fecha;
        try {
            fecha = LocalDate.parse(entrada.fechaNacimiento());
        } catch (DateTimeParseException excepcion) {
            vista.mostrarError("Introduzca una fecha válida con formato AAAA-MM-DD.");
            return;
        }
        var datos = new DatosPacienteDto(entrada.nombre(), entrada.apellidos(), fecha,
                entrada.telefono(), entrada.email());
        if (alta) {
            ejecutar(() -> servicio.darAltaPaciente(dni, datos),
                    paciente -> mostrarResultado(paciente, "Paciente dado de alta."),
                    "El alta fue rechazada. Revise los datos y si el DNI ya está registrado.", ERROR_ESCRITURA);
        } else {
            ejecutar(() -> servicio.modificarPaciente(dni, datos),
                    paciente -> mostrarResultado(paciente, "Cambios guardados."),
                    "La modificación fue rechazada. Revise los datos y el estado del paciente.", ERROR_ESCRITURA);
        }
    }

    private void solicitarBaja() {
        if (!puedeActuar()) {
            return;
        }
        PacienteDto paciente = estado.pacienteSeleccionado();
        if (paciente == null || !paciente.activo()) {
            return;
        }
        long contextoConfirmacion = contexto;
        if (!vista.confirmarBaja(paciente.dni()) || contextoConfirmacion != contexto
                || paciente != estado.pacienteSeleccionado() || !puedeActuar()) {
            return;
        }
        ejecutar(() -> servicio.darBajaPaciente(paciente.dni()),
                resultado -> mostrarResultado(resultado, "Paciente dado de baja."),
                "La baja fue rechazada. Consulte el estado del paciente.", ERROR_ESCRITURA);
    }

    private void limpiar() {
        if (puedeActuar()) {
            restablecerFormulario();
        }
    }

    private void mostrarResultado(PacienteDto paciente, String mensaje) {
        mostrarFicha(paciente);
        vista.mostrarMensaje(mensaje);
    }

    private void mostrarFicha(PacienteDto paciente) {
        estado.seleccionar(paciente);
        vista.mostrarPaciente(paciente);
    }

    private <T> void ejecutar(Supplier<T> llamada, Consumer<T> alCompletar, String rechazo, String errorTecnico) {
        long contextoSolicitud = contexto;
        estado.establecerOperacionEnCurso(true);
        vista.mostrarMensaje("Operación en curso…");
        actualizarControles();

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return llamada.get();
            }

            @Override
            protected void done() {
                try {
                    if (contextoSolicitud != contexto) {
                        return;
                    }
                    if (!tieneAcceso()) {
                        desactivar();
                        vista.mostrarError(ERROR_ACCESO);
                        return;
                    }
                    alCompletar.accept(get());
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    vista.mostrarError(errorTecnico);
                } catch (ExecutionException excepcion) {
                    vista.mostrarError(excepcion.getCause() instanceof IllegalArgumentException
                            ? rechazo : errorTecnico);
                } finally {
                    estado.establecerOperacionEnCurso(false);
                    actualizarControles();
                }
            }
        }.execute();
    }

    private boolean puedeActuar() {
        if (!tieneAcceso()) {
            desactivar();
            vista.mostrarError(ERROR_ACCESO);
            return false;
        }
        return !estado.operacionEnCurso();
    }

    private boolean tieneAcceso() {
        return sesionDeLaVista != null && sesionActual.get().orElse(null) == sesionDeLaVista;
    }

    private void restablecerFormulario() {
        estado.limpiar();
        vista.limpiarFormulario();
        actualizarControles();
    }

    private void actualizarControles() {
        vista.actualizarControles(estado, tieneAcceso());
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU12 debe ejecutarse en el EDT");
        }
    }
}
