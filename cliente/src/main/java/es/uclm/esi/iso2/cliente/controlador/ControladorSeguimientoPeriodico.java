package es.uclm.esi.iso2.cliente.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.modelo.EstadoSeguimientoPeriodico.TipoMensaje;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico.EntradaFormulario;
import es.uclm.esi.iso2.contratos.DatosPrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.PrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina el formulario de CU07. El ciclo de vida y la presentación se gestionan en el EDT. */
public final class ControladorSeguimientoPeriodico {

    private static final String RESULTADO_INCIERTO =
            "No se pudo confirmar el registro. Repetir el envío podría crear otra prescripción.";

    private final VistaSeguimientoPeriodico vista;
    private final EstadoSeguimientoPeriodico estado = new EstadoSeguimientoPeriodico();
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionSeguimientoPeriodico>> seguimientoDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final Set<SesionUsuario> sesionesOcupadas = Collections.newSetFromMap(new IdentityHashMap<>());

    private Contexto activo;
    private boolean iniciado;

    public ControladorSeguimientoPeriodico(VistaSeguimientoPeriodico vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionSeguimientoPeriodico>> seguimientoDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.seguimientoDe = Objects.requireNonNull(seguimientoDe);
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alRegistrar(this::registrar);
        vista.alLimpiar(this::limpiar);
        actualizarControles();
    }

    public void activar() {
        iniciar();
        desactivar();
        activo = sesionActual.get().filter(sesion -> sesion.rol() == Rol.MEDICO)
                .flatMap(sesion -> seguimientoDe.apply(sesion).map(contrato -> new Contexto(sesion, contrato)))
                .orElse(null);
        if (!vigente(activo)) {
            mostrarMensaje("Se requiere una sesión médica con acceso al seguimiento periódico.", TipoMensaje.ERROR);
        } else if (sesionesOcupadas.contains(activo.sesion())) {
            mostrarMensaje("Esperando a que termine el registro en curso…", TipoMensaje.INFORMACION);
        }
        actualizarControles();
    }

    public void desactivar() {
        exigirEdt();
        activo = null;
        vista.limpiarFormulario();
        limpiarMensaje();
        actualizarControles();
    }

    private void registrar() {
        exigirEdt();
        Contexto contexto = activo;
        if (!vigente(contexto) || sesionesOcupadas.contains(contexto.sesion())) {
            return;
        }

        DatosPrescripcionSeguimientoDto datos;
        try {
            datos = validarYConvertir(vista.leerFormulario());
        } catch (IllegalArgumentException ex) {
            mostrarMensaje(ex.getMessage(), TipoMensaje.VALIDACION);
            return;
        }
        ejecutarRegistro(contexto, datos);
    }

    private void limpiar() {
        exigirEdt();
        if (vigente(activo) && !sesionesOcupadas.contains(activo.sesion())) {
            vista.limpiarFormulario();
            limpiarMensaje();
        }
    }

    private DatosPrescripcionSeguimientoDto validarYConvertir(EntradaFormulario entrada) {
        String dni = exigirTexto(entrada.dniPaciente(), "Introduzca el DNI del paciente.");
        String tipo = exigirTexto(entrada.codigoTipoPrueba(), "Introduzca el código del tipo de prueba.");
        String indicacion = exigirTexto(entrada.indicacionClinica(), "Introduzca la indicación clínica.");
        String justificacion = exigirTexto(entrada.justificacion(), "Introduzca la justificación.");
        if (entrada.prioridad() == null) {
            throw new IllegalArgumentException("Seleccione una prioridad.");
        }
        LocalDate fecha = convertirFecha(entrada.fechaInicio());
        int intervalo = enteroPositivo(entrada.intervalo(), "El intervalo");
        if (entrada.unidad() == null) {
            throw new IllegalArgumentException("Seleccione una unidad de periodicidad.");
        }
        int numeroPruebas = enteroPositivo(entrada.numeroPruebas(), "El número total de pruebas");
        return new DatosPrescripcionSeguimientoDto(dni, tipo, indicacion, justificacion, entrada.prioridad(),
                fecha, intervalo, entrada.unidad(), numeroPruebas);
    }

