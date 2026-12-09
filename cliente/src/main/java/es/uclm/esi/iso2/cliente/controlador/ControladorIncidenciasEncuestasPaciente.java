package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.cliente.modelo.EstadoIncidenciasEncuestasPaciente.Fase;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.Rol;

/**
 * Controlador del CU04.
 *
 * Coordina la comunicación de incidencias y el envío
 * de encuestas de satisfacción del paciente autenticado.
 *
 * Las operaciones del servidor se ejecutan fuera del EDT
 * mediante SwingWorker.
 */
public final class ControladorIncidenciasEncuestasPaciente {

    private final VistaIncidenciasEncuestasPaciente vista;

    private final EstadoIncidenciasEncuestasPaciente estado =
            new EstadoIncidenciasEncuestasPaciente();

    private final Supplier<Optional<SesionUsuario>> sesionActual;

    private final Function<SesionUsuario,
            Optional<IncidenciasEncuestasPaciente>>
            incidenciasEncuestasDe;

    private final BiConsumer<SesionUsuario, Boolean>
            accesoTerminado;

    private final Runnable volverAlAreaPaciente;

    private final Consumer<SwingWorker<?, ?>> ejecutarTrabajo;

    private Activacion activacion;

    private Activacion operacionPendiente;

    private boolean iniciado;

    /**
     * Constructor utilizado por la aplicación.
     */
    public ControladorIncidenciasEncuestasPaciente(
            VistaIncidenciasEncuestasPaciente vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario,
                    Optional<IncidenciasEncuestasPaciente>>
                    incidenciasEncuestasDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado,
            Runnable volverAlAreaPaciente) {

        this(
                vista,
                sesionActual,
                incidenciasEncuestasDe,
                accesoTerminado,
                volverAlAreaPaciente,
                SwingWorker::execute);
    }

    /**
     * Constructor con ejecución inyectable para facilitar
     * las pruebas controladas de las operaciones asíncronas.
     */
    public ControladorIncidenciasEncuestasPaciente(
            VistaIncidenciasEncuestasPaciente vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario,
                    Optional<IncidenciasEncuestasPaciente>>
                    incidenciasEncuestasDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado,
            Runnable volverAlAreaPaciente,
            Consumer<SwingWorker<?, ?>> ejecutarTrabajo) {

        this.vista = Objects.requireNonNull(vista);

        this.sesionActual =
                Objects.requireNonNull(sesionActual);

        this.incidenciasEncuestasDe =
                Objects.requireNonNull(incidenciasEncuestasDe);

        this.accesoTerminado =
                Objects.requireNonNull(accesoTerminado);

        this.volverAlAreaPaciente =
                Objects.requireNonNull(volverAlAreaPaciente);

        this.ejecutarTrabajo =
                Objects.requireNonNull(ejecutarTrabajo);
    }

    /**
     * Registra las acciones de la vista una única vez.
     */
    public void iniciar() {

        exigirEdt();

        if (iniciado) {
            return;
        }

        iniciado = true;

        vista.alRegistrarIncidencia(
                this::registrarIncidencia);

        vista.alRegistrarEncuesta(
                this::registrarEncuesta);

        vista.alActualizar(this::actualizar);

        vista.alVolver(this::volver);

        renderizar();
    }

    /**
     * Activa el CU04 para el paciente autenticado.
     */
    public void activar() {

        exigirEdt();

        desactivar();

        sesionActual.get()
                .filter(sesion ->
                        sesion.rol() == Rol.PACIENTE)
                .ifPresent(sesion ->
                        incidenciasEncuestasDe.apply(sesion)
                                .ifPresent(contrato ->
                                        activacion =
                                                new Activacion(
                                                        sesion,
                                                        contrato)));

        if (activacion == null) {

            vista.mostrarEstado(
                    "No dispone de acceso a incidencias y encuestas.",
                    true);

            return;
        }

        if (mismaSesion(operacionPendiente)) {
            renderizar();
            vista.mostrarEstado(
                    "Esperando a que finalice la operación anterior...",
                    false);
            return;
        }

        actualizar();
    }

    /**
     * Invalida la activación y elimina los datos
     * correspondientes al paciente anterior.
     */
    public void desactivar() {

        exigirEdt();

        activacion = null;

        estado.limpiar();

        vista.limpiar();
    }

    /**
     * Consulta las incidencias y encuestas del paciente.
     */
    private void actualizar() {

        exigirEdt();

        if (!puedeOperar()) {
            return;
        }

        Activacion contexto = activacion;

        ejecutar(
                contexto,
                Fase.CARGANDO,
                "Cargando incidencias y encuestas...",
                () -> new Listado(
                        contexto.contrato.consultarIncidencias(),
                        contexto.contrato.consultarEncuestas()),
                listado -> {

                    estado.establecerIncidencias(
                            listado.incidencias());

                    estado.establecerEncuestas(
                            listado.encuestas());

                    contexto.listadosActualizados = true;

                    estado.cambiarFase(Fase.LISTO);

                    renderizar();

                    if (listado.incidencias().isEmpty()
                            && listado.encuestas().isEmpty()) {

                        vista.mostrarEstado(
                                "No tiene incidencias ni encuestas registradas.",
                                false);

                    } else {

                        vista.mostrarEstado(
                                "Información actualizada correctamente.",
                                false);
                    }
                });
    }

