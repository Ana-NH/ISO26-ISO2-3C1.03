package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSeguimientoPaciente.Fase;
import es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSeguimientoPaciente.Movimiento;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.PaginaOcurrenciasSeguimientoDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SeguimientoPacienteDto;

/** Coordina la consulta de seguimientos en el área del paciente. */
public final class ControladorConsultaSeguimientoPaciente {

    private final VistaConsultaSeguimientoPaciente vista;
    private final Supplier<Optional<SesionUsuario>> sesionActual;
    private final Function<SesionUsuario, Optional<ConsultaSeguimientoPaciente>> consultaDe;
    private final BiConsumer<SesionUsuario, Boolean> accesoTerminado;
    private final Runnable volverAlAreaPaciente;
    private final EstadoConsultaSeguimientoPaciente estado = new EstadoConsultaSeguimientoPaciente();

    private Activacion activacion;
    private boolean iniciado;

    public ControladorConsultaSeguimientoPaciente(VistaConsultaSeguimientoPaciente vista,
            Supplier<Optional<SesionUsuario>> sesionActual,
            Function<SesionUsuario, Optional<ConsultaSeguimientoPaciente>> consultaDe,
            BiConsumer<SesionUsuario, Boolean> accesoTerminado, Runnable volverAlAreaPaciente) {
        this.vista = Objects.requireNonNull(vista);
        this.sesionActual = Objects.requireNonNull(sesionActual);
        this.consultaDe = Objects.requireNonNull(consultaDe);
        this.accesoTerminado = Objects.requireNonNull(accesoTerminado);
        this.volverAlAreaPaciente = Objects.requireNonNull(volverAlAreaPaciente);
    }

    public void iniciar() {
        exigirEdt();
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.alSeleccionarPrescripcion(this::seleccionarPrescripcion);
        vista.alAnterior(this::anterior);
        vista.alSiguiente(this::siguiente);
        vista.alIr(this::irAOrdinal);
        vista.alActualizar(this::actualizar);
        vista.alVolver(this::volver);
        renderizar();
    }

    public void activar() {
        exigirEdt();
        desactivar();
        sesionActual.get().filter(sesion -> sesion.rol() == Rol.PACIENTE).ifPresent(sesion ->
                consultaDe.apply(sesion).ifPresent(contrato -> activacion = new Activacion(sesion, contrato)));
        if (activacion != null) {
            solicitar(Intencion.listado());
        }
    }

    public void desactivar() {
        exigirEdt();
        if (activacion != null) {
            activacion.pendiente = null;
            activacion = null;
        }
        estado.limpiar();
        vista.limpiar();
    }

    private void seleccionarPrescripcion(Optional<String> id) {
        if (!sesionVigente(activacion) || id.equals(estado.seleccionada().map(SeguimientoPacienteDto::idPrescripcion))) {
            return;
        }
        if (id.isEmpty()) {
            activacion.secuencia++;
            activacion.pendiente = null;
            estado.limpiarSeleccion();
            estado.cambiarFase(Fase.LISTO);
            renderizar();
            return;
        }
        String idPrescripcion = id.orElseThrow();
        estado.seleccionar(idPrescripcion);
        solicitar(Intencion.pagina(idPrescripcion, 1, Movimiento.PRIMERA));
    }

    private void anterior() {
        navegar(estado.ordinalAnterior(), Movimiento.ANTERIOR);
    }

    private void siguiente() {
        navegar(estado.ordinalSiguiente(), Movimiento.SIGUIENTE);
    }

    private void navegar(OptionalInt ordinal, Movimiento movimiento) {
        if (!sesionVigente(activacion) || cargando() || ordinal.isEmpty()) {
            return;
        }
        estado.seleccionada().ifPresent(plan ->
                solicitar(Intencion.pagina(plan.idPrescripcion(), ordinal.orElseThrow(), movimiento)));
    }

    private void irAOrdinal() {
        if (!sesionVigente(activacion) || cargando()) {
            return;
        }
        var plan = estado.seleccionada().orElse(null);
        if (plan == null) {
            return;
        }
        int destino;
        try {
            destino = Integer.parseInt(vista.textoOrdinal().strip());
        } catch (NumberFormatException fallo) {
            destino = 0;
        }
        if (destino < 1 || destino > plan.numeroPruebas()) {
            estado.cambiarFase(Fase.ENTRADA_INVALIDA);
            renderizar();
            mostrarIntervaloValido(plan.numeroPruebas());
            return;
        }
        if (estado.ordinalActual().orElse(0) == destino) {
            return;
        }
        solicitar(Intencion.pagina(plan.idPrescripcion(), destino, Movimiento.SALTO));
    }

    private void actualizar() {
        if (!sesionVigente(activacion) || estado.fase() == Fase.CARGANDO_LISTADO) {
            return;
        }
        if (estado.fase() == Fase.ERROR_LISTADO) {
            solicitar(Intencion.listado());
            return;
        }
        var id = estado.seleccionada().map(SeguimientoPacienteDto::idPrescripcion);
        OptionalInt ordinal = id.isPresent() ? OptionalInt.of(estado.ordinalActual().orElse(1)) : OptionalInt.empty();
        solicitar(new Intencion(Operacion.ACTUALIZAR, id, ordinal, Optional.empty()));
    }

