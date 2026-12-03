package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.ListSelectionEvent;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionIntegraciones;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.contratos.ConfiguracionIntegracionDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.ResultadoIntegracionDto;
import es.uclm.esi.iso2.contratos.Rol;

/** Coordina CU20 y su ciclo de vida en el EDT. */
public final class ControladorGestionIntegraciones {

    private static final String ERROR_ACCESO = "Se requiere una sesión de administrador.";
    private static final String ERROR_CONSULTA =
            "No se pudieron consultar las integraciones. Inténtelo más tarde.";
    private static final String ERROR_TECNICO =
            "No se pudo completar la operación. Consulte el estado antes de volver a actuar.";
    private static final String ERROR_LISTADO_DESACTUALIZADO =
            "La operación se completó, pero no se pudo actualizar el listado. Consulte el estado antes de otra acción.";

    private final VistaGestionIntegraciones vista;
    private final GestionIntegraciones servicio;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final EstadoGestionIntegraciones estado = new EstadoGestionIntegraciones();
    private boolean iniciado;
    private boolean activa;
    private SesionUsuario sesionDeLaVista;
    private SwingWorker<?, ?> tareaEnVuelo;
    private long contexto;
    private long secuenciaOperacion;
    private long operacionActual;

    public ControladorGestionIntegraciones(
            VistaGestionIntegraciones vista,
            GestionIntegraciones servicio,
            Supplier<Optional<SesionUsuario>> sesionActual) {
        this.vista = Objects.requireNonNull(vista, "vista no puede ser nula");
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.sesionActual = Objects.requireNonNull(sesionActual, "sesionActual no puede ser nula");
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.agregarListenerConsulta(evento -> consultar());
        vista.agregarListenerRegistro(evento -> registrar());
        vista.agregarListenerActivarYVerificar(evento -> activarYVerificar());
        vista.agregarListenerDeshabilitar(evento -> deshabilitar());
        vista.agregarListenerSeleccionIntegracion(this::cambiarSeleccion);
        actualizarControles();
    }

    /** Prepara CU20 al entrar con una sesión de administrador. */
    public void activar() {
        exigirEdt();
        iniciar();

        SesionUsuario sesion = Objects.requireNonNull(
                sesionActual.get(), "El proveedor de sesión devolvió un valor nulo").orElse(null);
        if (activa && sesion != null && sesion == sesionDeLaVista) {
            return;
        }

        contexto++;
        invalidarOperacionActual();
        activa = true;
        sesionDeLaVista = sesion != null && sesion.rol() == Rol.ADMINISTRADOR ? sesion : null;
        restablecerPantalla();
        if (sesionDeLaVista == null) {
            vista.mostrarError(ERROR_ACCESO);
            return;
        }
        if (tareaEnVuelo != null) {
            estado.establecerOperacionEnCurso(true);
            vista.mostrarMensaje("Finalizando la operación anterior...");
            actualizarControles();
            return;
        }
        consultar();
    }

    /** Invalida los resultados pendientes y limpia CU20 al abandonar la pantalla. */
    public void desactivar() {
        exigirEdt();
        contexto++;
        invalidarOperacionActual();
        activa = false;
        sesionDeLaVista = null;
        estado.limpiar();
        estado.establecerOperacionEnCurso(false);
        vista.actualizarListado(List.of());
        vista.limpiarControles();
        vista.actualizarControles(estado, false);
    }

    private void consultar() {
        if (!puedeActuar()) {
            return;
        }
        Rol rolActor = sesionDeLaVista.rol();
        ejecutar(
                () -> Objects.requireNonNull(
                        servicio.consultarIntegraciones(rolActor),
                        "El contrato devolvió un listado nulo"),
                this::mostrarIntegraciones,
                this::falloConsulta,
                "Consultando integraciones...");
    }

    private void registrar() {
        if (!puedeActuar()) {
            return;
        }

        VistaGestionIntegraciones.EntradaFormulario formulario = vista.leerFormulario();
        if (formulario.idIntegracion() == null || formulario.idIntegracion().isBlank()
                || formulario.endpointUrl() == null || formulario.endpointUrl().isBlank()
                || formulario.tipoSistema() == null || formulario.estandar() == null) {
            vista.mostrarError("Complete el identificador, el tipo, el estándar y la URL del endpoint.");
            return;
        }

        Rol rolActor = sesionDeLaVista.rol();
        var configuracion = new ConfiguracionIntegracionDto(
                formulario.idIntegracion(),
                formulario.tipoSistema(),
                formulario.estandar(),
                formulario.endpointUrl());
        ejecutar(
                () -> escribirYConsultar(
                        () -> servicio.registrarIntegracion(rolActor, configuracion), rolActor),
                resultado -> completarEscritura(
                        resultado,
                        registrada -> {
                            vista.limpiarControles();
                            vista.mostrarMensaje("Integración registrada y listado actualizado.");
                        }),
                causa -> falloEscritura(
                        causa,
                        "El registro fue rechazado. Revise los datos y si el identificador ya existe."),
                "Registrando integración...");
    }

