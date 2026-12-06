package es.uclm.esi.iso2.cliente.controlador;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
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

import es.uclm.esi.iso2.cliente.modelo.EstadoRealizacionPruebas;
import es.uclm.esi.iso2.cliente.modelo.EstadoRealizacionPruebas.Fase;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaRealizacionPruebas;
import es.uclm.esi.iso2.contratos.CitaRealizacionDto;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.contratos.RegistroRealizacionDto;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina la presentación de CU10 y limita el acceso a Swing al EDT. */
public final class ControladorRealizacionPruebas {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private final VistaRealizacionPruebas vista;
    private final EstadoRealizacionPruebas estado = new EstadoRealizacionPruebas();
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<GestionRealizacionPruebas>> realizacionDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final Clock reloj;
    private final Consumer<SwingWorker<?, ?>> lanzarTrabajo;
    private final Map<SesionUsuario, Trabajo> registrosPendientes = new IdentityHashMap<>();

    private Contexto activo;
    private Trabajo trabajoVisible;
    private Confirmacion confirmacionPendiente;
    private boolean iniciado;

    public ControladorRealizacionPruebas(VistaRealizacionPruebas vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionRealizacionPruebas>> realizacionDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, Clock reloj) {
        this(vista, sesionActual, realizacionDe, accesoTerminado, reloj, SwingWorker::execute);
    }

