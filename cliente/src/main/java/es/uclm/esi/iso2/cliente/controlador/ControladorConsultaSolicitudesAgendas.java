
package es.uclm.esi.iso2.cliente.controlador;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.Rol;

/**
 * Controlador del caso de uso CU08.
 *
 * Coordina la consulta del estado de las solicitudes y de los
 * huecos disponibles de la agenda mediante el contrato compartido.
 *
 * Las consultas se ejecutan fuera del EDT y los resultados
 * se muestran únicamente si el contexto de sesión sigue vigente.
 */
public final class ControladorConsultaSolicitudesAgendas {

    private static final String ERROR_FECHA =
            "Introduzca una fecha válida con formato AAAA-MM-DD.";

    private static final String ERROR_SOLICITUDES =
            "No se han podido consultar las solicitudes. "
            + "Compruebe su acceso o inténtelo de nuevo.";

    private static final String ERROR_AGENDA =
            "No se ha podido consultar la agenda. "
            + "Compruebe su acceso o inténtelo de nuevo.";

    private final VistaConsultaSolicitudesAgendas vista;

    private final EstadoConsultaSolicitudesAgendas estado =
            new EstadoConsultaSolicitudesAgendas();

    private final Supplier<Optional<SesionUsuario>> sesionActual;

    private final Function<SesionUsuario,
            Optional<ConsultaSolicitudesAgendas>> consultaDe;

    private final Clock reloj;

    private final Consumer<SwingWorker<?, ?>> ejecutarWorker;

    private boolean iniciado;

    private long contexto;

    private SesionUsuario sesionActiva;

    private ConsultaSolicitudesAgendas contratoActivo;

    /**
     * Construye el controlador mediante inyección de dependencias.
     *
     * @param vista vista de CU08
     * @param sesionActual proveedor de la sesión autenticada
     * @param consultaDe proveedor del contrato asociado a la sesión
     * @param reloj reloj utilizado para obtener la fecha inicial
     */
    public ControladorConsultaSolicitudesAgendas(
            VistaConsultaSolicitudesAgendas vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario,
                    Optional<ConsultaSolicitudesAgendas>> consultaDe,
            Clock reloj) {

        this(vista, sesionActual, consultaDe, reloj,
                SwingWorker::execute);
    }

    /**
     * Permite inyectar el mecanismo de ejecución de las consultas.
     *
     * @param vista vista de CU08
     * @param sesionActual proveedor de la sesión autenticada
     * @param consultaDe proveedor del contrato asociado a la sesión
     * @param reloj reloj utilizado para obtener la fecha inicial
     * @param ejecutarWorker mecanismo de ejecución de las consultas
     */
    public ControladorConsultaSolicitudesAgendas(
            VistaConsultaSolicitudesAgendas vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario,
                    Optional<ConsultaSolicitudesAgendas>> consultaDe,
            Clock reloj,
            Consumer<SwingWorker<?, ?>> ejecutarWorker) {

        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.consultaDe = Objects.requireNonNull(consultaDe);
        this.reloj = Objects.requireNonNull(reloj);
        this.ejecutarWorker = Objects.requireNonNull(ejecutarWorker);
    }

    /**
     * Registra los eventos de la interfaz una única vez.
     */
    public void iniciar() {

        if (iniciado) {
            return;
        }

        iniciado = true;

        vista.alConsultarSolicitudes(this::consultarSolicitudes);
        vista.alConsultarAgenda(this::consultarAgenda);
        vista.alCambiarFecha(this::cambiarFecha);

        vista.renderizar(estado);
    }

    /**
     * Activa la pantalla para la sesión médica actual.
     */
    public void activar() {

        iniciar();

        desactivar();

        SesionUsuario sesion = sesionActual.get()
                .filter(usuario -> usuario.rol() == Rol.MEDICO)
                .orElse(null);

        if (sesion == null) {
            return;
        }

        ConsultaSolicitudesAgendas contrato =
                consultaDe.apply(sesion).orElse(null);

        if (contrato == null) {
            return;
        }

        sesionActiva = sesion;
        contratoActivo = contrato;

        estado.iniciar(LocalDate.now(reloj));

        vista.renderizar(estado);
    }

    /**
     * Desactiva la pantalla e invalida las consultas pendientes.
     *
     * Los resultados de una sesión anterior no podrán volver
     * a mostrarse después de abandonar el caso de uso.
     */
    public void desactivar() {

        contexto++;

        sesionActiva = null;
        contratoActivo = null;

        estado.limpiar();

        vista.renderizar(estado);
    }