    private void activarYVerificar() {
        if (!puedeActuar()) {
            return;
        }
        IntegracionDto seleccionada = obtenerSeleccionActual();
        if (seleccionada == null) {
            actualizarControles();
            return;
        }

        Rol rolActor = sesionDeLaVista.rol();
        String idIntegracion = seleccionada.idIntegracion();
        ejecutar(
                () -> escribirYConsultar(
                        () -> servicio.activarYVerificar(rolActor, idIntegracion), rolActor),
                resultado -> completarEscritura(resultado, this::mostrarResultadoVerificacion),
                causa -> falloEscritura(
                        causa, "La verificación fue rechazada. Compruebe la integración seleccionada."),
                "Verificando conexión...");
    }

    private void deshabilitar() {
        if (!puedeActuar()) {
            return;
        }
        IntegracionDto seleccionada = obtenerSeleccionActual();
        if (seleccionada == null) {
            actualizarControles();
            return;
        }

        Rol rolActor = sesionDeLaVista.rol();
        String idIntegracion = seleccionada.idIntegracion();
        ejecutar(
                () -> escribirYConsultar(
                        () -> servicio.deshabilitarIntegracion(rolActor, idIntegracion), rolActor),
                resultado -> completarEscritura(resultado, this::mostrarResultadoDeshabilitacion),
                causa -> falloEscritura(
                        causa, "La deshabilitación fue rechazada. Compruebe la integración seleccionada."),
                "Deshabilitando integración...");
    }

    private <T> void ejecutar(
            Supplier<T> llamada,
            Consumer<T> alCompletar,
            Consumer<Throwable> alFallar,
            String mensajeEnCurso) {
        if (estado.operacionEnCurso() || tareaEnVuelo != null) {
            return;
        }

        long contextoSolicitud = contexto;
        long idOperacion = ++secuenciaOperacion;
        operacionActual = idOperacion;
        estado.establecerOperacionEnCurso(true);
        vista.mostrarMensaje(mensajeEnCurso);
        actualizarControles();

        SwingWorker<T, Void> tarea = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return llamada.get();
            }