    public ControladorRealizacionPruebas(VistaRealizacionPruebas vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<GestionRealizacionPruebas>> realizacionDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, Clock reloj,
            Consumer<SwingWorker<?, ?>> lanzarTrabajo) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.realizacionDe = Objects.requireNonNull(realizacionDe);
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado);
        this.reloj = Objects.requireNonNull(reloj);
        this.lanzarTrabajo = Objects.requireNonNull(lanzarTrabajo);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alConsultar(this::consultar);
        vista.alCambiarFecha(this::cambiarFecha);
        vista.alSeleccionar(this::seleccionar);
        vista.alRegistrar(this::registrar);
        vista.renderizar(estado);
    }

    public void activar() {
        iniciar();
        desactivar();
        activo = sesionActual.get().filter(sesion -> sesion.rol() == Rol.MEDICO)
                .flatMap(sesion -> realizacionDe.apply(sesion).map(contrato -> new Contexto(sesion, contrato)))
                .orElse(null);
        if (!vigente(activo)) {
            mostrar(Fase.INACTIVA, "Se requiere una sesión médica con acceso al registro de realizaciones.");
            return;
        }
        estado.iniciar(LocalDate.ofInstant(reloj.instant(), MADRID));
        if (registrosPendientes.containsKey(activo.sesion())) {
            mostrar(Fase.ESPERANDO_REGISTRO, "Esperando a que termine el registro en curso…");
        } else {
            vista.renderizar(estado);
        }
    }

    public void desactivar() {
        exigirEdt();
        activo = null;
        trabajoVisible = null;
        confirmacionPendiente = null;
        estado.limpiar();
        vista.limpiarIncidencias();
        vista.renderizar(estado);
        vista.cerrarConfirmacion();
    }

    private void cambiarFecha() {
        if (vigente(activo) && !estado.fechaEntrada().equals(vista.leerFecha())) {
            confirmacionPendiente = null;
            trabajoVisible = null;
            estado.cambiarFecha(vista.leerFecha());
            vista.limpiarIncidencias();
            vista.cerrarConfirmacion();
            if (registrosPendientes.containsKey(activo.sesion())) {
                mostrar(Fase.ESPERANDO_REGISTRO, "Esperando a que termine el registro en curso…");
            } else {
                vista.renderizar(estado);
            }
        }
    }

    private void seleccionar(int filaModelo) {
        if (vigente(activo) && (estado.permiteSeleccionar() || confirmacionPendiente != null)
                && estado.seleccionar(filaModelo)) {
            confirmacionPendiente = null;
            vista.limpiarIncidencias();
            mostrar(Fase.DISPONIBLE, "");
            vista.cerrarConfirmacion();
        }
    }

    private void consultar() {
        if (!vigente(activo) || !estado.permiteConsultar() || registrosPendientes.containsKey(activo.sesion())) {
            return;
        }
        LocalDate fecha;
        try {
            String entrada = vista.leerFecha();
            if (!entrada.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
                mostrar(Fase.ERROR_CONSULTA, "Introduzca una fecha válida con formato AAAA-MM-DD.");
                return;
            }
            fecha = LocalDate.parse(entrada);
        } catch (DateTimeParseException fallo) {
            mostrar(Fase.ERROR_CONSULTA, "Introduzca una fecha válida con formato AAAA-MM-DD.");
            return;
        }
        cargarCitas(activo, fecha, false);
    }

    private void cargarCitas(Contexto contexto, LocalDate fecha, boolean trasRegistro) {
        var trabajo = new Trabajo(contexto, fecha);
        trabajoVisible = trabajo;
        estado.invalidarListado();
        vista.limpiarIncidencias();
        mostrar(trasRegistro ? Fase.REFRESCANDO : Fase.CONSULTANDO,
                trasRegistro ? "Actualizando el listado…" : "Consultando citas…");
        ejecutar(() -> copiarCitas(contexto.contrato().consultarCitas(fecha), fecha),
                (citas, fallo) -> terminarConsulta(trabajo, citas, fallo, trasRegistro));
    }

    private static List<CitaRealizacionDto> copiarCitas(List<CitaRealizacionDto> citas, LocalDate fecha) {
        List<CitaRealizacionDto> copia = List.copyOf(citas);
        for (CitaRealizacionDto cita : copia) {
            if (cita.idCita() == null || cita.idCita().isBlank() || cita.idHueco() == null
                    || cita.idHueco().isBlank() || cita.fechaProgramada() == null
                    || !fecha.equals(cita.fechaProgramada().toLocalDate()) || cita.estado() == null
                    || cita.dniPaciente() == null || cita.dniPaciente().isBlank()
                    || cita.codigoTipoPrueba() == null || cita.codigoTipoPrueba().isBlank()) {
                throw new IllegalStateException("Instantánea de cita inválida para la consulta.");
            }
        }
        return copia;
    }

    private void terminarConsulta(Trabajo trabajo, List<CitaRealizacionDto> citas, Throwable fallo,
            boolean trasRegistro) {
        if (!vigente(trabajo)) {
            return;
        }
        trabajoVisible = null;
        if (fallo instanceof SecurityException) {
            SesionUsuario sesion = trabajo.contexto().sesion();
            boolean confirmada = trasRegistro || estado.confirmacion() != null;
            desactivar();
            accesoTerminado.accept(sesion, confirmada);
        } else if (fallo != null) {
            mostrar(Fase.ERROR_CONSULTA, trasRegistro
                    ? "No se pudo actualizar el listado. Pulse Consultar para intentarlo de nuevo."
                    : "No se pudieron consultar las citas. Inténtelo de nuevo.");
        } else {
            estado.instalarCitas(trabajo.fecha(), citas);
            vista.renderizar(estado);
        }
    }

    private void registrar() {
        Contexto contexto = activo;
        if (!vigente(contexto) || !estado.permiteRegistrar() || confirmacionPendiente != null
                || registrosPendientes.containsKey(contexto.sesion())) {
            return;
        }
        CitaRealizacionDto cita = estado.seleccion();
        var confirmacion = new Confirmacion(contexto, estado.fechaConsultada(), cita);
        var datos = new DatosRealizacionPruebaDto(cita.idCita(), cita.idHueco(),
                cita.fechaProgramada(), vista.leerIncidencias());
        confirmacionPendiente = confirmacion;
        mostrar(Fase.CONFIRMANDO, "");
        boolean aceptada;
        try {
            aceptada = vista.confirmarRegistro(cita);
        } catch (RuntimeException fallo) {
            if (vigente(confirmacion)) {
                confirmacionPendiente = null;
                mostrar(Fase.DISPONIBLE, "No se pudo mostrar la confirmación. Inténtelo de nuevo.");
            }
            return;
        }
        if (!vigente(confirmacion)) {
            return;
        }
        confirmacionPendiente = null;
        if (!aceptada) {
            mostrar(Fase.DISPONIBLE, "");
            return;
        }

        var trabajo = new Trabajo(contexto, confirmacion.fechaConsultada());
        trabajoVisible = trabajo;
        registrosPendientes.put(contexto.sesion(), trabajo);
        estado.confirmar(null);
        mostrar(Fase.REGISTRANDO, "Registrando realización…");
        ejecutar(() -> contexto.contrato().registrarRealizacion(datos),
                (resultado, fallo) -> terminarRegistro(trabajo, resultado, fallo));
    }

    private void terminarRegistro(Trabajo trabajo, RegistroRealizacionDto resultado, Throwable fallo) {
        Contexto contexto = trabajo.contexto();
        boolean liberado = registrosPendientes.remove(contexto.sesion(), trabajo);
        if (!vigente(trabajo)) {
            if (liberado && vigente(activo) && activo.sesion() == contexto.sesion() && trabajoVisible == null) {
                mostrar(Fase.INICIAL, "Consulte las citas para actualizar el listado.");
            }
            return;
        }
        trabajoVisible = null;
        if (fallo == null && resultado != null && resultado.idPrueba() != null
                && !resultado.idPrueba().isBlank() && resultado.fechaRealizacion() != null) {
            estado.confirmar(resultado);
            cargarCitas(contexto, trabajo.fecha(), true);
            return;
        }

        estado.invalidarListado();
        vista.limpiarIncidencias();
        if (fallo instanceof TrabajoNoIniciado) {
            mostrar(Fase.ERROR_CONSULTA, "No se pudo iniciar el registro. Consulte el listado de nuevo.");
        } else if (fallo instanceof SecurityException) {
            mostrar(Fase.RECHAZADA, "No se pudo acceder a la cita. Consulte el listado de nuevo.");
        } else if (fallo instanceof IllegalArgumentException) {
            mostrar(Fase.RECHAZADA, "El servidor rechazó los datos de la selección. Consulte el listado de nuevo.");
        } else if (fallo instanceof IllegalStateException) {
            mostrar(Fase.RECHAZADA, "El servidor rechazó el registro. Consulte el listado de nuevo.");
        } else {
            mostrar(Fase.INCIERTA, "No se pudo confirmar el resultado del registro. Consulte el listado de nuevo.");
        }
    }

    private boolean vigente(Contexto contexto) {
        return contexto != null && contexto == activo && sesionActual.get().orElse(null) == contexto.sesion();
    }

    private boolean vigente(Trabajo trabajo) {
        return trabajoVisible == trabajo && vigente(trabajo.contexto());
    }

    private boolean vigente(Confirmacion confirmacion) {
        return confirmacionPendiente == confirmacion && vigente(confirmacion.contexto())
                && confirmacion.fechaConsultada().equals(estado.fechaConsultada())
                && estado.seleccion() == confirmacion.seleccion();
    }

    private void mostrar(Fase fase, String mensaje) {
        estado.mostrar(fase, mensaje);
        vista.renderizar(estado);
    }

    private <T> void ejecutar(Supplier<T> llamada, BiConsumer<T, Throwable> terminado) {
        try {
            lanzarTrabajo.accept(new SwingWorker<T, Void>() {
                @Override
                protected T doInBackground() {
                    return llamada.get();
                }

                @Override
                protected void done() {
                    T resultado = null;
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
                    }
                    terminado.accept(resultado, fallo);
                }
            });
        } catch (RuntimeException fallo) {
            terminado.accept(null, new TrabajoNoIniciado());
        }
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU10 debe ejecutarse en el EDT.");
        }
    }

    private record Contexto(SesionUsuario sesion, GestionRealizacionPruebas contrato) { }
    private record Trabajo(Contexto contexto, LocalDate fecha) { }
    private record Confirmacion(Contexto contexto, LocalDate fechaConsultada, CitaRealizacionDto seleccion) { }
    private static final class TrabajoNoIniciado extends RuntimeException { }
}