    private void ejecutarRegistro(Contexto contexto, DatosPrescripcionSeguimientoDto datos) {
        sesionesOcupadas.add(contexto.sesion());
        mostrarMensaje("Registrando prescripción…", TipoMensaje.INFORMACION);
        actualizarControles();
        try {
            new SwingWorker<PrescripcionSeguimientoDto, Void>() {
                @Override
                protected PrescripcionSeguimientoDto doInBackground() {
                    return contexto.contrato().prescribirSeguimientoPeriodico(datos);
                }

                @Override
                protected void done() {
                    PrescripcionSeguimientoDto resultado = null;
                    Throwable fallo = null;
                    try {
                        resultado = get();
                    } catch (ExecutionException ex) {
                        fallo = ex.getCause();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        fallo = ex;
                    } catch (CancellationException ex) {
                        fallo = ex;
                    } finally {
                        sesionesOcupadas.remove(contexto.sesion());
                    }
                    aplicarResultado(contexto, resultado, fallo);
                }
            }.execute();
        } catch (RuntimeException ex) {
            sesionesOcupadas.remove(contexto.sesion());
            if (vigente(contexto)) {
                mostrarMensaje(RESULTADO_INCIERTO, TipoMensaje.RESULTADO_INCIERTO);
                actualizarControles();
            }
        }
    }

    private void aplicarResultado(Contexto contexto, PrescripcionSeguimientoDto resultado, Throwable fallo) {
        if (sesionActual.get().orElse(null) != contexto.sesion()) {
            return;
        }
        if (fallo instanceof SecurityException) {
            if (vigente(activo)) {
                desactivar();
            }
            accesoTerminado.accept(contexto.sesion(), false);
            return;
        }
        if (!vigente(contexto)) {
            if (vigente(activo)) {
                limpiarMensaje();
                actualizarControles();
            }
            return;
        }
        if (fallo instanceof IllegalArgumentException) {
            mostrarMensaje("La prescripción fue rechazada. Revise los datos introducidos.", TipoMensaje.VALIDACION);
        } else if (fallo != null || resultado == null
                || resultado.idPrescripcion() == null || resultado.idPrescripcion().isBlank()) {
            mostrarMensaje(RESULTADO_INCIERTO, TipoMensaje.RESULTADO_INCIERTO);
        } else {
            vista.limpiarFormulario();
            mostrarMensaje("Prescripción registrada. Identificador: " + resultado.idPrescripcion(),
                    TipoMensaje.CONFIRMACION);
        }
        actualizarControles();
    }

    private boolean vigente(Contexto contexto) {
        return contexto != null && contexto == activo && sesionActual.get().orElse(null) == contexto.sesion();
    }

    private void actualizarControles() {
        boolean acceso = vigente(activo);
        vista.actualizarControles(acceso, acceso && sesionesOcupadas.contains(activo.sesion()));
    }

    private void mostrarMensaje(String texto, TipoMensaje tipo) {
        estado.mostrarMensaje(texto, tipo);
        estado.mensaje().ifPresent(mensaje -> vista.mostrarMensaje(mensaje.texto(), mensaje.tipo()));
    }

    private void limpiarMensaje() {
        estado.limpiar();
        vista.limpiarMensaje();
    }

    private static String exigirTexto(String entrada, String mensaje) {
        if (entrada == null || entrada.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return entrada.strip();
    }

    private static LocalDate convertirFecha(String entrada) {
        String mensaje = "Introduzca una fecha inicial válida con formato AAAA-MM-DD.";
        String fecha = exigirTexto(entrada, mensaje);
        if (!fecha.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new IllegalArgumentException(mensaje);
        }
        try {
            return LocalDate.parse(fecha);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(mensaje, ex);
        }
    }

    private static int enteroPositivo(String entrada, String campo) {
        String mensaje = campo + " debe ser un entero positivo entre 1 y " + Integer.MAX_VALUE + ".";
        int valor;
        try {
            valor = Integer.parseInt(exigirTexto(entrada, mensaje));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(mensaje, ex);
        }
        if (valor <= 0) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor;
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU07 debe ejecutarse en el EDT.");
        }
    }

    private record Contexto(SesionUsuario sesion, GestionSeguimientoPeriodico contrato) {
    }
}