            @Override
            protected void done() {
                if (tareaEnVuelo != this) {
                    return;
                }
                try {
                    if (esOperacionVigente(contextoSolicitud, idOperacion)) {
                        if (!tieneAcceso()) {
                            perderAcceso(ERROR_ACCESO);
                            return;
                        }
                        alCompletar.accept(get());
                    }
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    alFallar.accept(excepcion);
                } catch (ExecutionException excepcion) {
                    Throwable causa = excepcion.getCause() == null ? excepcion : excepcion.getCause();
                    alFallar.accept(causa);
                } finally {
                    if (tareaEnVuelo == this) {
                        tareaEnVuelo = null;
                        estado.establecerOperacionEnCurso(false);
                        if (esOperacionVigente(contextoSolicitud, idOperacion)) {
                            actualizarControles();
                        } else if (activa && tieneAcceso()) {
                            consultar();
                        } else {
                            actualizarControles();
                        }
                    }
                }
            }
        };
        tareaEnVuelo = tarea;
        tarea.execute();
    }

    private <T> ResultadoEscritura<T> escribirYConsultar(Supplier<T> escritura, Rol rolActor) {
        T resultado = escritura.get();
        try {
            List<IntegracionDto> integraciones = Objects.requireNonNull(
                    servicio.consultarIntegraciones(rolActor),
                    "El contrato devolvió un listado nulo");
            return new ResultadoEscritura<>(resultado, integraciones, null);
        } catch (RuntimeException excepcion) {
            return new ResultadoEscritura<>(resultado, List.of(), excepcion);
        }
    }

    private <T> void completarEscritura(
            ResultadoEscritura<T> resultado,
            Consumer<T> alCompletar) {
        if (resultado.falloConsulta() != null) {
            if (resultado.falloConsulta() instanceof SecurityException) {
                perderAcceso(
                        "La operación se completó, pero se perdió la autorización para actualizar el listado. "
                                + "Recupere el acceso y consulte el estado antes de otra acción.");
            } else {
                limpiarListado();
                vista.mostrarError(ERROR_LISTADO_DESACTUALIZADO);
            }
            return;
        }

        mostrarIntegraciones(resultado.integraciones());
        alCompletar.accept(resultado.resultado());
    }

    private void mostrarIntegraciones(List<IntegracionDto> integraciones) {
        estado.actualizarIntegraciones(integraciones);
        vista.actualizarListado(estado.integraciones());
        vista.mostrarMensaje(integraciones.isEmpty()
                ? "No hay integraciones registradas."
                : "Listado de integraciones actualizado.");
        actualizarControles();
    }

    private void falloConsulta(Throwable causa) {
        limpiarListado();
        if (causa instanceof SecurityException) {
            perderAcceso(ERROR_ACCESO);
        } else if (causa instanceof IllegalArgumentException) {
            vista.mostrarError("La consulta fue rechazada por el servidor.");
        } else {
            vista.mostrarError(ERROR_CONSULTA);
        }
    }

    private void falloEscritura(Throwable causa, String rechazo) {
        if (causa instanceof SecurityException) {
            perderAcceso(ERROR_ACCESO);
        } else if (causa instanceof IllegalArgumentException) {
            vista.mostrarError(rechazo);
        } else {
            vista.mostrarError(ERROR_TECNICO);
        }
    }

    private void mostrarResultadoVerificacion(ResultadoIntegracionDto resultado) {
        if (resultado == null) {
            vista.mostrarError(
                    "La verificación terminó y el listado se actualizó, pero no se recibió un resultado válido.");
        } else if (resultado.exito()) {
            vista.mostrarMensaje("Conexión verificada y activada.");
        } else {
            vista.mostrarError("No se pudo verificar la conexión. El listado refleja el estado actualizado.");
        }
    }

    private void mostrarResultadoDeshabilitacion(EstadoIntegracionDto resultado) {
        if (resultado == EstadoIntegracionDto.DESHABILITADA) {
            vista.mostrarMensaje("Integración deshabilitada y listado actualizado.");
        } else {
            vista.mostrarError(
                    "La operación terminó y el listado se actualizó, pero no se recibió el estado esperado.");
        }
    }

    private IntegracionDto obtenerSeleccionActual() {
        IntegracionDto seleccionada = vista.obtenerIntegracionSeleccionada();
        if (seleccionada == null) {
            estado.limpiarSeleccion();
            return null;
        }
        estado.seleccionar(seleccionada);
        return estado.integracionSeleccionada();
    }

    private void cambiarSeleccion(ListSelectionEvent evento) {
        if (evento.getValueIsAdjusting() || estado.operacionEnCurso() || !activa) {
            return;
        }
        if (!tieneAcceso()) {
            perderAcceso(ERROR_ACCESO);
            return;
        }

        IntegracionDto seleccionada = vista.obtenerIntegracionSeleccionada();
        if (seleccionada == null) {
            estado.limpiarSeleccion();
        } else {
            estado.seleccionar(seleccionada);
        }
        actualizarControles();
    }

    private boolean puedeActuar() {
        if (!activa) {
            return false;
        }
        if (!tieneAcceso()) {
            perderAcceso(ERROR_ACCESO);
            return false;
        }
        return !estado.operacionEnCurso() && tareaEnVuelo == null;
    }

    private boolean tieneAcceso() {
        if (!activa || sesionDeLaVista == null || sesionDeLaVista.rol() != Rol.ADMINISTRADOR) {
            return false;
        }
        return Objects.requireNonNull(
                sesionActual.get(), "El proveedor de sesión devolvió un valor nulo")
                .orElse(null) == sesionDeLaVista;
    }

    private boolean esOperacionVigente(long contextoSolicitud, long idOperacion) {
        return activa && contextoSolicitud == contexto && idOperacion == operacionActual;
    }

    private void restablecerPantalla() {
        estado.limpiar();
        estado.establecerOperacionEnCurso(false);
        vista.actualizarListado(List.of());
        vista.limpiarControles();
        actualizarControles();
    }

    private void limpiarListado() {
        estado.limpiar();
        vista.actualizarListado(List.of());
        actualizarControles();
    }

    private void perderAcceso(String mensaje) {
        desactivar();
        vista.mostrarError(mensaje);
    }

    private void actualizarControles() {
        vista.actualizarControles(estado, tieneAcceso());
    }

    private void invalidarOperacionActual() {
        operacionActual = ++secuenciaOperacion;
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU20 debe ejecutarse en el EDT");
        }
    }

    private record ResultadoEscritura<T>(
            T resultado,
            List<IntegracionDto> integraciones,
            RuntimeException falloConsulta) {
    }
}