    private void solicitar(Intencion intencion) {
        Activacion contexto = activacion;
        var peticion = new Peticion(++contexto.secuencia, intencion);
        estado.cambiarFase(switch (intencion.operacion()) {
            case LISTADO -> Fase.CARGANDO_LISTADO;
            case PAGINA -> Fase.CARGANDO_PAGINA;
            case ACTUALIZAR -> Fase.ACTUALIZANDO;
        });
        if (contexto.trabajo == null) {
            iniciarTrabajo(contexto, peticion);
        } else {
            contexto.pendiente = peticion;
        }
        renderizar();
    }

    private void iniciarTrabajo(Activacion contexto, Peticion peticion) {
        contexto.trabajo = peticion;
        new SwingWorker<Resultado, Void>() {
            @Override
            protected Resultado doInBackground() {
                var intencion = peticion.intencion();
                var contrato = contexto.contrato;
                return switch (intencion.operacion()) {
                    case LISTADO -> new Listado(contrato.consultarSeguimientos());
                    case PAGINA -> new Pagina(contrato.consultarOcurrencias(
                            intencion.idPrescripcion().orElseThrow(), intencion.ordinal().orElseThrow()));
                    case ACTUALIZAR -> {
                        var planes = contrato.consultarSeguimientos();
                        var id = intencion.idPrescripcion().filter(seleccion ->
                                planes.stream().anyMatch(plan -> plan.idPrescripcion().equals(seleccion)));
                        var pagina = id.flatMap(seleccion ->
                                contrato.consultarOcurrencias(seleccion, intencion.ordinal().orElseThrow()));
                        yield new Actualizacion(planes, pagina);
                    }
                };
            }

            @Override
            protected void done() {
                completar(contexto, peticion, this);
            }
        }.execute();
    }

    private void completar(Activacion contexto, Peticion peticion, SwingWorker<Resultado, Void> trabajador) {
        contexto.trabajo = null;
        if (!sesionVigente(contexto)) {
            return;
        }

        Resultado resultado = null;
        Throwable fallo = null;
        try {
            resultado = trabajador.get();
        } catch (ExecutionException error) {
            fallo = error.getCause();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            fallo = error;
        }

        // Una denegación sigue siendo relevante para la sesión aunque haya cambiado la página.
        if (fallo instanceof SecurityException) {
            if (activacion == contexto) {
                desactivar();
            }
            accesoTerminado.accept(contexto.sesion, false);
            return;
        }
        if (activacion != contexto) {
            return;
        }
        if (contexto.secuencia == peticion.id()) {
            if (fallo == null) {
                aplicar(resultado, peticion);
            } else {
                gestionarFallo(fallo, peticion);
            }
            renderizar(peticion.intencion().movimiento().orElse(null) == Movimiento.SALTO);
        }
        if (contexto.pendiente != null) {
            Peticion pendiente = contexto.pendiente;
            contexto.pendiente = null;
            iniciarTrabajo(contexto, pendiente);
        }
    }

    private void aplicar(Resultado resultado, Peticion peticion) {
        estado.cambiarFase(Fase.LISTO);
        switch (resultado) {
            case Listado listado -> estado.establecerListado(listado.planes());
            case Pagina pagina -> aplicarPagina(pagina.datos(), peticion.intencion().movimiento().orElseThrow());
            case Actualizacion actualizacion -> {
                estado.establecerListado(actualizacion.planes());
                if (peticion.intencion().idPrescripcion().isPresent()) {
                    aplicarPagina(actualizacion.pagina(), Movimiento.REFRESCO);
                }
            }
        }
    }

    private void aplicarPagina(Optional<PaginaOcurrenciasSeguimientoDto> datos, Movimiento movimiento) {
        if (datos.isPresent()) {
            estado.confirmarPagina(datos.orElseThrow(), movimiento);
        } else {
            estado.limpiarSeleccion();
            estado.cambiarFase(Fase.NO_DISPONIBLE);
        }
    }

    private void gestionarFallo(Throwable fallo, Peticion peticion) {
        estado.cambiarFase(switch (peticion.intencion().operacion()) {
            case LISTADO -> Fase.ERROR_LISTADO;
            case PAGINA -> fallo instanceof IllegalArgumentException ? Fase.ENTRADA_INVALIDA : Fase.ERROR_PAGINA;
            case ACTUALIZAR -> Fase.ERROR_ACTUALIZACION;
        });
    }

    private void renderizar() {
        renderizar(false);
    }