    /**
     * Valida la descripción y solicita al servidor
     * el registro de una incidencia.
     */
    private void registrarIncidencia() {

        exigirEdt();

        if (!puedeOperar()) {
            return;
        }

        if (!activacion.listadosActualizados) {
            return;
        }

        String descripcion = vista.descripcionIntroducida();

        if (descripcion == null || descripcion.isBlank()) {

            mostrarError(
                    "Introduzca una descripción de la incidencia.");

            return;
        }

        Activacion contexto = activacion;

        ejecutar(
                contexto,
                Fase.REGISTRANDO_INCIDENCIA,
                "Registrando incidencia...",
                () -> Objects.requireNonNull(
                        contexto.contrato.registrarIncidencia(
                                descripcion)),
                incidencia -> {

                    estado.agregarIncidencia(incidencia);

                    estado.cambiarFase(Fase.LISTO);

                    vista.limpiarFormularioIncidencia();

                    renderizar();

                    vista.mostrarEstado(
                            "Incidencia registrada correctamente. Código: "
                                    + incidencia.idIncidencia(),
                            false);
                });
    }

    /**
     * Valida la puntuación y solicita al servidor
     * el registro de una encuesta.
     */
    private void registrarEncuesta() {

        exigirEdt();

        if (!puedeOperar()) {
            return;
        }

        if (!activacion.listadosActualizados) {
            return;
        }

        int puntuacion = vista.puntuacionIntroducida();

        String comentario = vista.comentarioIntroducido();

        if (puntuacion < 1 || puntuacion > 5) {

            mostrarError(
                    "Seleccione una puntuación entre 1 y 5.");

            return;
        }

        if (comentario == null) {
            comentario = "";
        }

        String comentarioEnviado = comentario;

        Activacion contexto = activacion;

        ejecutar(
                contexto,
                Fase.REGISTRANDO_ENCUESTA,
                "Enviando encuesta...",
                () -> Objects.requireNonNull(
                        contexto.contrato.registrarEncuesta(
                                puntuacion,
                                comentarioEnviado)),
                encuesta -> {

                    estado.agregarEncuesta(encuesta);

                    estado.cambiarFase(Fase.LISTO);

                    vista.limpiarFormularioEncuesta();

                    renderizar();

                    vista.mostrarEstado(
                            "Encuesta enviada correctamente. Código: "
                                    + encuesta.idEncuesta(),
                            false);
                });
    }

    /**
     * Ejecuta una operación del contrato fuera del EDT.
     *
     * La presentación del resultado se realiza en done(),
     * únicamente cuando la activación continúa vigente.
     */
    private <T> void ejecutar(
            Activacion contexto,
            Fase fase,
            String mensaje,
            Supplier<T> operacion,
            Consumer<T> aplicarResultado) {

        if (!sesionVigente(contexto) || contexto.ocupado) {
            return;
        }

        contexto.ocupado = true;

        operacionPendiente = contexto;

        estado.cambiarFase(fase);

        renderizar();

        vista.mostrarEstado(mensaje, false);

        var trabajador = new SwingWorker<T, Void>() {

            @Override
            protected T doInBackground() {
                return operacion.get();
            }

            @Override
            protected void done() {

                completar(
                        contexto,
                        fase,
                        this,
                        aplicarResultado);
            }
        };

        try {

            ejecutarTrabajo.accept(trabajador);

        } catch (RuntimeException fallo) {

            liberarOperacion(contexto);

            if (sesionVigente(contexto)) {
                gestionarFallo(contexto, fase, fallo);
            }
        }
    }

    /**
     * Procesa el resultado de una operación asíncrona.
     */
    private <T> void completar(
            Activacion contexto,
            Fase fase,
            SwingWorker<T, Void> trabajador,
            Consumer<T> aplicarResultado) {

        exigirEdt();

        liberarOperacion(contexto);

        T resultado;

        try {

            resultado = trabajador.get();

        } catch (ExecutionException fallo) {

            gestionarFallo(
                    contexto,
                    fase,
                    fallo.getCause());

            return;

        } catch (InterruptedException fallo) {

            Thread.currentThread().interrupt();

            gestionarFallo(contexto, fase, fallo);

            return;

        } catch (RuntimeException fallo) {

            gestionarFallo(contexto, fase, fallo);

            return;
        }

        if (!sesionVigente(contexto)) {
            reanudarConsulta(contexto);
            return;
        }

        try {

            aplicarResultado.accept(resultado);

        } catch (RuntimeException fallo) {

            gestionarFallo(contexto, fase, fallo);
        }
    }