    /**
     * Actualiza la fecha introducida en la interfaz.
     */
    private void cambiarFecha() {

        if (!estado.permiteConsultar()) {
            return;
        }

        if (!sesionVigente()) {

            long contextoActual = contexto;

            SwingUtilities.invokeLater(() -> {
                if (contextoActual == contexto
                        && estado.activo()
                        && !sesionVigente()) {
                    desactivar();
                }
            });

            return;
        }

        estado.cambiarFecha(vista.leerFecha());

        vista.renderizar(estado);
    }

    /**
     * Solicita al servidor las solicitudes del médico autenticado.
     */
    private void consultarSolicitudes() {

        if (!puedeConsultar()) {
            return;
        }

        ConsultaSolicitudesAgendas contrato = contratoActivo;

        estado.iniciarConsultaSolicitudes();

        vista.renderizar(estado);

        ejecutarConsulta(
                contrato::consultarSolicitudes,
                estado::instalarSolicitudes,
                () -> estado.errorSolicitudes(ERROR_SOLICITUDES));
    }

    /**
     * Consulta los huecos disponibles para la fecha introducida.
     */
    private void consultarAgenda() {

        if (!puedeConsultar()) {
            return;
        }

        String entrada = vista.leerFecha();

        estado.cambiarFecha(entrada);

        LocalDate fecha;

        try {

            if (!entrada.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {

                estado.errorAgenda(ERROR_FECHA);
                vista.renderizar(estado);

                return;
            }

            fecha = LocalDate.parse(entrada);

        } catch (DateTimeParseException fallo) {

            estado.errorAgenda(ERROR_FECHA);
            vista.renderizar(estado);

            return;
        }

        ConsultaSolicitudesAgendas contrato = contratoActivo;

        estado.iniciarConsultaAgenda();

        vista.renderizar(estado);

        ejecutarConsulta(
                () -> contrato.consultarAgendaDisponible(fecha),
                resultados -> estado.instalarAgenda(fecha, resultados),
                () -> estado.errorAgenda(ERROR_AGENDA));
    }

    /**
     * Comprueba si puede iniciarse una nueva consulta.
     *
     * Esta comprobación únicamente controla el contexto
     * de presentación. La autorización corresponde al servidor.
     */
    private boolean puedeConsultar() {

        if (!estado.permiteConsultar()) {
            return false;
        }

        if (!sesionVigente()) {
            desactivar();
            return false;
        }

        return true;
    }

    /**
     * Comprueba que la sesión y el contrato asociados a la
     * pantalla siguen siendo los mismos.
     */
    private boolean sesionVigente() {

        if (sesionActiva == null || contratoActivo == null) {
            return false;
        }

        SesionUsuario actual = sesionActual.get().orElse(null);

        if (actual != sesionActiva || actual.rol() != Rol.MEDICO) {
            return false;
        }

        return consultaDe.apply(actual).orElse(null) == contratoActivo;
    }

    /**
     * Ejecuta una consulta fuera del hilo gráfico.
     *
     * La actualización de la vista se realiza desde done(),
     * que se ejecuta en el EDT.
     *
     * @param operacion consulta que se ejecutará en el servidor
     * @param instalar acción que instala los resultados
     * @param informarError acción que registra un error
     * @param <T> tipo de resultado de la consulta
     */
    private <T> void ejecutarConsulta(
            Supplier<List<T>> operacion,
            Consumer<List<T>> instalar,
            Runnable informarError) {

        long contextoConsulta = ++contexto;

        SwingWorker<List<T>, Void> worker =
                new SwingWorker<List<T>, Void>() {

            @Override
            protected List<T> doInBackground() {

                return List.copyOf(operacion.get());
            }

            @Override
            protected void done() {

                if (contextoConsulta != contexto || !estado.activo()) {
                    return;
                }

                if (!sesionVigente()) {
                    desactivar();
                    return;
                }

                try {

                    instalar.accept(get());

                } catch (InterruptedException fallo) {

                    Thread.currentThread().interrupt();
                    informarError.run();

                } catch (ExecutionException fallo) {

                    informarError.run();

                } finally {

                    vista.renderizar(estado);
                }
            }
        };

        try {

            ejecutarWorker.accept(worker);

        } catch (RuntimeException fallo) {

            if (contextoConsulta == contexto && estado.activo()) {

                contexto++;

                if (!sesionVigente()) {
                    desactivar();
                    return;
                }

                informarError.run();
                vista.renderizar(estado);
            }
        }
    }
}
