package es.uclm.esi.iso2.cliente.modelo;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import es.uclm.esi.iso2.contratos.PaginaOcurrenciasSeguimientoDto;
import es.uclm.esi.iso2.contratos.SeguimientoPacienteDto;

/** Estado de presentación de las prescripciones y la página confirmada. */
public final class EstadoConsultaSeguimientoPaciente {

    public enum Fase {
        INICIAL, CARGANDO_LISTADO, CARGANDO_PAGINA, ACTUALIZANDO, LISTO,
        ERROR_LISTADO, ERROR_PAGINA, ERROR_ACTUALIZACION, NO_DISPONIBLE, ENTRADA_INVALIDA
    }

    public enum Movimiento {
        PRIMERA, SIGUIENTE, ANTERIOR, SALTO, REFRESCO
    }

    private List<SeguimientoPacienteDto> prescripciones = List.of();
    private String idSeleccionado;
    private PaginaOcurrenciasSeguimientoDto pagina;
    private boolean paginaSinActualizar;
    private final Deque<Integer> historial = new ArrayDeque<>();
    private Fase fase = Fase.INICIAL;

    public EstadoConsultaSeguimientoPaciente() {
    }

    public List<SeguimientoPacienteDto> prescripciones() {
        return prescripciones;
    }

    public Optional<SeguimientoPacienteDto> seleccionada() {
        return prescripciones.stream().filter(plan -> plan.idPrescripcion().equals(idSeleccionado)).findFirst();
    }

    public Optional<PaginaOcurrenciasSeguimientoDto> pagina() {
        return Optional.ofNullable(pagina);
    }

    public OptionalInt ordinalActual() {
        return pagina == null ? OptionalInt.empty()
                : OptionalInt.of(pagina.ocurrencias().getFirst().numeroOcurrencia());
    }

    public OptionalInt ordinalSiguiente() {
        return pagina == null ? OptionalInt.empty() : pagina.siguienteOcurrencia();
    }

    public OptionalInt ordinalAnterior() {
        return historial.isEmpty() ? OptionalInt.empty() : OptionalInt.of(historial.peek());
    }

    public Fase fase() {
        return fase;
    }

    public boolean resultadoAnterior() {
        return switch (fase) {
            case ERROR_PAGINA -> pagina != null;
            case ERROR_ACTUALIZACION -> !prescripciones.isEmpty();
            default -> false;
        };
    }

    public boolean paginaSinActualizar() {
        return paginaSinActualizar;
    }

    public void establecerListado(List<SeguimientoPacienteDto> planes) {
        prescripciones = List.copyOf(planes);
        if (seleccionada().isEmpty()) {
            limpiarSeleccion();
        }
    }

    public void seleccionar(String idPrescripcion) {
        Objects.requireNonNull(idPrescripcion);
        if (Objects.equals(idSeleccionado, idPrescripcion)) {
            return;
        }
        if (prescripciones.stream().noneMatch(plan -> plan.idPrescripcion().equals(idPrescripcion))) {
            throw new IllegalArgumentException("La prescripción no está en el listado.");
        }
        limpiarSeleccion();
        idSeleccionado = idPrescripcion;
    }

    public void limpiarSeleccion() {
        idSeleccionado = null;
        pagina = null;
        paginaSinActualizar = false;
        historial.clear();
    }

    public void confirmarPagina(PaginaOcurrenciasSeguimientoDto nueva, Movimiento movimiento) {
        if (idSeleccionado == null) {
            throw new IllegalStateException("Seleccione una prescripción antes de confirmar una página.");
        }
        Objects.requireNonNull(nueva);
        int destino = nueva.ocurrencias().getFirst().numeroOcurrencia();
        switch (movimiento) {
            case PRIMERA -> historial.clear();
            case ANTERIOR -> {
                if (ordinalAnterior().orElse(0) != destino) {
                    throw new IllegalArgumentException("La página no coincide con el historial.");
                }
                historial.pop();
            }
            case SIGUIENTE, SALTO -> ordinalActual().ifPresent(actual -> {
                if (actual != destino && !Objects.equals(historial.peek(), actual)) {
                    historial.push(actual);
                }
            });
            case REFRESCO -> { }
        }
        pagina = nueva;
        paginaSinActualizar = false;
    }

    public void cambiarFase(Fase fase) {
        this.fase = Objects.requireNonNull(fase);
        if (fase == Fase.ERROR_ACTUALIZACION && pagina != null) {
            paginaSinActualizar = true;
        }
    }

    public void limpiar() {
        prescripciones = List.of();
        limpiarSeleccion();
        fase = Fase.INICIAL;
    }
}
