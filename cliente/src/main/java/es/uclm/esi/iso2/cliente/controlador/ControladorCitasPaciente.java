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

import es.uclm.esi.iso2.cliente.modelo.EstadoCitasPaciente;
import es.uclm.esi.iso2.cliente.modelo.EstadoCitasPaciente.Accion;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaCitasPaciente;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.CodigoErrorAccesoCitas;
import es.uclm.esi.iso2.contratos.ErrorAccesoCitas;
import es.uclm.esi.iso2.contratos.Rol;

public final class ControladorCitasPaciente {

    private final VistaCitasPaciente vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<CitasPaciente>> citasDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final EstadoCitasPaciente estado = new EstadoCitasPaciente();
    private Contexto activo;
    private Trabajo enCurso;
    private Object dialogo;
    private boolean actualizado;
    private SesionUsuario gestionDenegadaPara;
    private boolean iniciado;

    public ControladorCitasPaciente(VistaCitasPaciente vista, Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<CitasPaciente>> citasDe, BiConsumer<SesionUsuario, Boolean> accesoTerminado) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.citasDe = Objects.requireNonNull(citasDe);
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alActualizar(this::consultar);
        vista.alConfirmar(() -> actuar(Accion.CONFIRMAR));
        vista.alSolicitarCambio(() -> actuar(Accion.SOLICITAR_CAMBIO));
        vista.alCancelar(() -> actuar(Accion.CANCELAR));
        vista.alCambiarSeleccion(() -> {
            estado.seleccionar(vista.filaSeleccionada());
            actualizarControles();
        });
        actualizarControles();
    }

    public void activar() {
        exigirEdt();
        desactivar();
        sesionActual.get().filter(sesion -> sesion.rol() == Rol.PACIENTE).ifPresent(sesion ->
                citasDe.apply(sesion).ifPresent(contrato -> activo = new Contexto(sesion, contrato)));
        if (ocupado()) {
            vista.mostrarMensaje("Esperando a que termine la operación en curso…", false);
        } else {
            consultar();
        }
    }

    public void desactivar() {
        exigirEdt();
        activo = null;
        dialogo = null;
        actualizado = false;
        if (!mismaSesion(gestionDenegadaPara)) {
            gestionDenegadaPara = null;
        }
        estado.limpiar();
        vista.limpiar();
        actualizarControles();
    }

    private void consultar() {
        if (vigente(activo) && !ocupado() && dialogo == null) {
            ejecutar(null, null, null);
        }
    }

    private void actuar(Accion accion) {
        Contexto contexto = activo;
        CitaPacienteDto cita = estado.seleccionada().orElse(null);
        if (!vigente(contexto) || !actualizado || gestionDenegadaPara == contexto.sesion()
                || ocupado() || dialogo != null || !accion.disponiblePara(cita)) {
            return;
        }

        String motivo = null;
        if (accion != Accion.CONFIRMAR) {
            Object turno = new Object();
            dialogo = turno;
            actualizarControles();
            boolean aceptada;
            try {
                if (accion == Accion.SOLICITAR_CAMBIO) {
                    motivo = vista.pedirMotivo();
                    aceptada = motivo != null;
                } else {
                    aceptada = vista.confirmarCancelacion(cita);
                }
            } finally {
                if (dialogo == turno) {
                    dialogo = null;
                    actualizarControles();
                }
            }
            if (!aceptada || !vigente(contexto) || estado.seleccionada().orElse(null) != cita) {
                return;
            }
            if (motivo != null && motivo.isBlank()) {
                vista.mostrarMensaje("Introduzca el motivo del cambio.", true);
                return;
            }
        }

        ejecutar(accion, cita, motivo);
    }

    private void ejecutar(Accion accion, CitaPacienteDto cita, String motivo) {
        Trabajo trabajo = new Trabajo(activo);
        enCurso = trabajo;
        vista.mostrarMensaje("Operación en curso…", false);
        actualizarControles();
        new SwingWorker<Resultado, Void>() {
            @Override
            protected Resultado doInBackground() {
                var contrato = trabajo.contexto().contrato();
                if (accion == null) {
                    return new Resultado(null, contrato.consultarCitas(), null);
                }
                boolean aplicada = switch (accion) {
                    case CONFIRMAR -> contrato.confirmarCita(cita.idCita());
                    case SOLICITAR_CAMBIO -> contrato.solicitarCambioCita(cita.idCita(), motivo);
                    case CANCELAR -> contrato.cancelarCita(cita.idCita());
                };
                try {
                    return new Resultado(aplicada, contrato.consultarCitas(), null);
                } catch (RuntimeException fallo) {
                    return new Resultado(aplicada, List.of(), fallo);
                }
            }

            @Override
            protected void done() {
                if (enCurso != trabajo) {
                    return;
                }
                enCurso = null;
                if (!vigente(trabajo.contexto())) {
                    if (mismaSesion(trabajo.contexto().sesion())) {
                        conservarDenegacionDeGestion();
                        if (vigente(activo)) {
                            consultar();
                            actualizarControles();
                        }
                    }
                    return;
                }
                try {
                    aplicar(get(), trabajo.contexto(), accion);
                } catch (ExecutionException fallo) {
                    informarFallo(fallo.getCause(), trabajo.contexto(), accion);
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    informarFallo(fallo, trabajo.contexto(), accion);
                } finally {
                    actualizarControles();
                }
            }

            private void conservarDenegacionDeGestion() {
                if (accion == null) {
                    return;
                }
                try {
                    // done() se ejecuta en el EDT una vez finalizado el trabajo.
                    get();
                } catch (ExecutionException fallo) {
                    if (fallo.getCause() instanceof ErrorAccesoCitas acceso
                            && acceso.codigo() == CodigoErrorAccesoCitas.ACCESO_DENEGADO) {
                        gestionDenegadaPara = trabajo.contexto().sesion();
                    }
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void aplicar(Resultado resultado, Contexto contexto, Accion accion) {
        boolean aplicada = Boolean.TRUE.equals(resultado.aplicada());
        String mensajeEscritura = aplicada ? mensajeAplicada(accion) : "La operación ya no está disponible.";
        if (resultado.falloRefresco() instanceof ErrorAccesoCitas acceso) {
            atenderAcceso(acceso, contexto, true, aplicada, mensajeEscritura + " ");
            return;
        }
        if (resultado.falloRefresco() instanceof SecurityException) {
            accesoTerminado.accept(contexto.sesion(), aplicada);
            return;
        }
        if (resultado.falloRefresco() != null) {
            actualizado = false;
            vista.mostrarMensaje(mensajeEscritura + " No se pudo actualizar el listado. Pulse Actualizar.", true);
            return;
        }

        String id = estado.seleccionada().map(CitaPacienteDto::idCita).orElse(null);
        int fila = estado.actualizar(resultado.citas(), id);
        vista.mostrarCitas(resultado.citas(), fila);
        actualizado = true;
        if (accion == null) {
            vista.mostrarMensaje(resultado.citas().isEmpty() ? "No hay citas." : "Listado actualizado.", false);
        } else {
            vista.mostrarMensaje(mensajeEscritura, !aplicada);
        }
    }

    private String mensajeAplicada(Accion accion) {
        return switch (accion) {
            case CONFIRMAR -> "Cita confirmada.";
            case SOLICITAR_CAMBIO -> "Cambio solicitado.";
            case CANCELAR -> "Cita cancelada.";
        };
    }

    private void informarFallo(Throwable fallo, Contexto contexto, Accion accion) {
        actualizado = false;
        if (fallo instanceof ErrorAccesoCitas acceso) {
            atenderAcceso(acceso, contexto, accion == null, false, "");
        } else if (fallo instanceof SecurityException) {
            accesoTerminado.accept(contexto.sesion(), false);
        } else if (fallo instanceof IllegalArgumentException) {
            vista.mostrarMensaje("La entrada o la acción no es válida. Pulse Actualizar.", true);
        } else {
            vista.mostrarMensaje(accion == null
                    ? "No se pudo consultar el listado. Pulse Actualizar."
                    : "No se pudo confirmar el resultado de la operación. Pulse Actualizar.", true);
        }
    }

    private void atenderAcceso(ErrorAccesoCitas error, Contexto contexto, boolean consulta,
            boolean aplicada, String prefijo) {
        if (error.codigo() == CodigoErrorAccesoCitas.SESION_INVALIDA) {
            accesoTerminado.accept(contexto.sesion(), aplicada);
            return;
        }
        if (consulta) {
            actualizado = false;
            estado.limpiar();
            vista.limpiar();
            vista.mostrarMensaje(prefijo + "No tiene autorización para consultar sus citas.", true);
        } else {
            gestionDenegadaPara = contexto.sesion();
            vista.mostrarMensaje("No tiene autorización para gestionar sus citas.", true);
        }
    }

    private boolean vigente(Contexto contexto) {
        return contexto != null && activo == contexto && mismaSesion(contexto.sesion());
    }

    private boolean mismaSesion(SesionUsuario usuario) {
        return usuario != null && sesionActual.get().orElse(null) == usuario;
    }

    private boolean ocupado() {
        return enCurso != null && activo != null && enCurso.contexto().sesion() == activo.sesion();
    }

    private void actualizarControles() {
        boolean disponible = vigente(activo) && !ocupado() && dialogo == null;
        CitaPacienteDto cita = disponible && actualizado && gestionDenegadaPara != activo.sesion()
                ? estado.seleccionada().orElse(null) : null;
        vista.actualizarControles(disponible, Accion.CONFIRMAR.disponiblePara(cita),
                Accion.SOLICITAR_CAMBIO.disponiblePara(cita), Accion.CANCELAR.disponiblePara(cita));
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU01 debe ejecutarse en el EDT.");
        }
    }

    private record Contexto(SesionUsuario sesion, CitasPaciente contrato) { }
    private record Trabajo(Contexto contexto) { }
    private record Resultado(Boolean aplicada, List<CitaPacienteDto> citas, RuntimeException falloRefresco) { }
}