    /**
     * Gestiona los errores de autorización, validación
     * y ejecución de las operaciones.
     */
    private void gestionarFallo(
            Activacion contexto,
            Fase fase,
            Throwable fallo) {

        /*
         * Una denegación de autorización continúa siendo
         * relevante si pertenece a la misma sesión,
         * aunque el paciente haya abandonado la pantalla.
         */
        if (fallo instanceof SecurityException) {

            if (mismaSesion(contexto)) {

                desactivar();

                accesoTerminado.accept(
                        contexto.sesion,
                        false);
            }

            return;
        }

        if (!sesionVigente(contexto)) {
            reanudarConsulta(contexto);
            return;
        }

        if (fallo instanceof IllegalArgumentException
                && (fase == Fase.REGISTRANDO_INCIDENCIA
                        || fase == Fase.REGISTRANDO_ENCUESTA)) {

            mostrarError(
                    "Los datos introducidos no son válidos. Revise el formulario.");

            return;
        }

        contexto.listadosActualizados = false;

        String mensaje = switch (fase) {

            case CARGANDO ->
                    "No se pudo actualizar la información. Pulse Actualizar.";

            case REGISTRANDO_INCIDENCIA ->
                    "No se pudo confirmar el registro de la incidencia. "
                            + "Actualice el listado antes de volver a intentarlo.";

            case REGISTRANDO_ENCUESTA ->
                    "No se pudo confirmar el envío de la encuesta. "
                            + "Actualice el listado antes de volver a intentarlo.";

            default ->
                    "No se pudo completar la operación.";
        };

        mostrarError(mensaje);
    }

    /**
     * Actualiza la presentación a partir del modelo.
     */
    private void renderizar() {

        vista.presentarIncidencias(
                estado.incidencias());

        vista.presentarEncuestas(
                estado.encuestas());

        boolean disponible = puedeOperar();

        vista.habilitarControles(
                disponible,
                disponible && activacion.listadosActualizados);
    }

    private void mostrarError(String mensaje) {

        estado.cambiarFase(Fase.ERROR);

        renderizar();

        vista.mostrarEstado(mensaje, true);
    }

    /**
     * Abandona el CU04 y vuelve al área del paciente.
     */
    private void volver() {

        exigirEdt();

        desactivar();

        volverAlAreaPaciente.run();
    }

    /**
     * Comprueba que no existe otra operación pendiente
     * para la activación actual.
     */
    private boolean puedeOperar() {

        return sesionVigente(activacion)
                && !activacion.ocupado
                && !mismaSesion(operacionPendiente);
    }

    /**
     * Comprueba la identidad de la sesión.
     *
     * Se compara la instancia y no únicamente el rol,
     * evitando confundir dos sesiones de pacientes.
     */
    private void liberarOperacion(Activacion contexto) {

        contexto.ocupado = false;

        if (operacionPendiente == contexto) {
            operacionPendiente = null;
        }
    }

    private void reanudarConsulta(Activacion contexto) {

        if (mismaSesion(contexto)
                && activacion != null
                && activacion != contexto
                && puedeOperar()) {

            actualizar();
        }
    }

    private boolean mismaSesion(Activacion contexto) {

        return contexto != null
                && sesionActual.get().orElse(null)
                        == contexto.sesion;
    }

    /**
     * Comprueba que la respuesta pertenece a la
     * activación y sesión actuales.
     */
    private boolean sesionVigente(Activacion contexto) {

        return contexto != null
                && activacion == contexto
                && mismaSesion(contexto);
    }

    /**
     * Garantiza que el ciclo de vida de la interfaz
     * se ejecuta en el hilo de eventos de Swing.
     */
    private static void exigirEdt() {

        if (!SwingUtilities.isEventDispatchThread()) {

            throw new IllegalStateException(
                    "El ciclo de vida de CU04 debe ejecutarse en el EDT.");
        }
    }

    /**
     * Resultado conjunto de la consulta de incidencias
     * y encuestas.
     */
    private record Listado(
            List<IncidenciaDto> incidencias,
            List<EncuestaSatisfaccionDto> encuestas) {

        private Listado {

            incidencias = List.copyOf(incidencias);

            encuestas = List.copyOf(encuestas);
        }
    }

    /**
     * Contexto asociado a una activación del CU04.
     */
    private static final class Activacion {

        private final SesionUsuario sesion;

        private final IncidenciasEncuestasPaciente contrato;

        private boolean ocupado;

        private boolean listadosActualizados;

        private Activacion(
                SesionUsuario sesion,
                IncidenciasEncuestasPaciente contrato) {

            this.sesion = Objects.requireNonNull(sesion);

            this.contrato = Objects.requireNonNull(contrato);
        }
    }
}