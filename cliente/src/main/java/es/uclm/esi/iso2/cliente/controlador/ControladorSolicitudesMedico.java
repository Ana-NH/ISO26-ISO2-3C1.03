package es.uclm.esi.iso2.cliente.controlador;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/** Coordina el formulario de CU06. Su ciclo de vida se invoca en el EDT. */
public final class ControladorSolicitudesMedico {

    private static final String ERROR_ACCESO = "Se requiere una sesión de médico.";
    private static final String ERROR_VALIDACION = "La solicitud fue rechazada. Revise los datos introducidos.";
    private static final String ERROR_TECNICO =
            "No se pudo confirmar el registro. Compruebe el resultado antes de volver a enviar la solicitud.";

    private final VistaSolicitudPruebaDiagnostica vista;
    private final SolicitudPruebaDiagnostica servicio;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private boolean iniciado;
    private boolean registroEnCurso;
    private SesionUsuario sesionDeLaVista;
    private long contexto;

    public ControladorSolicitudesMedico(VistaSolicitudPruebaDiagnostica vista, SolicitudPruebaDiagnostica servicio,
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
        vista.agregarListenerRegistrar(evento -> registrar());
        vista.agregarListenerLimpiar(evento -> limpiar());
    }

    /** Prepara el formulario para una nueva entrada en CU06. */
    public void activar() {
        iniciar();
        contexto++;
        sesionDeLaVista = sesionActual.get().filter(sesion -> sesion.rol() == Rol.MEDICO).orElse(null);
        vista.limpiarFormulario();
        vista.establecerOperacionEnCurso(false);
        if (sesionDeLaVista == null) {
            vista.mostrarError(ERROR_ACCESO);
        }
    }

    /** Invalida la presentación del resultado de cualquier registro pendiente. */
    public void desactivar() {
        exigirEdt();
        contexto++;
        sesionDeLaVista = null;
        vista.limpiarFormulario();
        vista.establecerOperacionEnCurso(false);
    }

    private void registrar() {
        if (!tieneAcceso()) {
            vista.mostrarError(ERROR_ACCESO);
            return;
        }
        if (registroEnCurso) {
            vista.mostrarError("Todavía hay un registro en curso. Espere a que termine el envío anterior.");
            return;
        }

        var datos = new DatosSolicitudPruebaDto(
                vista.getDniPacienteIntroducido(), vista.getCodigoTipoPruebaIntroducido(),
                vista.getIndicacionClinicaIntroducida(), vista.getJustificacionIntroducida(),
                vista.getPrioridadSeleccionada());

        if (datos.dniPaciente().isBlank() || datos.codigoTipoPrueba().isBlank()
                || datos.indicacionClinica().isBlank() || datos.justificacion().isBlank()
                || datos.prioridad() == null) {
            vista.mostrarErrorValidacion("Rellene todos los campos y seleccione una prioridad.");
            return;
        }
        ejecutarRegistro(datos);
    }

    private void limpiar() {
        if (tieneAcceso()) {
            vista.limpiarFormulario();
        }
    }

    private void ejecutarRegistro(DatosSolicitudPruebaDto datos) {
        long contextoRegistro = contexto;
        registroEnCurso = true;
        vista.limpiarMensaje();
        vista.establecerOperacionEnCurso(true);

        new SwingWorker<SolicitudPruebaDto, Void>() {
            @Override
            protected SolicitudPruebaDto doInBackground() {
                return Objects.requireNonNull(servicio.solicitarPruebaDiagnostica(datos));
            }

            @Override
            protected void done() {
                registroEnCurso = false;
                if (contextoRegistro != contexto) {
                    return;
                }
                if (!tieneAcceso()) {
                    desactivar();
                    vista.mostrarError("La sesión de médico ya no está activa. No se pudo confirmar el registro.");
                    return;
                }
                try {
                    SolicitudPruebaDto resultado = get();
                    vista.limpiarFormulario();
                    vista.mostrarConfirmacion(resultado.idSolicitud(), resultado.estado());
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    vista.mostrarError(ERROR_TECNICO);
                } catch (ExecutionException excepcion) {
                    if (excepcion.getCause() instanceof IllegalArgumentException) {
                        vista.mostrarErrorValidacion(ERROR_VALIDACION);
                    } else {
                        vista.mostrarError(ERROR_TECNICO);
                    }
                } finally {
                    vista.establecerOperacionEnCurso(false);
                }
            }
        }.execute();
    }

    private boolean tieneAcceso() {
        return sesionDeLaVista != null && sesionActual.get().orElse(null) == sesionDeLaVista;
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU06 debe ejecutarse en el EDT");
        }
    }
}
