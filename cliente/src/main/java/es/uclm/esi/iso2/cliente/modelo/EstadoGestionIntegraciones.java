package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.IntegracionDto;

/** Estado de presentación de las integraciones, gestionado en el EDT. */
public final class EstadoGestionIntegraciones {

    private List<IntegracionDto> integraciones = List.of();
    private IntegracionDto integracionSeleccionada;
    private boolean operacionEnCurso;

    public List<IntegracionDto> integraciones() {
        return integraciones;
    }

    public IntegracionDto integracionSeleccionada() {
        return integracionSeleccionada;
    }

    public boolean operacionEnCurso() {
        return operacionEnCurso;
    }

    public void actualizarIntegraciones(List<IntegracionDto> integraciones) {
        List<IntegracionDto> nuevasIntegraciones = List.copyOf(integraciones);
        IntegracionDto nuevaSeleccion = integracionSeleccionada == null
                ? null
                : nuevasIntegraciones.stream()
                        .filter(integracion -> Objects.equals(
                                integracion.idIntegracion(), integracionSeleccionada.idIntegracion()))
                        .findFirst()
                        .orElse(null);

        this.integraciones = nuevasIntegraciones;
        integracionSeleccionada = nuevaSeleccion;
    }

    public void seleccionar(IntegracionDto integracion) {
        Objects.requireNonNull(integracion, "La integración no puede ser nula");
        integracionSeleccionada = integraciones.stream()
                .filter(actual -> Objects.equals(actual.idIntegracion(), integracion.idIntegracion()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "La integración seleccionada no está en el listado"));
    }

    public void limpiarSeleccion() {
        integracionSeleccionada = null;
    }

    public void limpiar() {
        integraciones = List.of();
        integracionSeleccionada = null;
    }

    public void establecerOperacionEnCurso(boolean enCurso) {
        operacionEnCurso = enCurso;
    }
}