    private void renderizar(boolean saltoDirecto) {
        var plan = estado.seleccionada();
        vista.presentarPrescripciones(estado.prescripciones(), plan.map(SeguimientoPacienteDto::idPrescripcion));
        vista.presentarPagina(estado.pagina(),
                plan.isPresent() ? OptionalInt.of(plan.orElseThrow().numeroPruebas()) : OptionalInt.empty());

        boolean acceso = sesionVigente(activacion);
        boolean navegar = acceso && plan.isPresent() && !cargando();
        vista.habilitarControles(acceso && !estado.prescripciones().isEmpty(),
                navegar && estado.ordinalAnterior().isPresent(), navegar && estado.ordinalSiguiente().isPresent(),
                navegar, acceso && estado.fase() != Fase.CARGANDO_LISTADO);

        switch (estado.fase()) {
            case INICIAL -> vista.mostrarEstado("", false);
            case CARGANDO_LISTADO -> vista.mostrarEstado("Cargando prescripciones…", false);
            case CARGANDO_PAGINA -> mostrarConAvisoDeVigencia("Cargando ocurrencias…", false);
            case ACTUALIZANDO -> mostrarConAvisoDeVigencia("Actualizando seguimientos…", false);
            case LISTO -> {
                if (estado.prescripciones().isEmpty()) {
                    vista.mostrarEstado("No tiene seguimientos.", false);
                } else {
                    vista.mostrarEstado(plan.isEmpty() ? "Seleccione una prescripción." : "", false);
                }
            }
            case ERROR_LISTADO -> vista.mostrarEstado("No se pudieron consultar las prescripciones. Pulse Actualizar.", true);
            case ERROR_PAGINA -> mostrarErrorPagina(saltoDirecto);
            case ERROR_ACTUALIZACION -> vista.mostrarEstado(estado.resultadoAnterior()
                    ? "La información no se ha actualizado. Se mantiene el resultado anterior. Pulse Actualizar."
                    : "La información no se ha actualizado. Pulse Actualizar para reintentar.", true);
            case NO_DISPONIBLE -> vista.mostrarEstado("Prescripción no disponible.", true);
            case ENTRADA_INVALIDA -> mostrarConAvisoDeVigencia("No se pudo consultar el ordinal indicado.", true);
        }
    }

    private void mostrarErrorPagina(boolean saltoDirecto) {
        String recuperacion;
        if (estado.resultadoAnterior()) {
            recuperacion = "Se muestra la última página disponible.";
        } else if (saltoDirecto) {
            recuperacion = "Pulse Ir para volver a solicitar ese ordinal.";
        } else {
            recuperacion = "Pulse Actualizar para reintentar.";
        }
        mostrarConAvisoDeVigencia("No se pudo consultar la página solicitada. " + recuperacion, true);
    }

    private void mostrarIntervaloValido(int total) {
        mostrarConAvisoDeVigencia("Introduzca un ordinal entero entre 1 y " + total + ".", true);
    }

    private void mostrarConAvisoDeVigencia(String mensaje, boolean error) {
        if (estado.paginaSinActualizar()) {
            vista.mostrarEstado(mensaje + " La información no se ha actualizado.", true);
        } else {
            vista.mostrarEstado(mensaje, error);
        }
    }

    private void volver() {
        desactivar();
        volverAlAreaPaciente.run();
    }

    private boolean cargando() {
        return switch (estado.fase()) {
            case CARGANDO_LISTADO, CARGANDO_PAGINA, ACTUALIZANDO -> true;
            default -> false;
        };
    }

    private boolean sesionVigente(Activacion contexto) {
        return contexto != null && sesionActual.get().orElse(null) == contexto.sesion;
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("El ciclo de vida de CU05 debe ejecutarse en el EDT.");
        }
    }

    private enum Operacion { LISTADO, PAGINA, ACTUALIZAR }

    private record Intencion(Operacion operacion, Optional<String> idPrescripcion, OptionalInt ordinal,
            Optional<Movimiento> movimiento) {

        private static Intencion listado() {
            return new Intencion(Operacion.LISTADO, Optional.empty(), OptionalInt.empty(), Optional.empty());
        }

        private static Intencion pagina(String id, int ordinal, Movimiento movimiento) {
            return new Intencion(Operacion.PAGINA, Optional.of(id), OptionalInt.of(ordinal), Optional.of(movimiento));
        }
    }

    private record Peticion(long id, Intencion intencion) { }

    private sealed interface Resultado permits Listado, Pagina, Actualizacion { }

    private record Listado(List<SeguimientoPacienteDto> planes) implements Resultado { }

    private record Pagina(Optional<PaginaOcurrenciasSeguimientoDto> datos) implements Resultado { }

    private record Actualizacion(List<SeguimientoPacienteDto> planes,
            Optional<PaginaOcurrenciasSeguimientoDto> pagina) implements Resultado { }

    private static final class Activacion {
        private final SesionUsuario sesion;
        private final ConsultaSeguimientoPaciente contrato;
        private long secuencia;
        private Peticion trabajo;
        private Peticion pendiente;

        private Activacion(SesionUsuario sesion, ConsultaSeguimientoPaciente contrato) {
            this.sesion = sesion;
            this.contrato = contrato;
        }
    }
}
