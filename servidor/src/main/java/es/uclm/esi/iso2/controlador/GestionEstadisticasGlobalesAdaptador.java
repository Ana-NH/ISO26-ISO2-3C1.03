package es.uclm.esi.iso2.controlador;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;

/**
 * Adaptador del servidor para el CU21.
 * Delega la consulta en la operación protegida.
 */
public final class GestionEstadisticasGlobalesAdaptador
        implements GestionEstadisticasGlobales {

    private final Supplier<EstadisticasGlobalesDto> consultaProtegida;

    public GestionEstadisticasGlobalesAdaptador(
            Supplier<EstadisticasGlobalesDto> consultaProtegida) {

        this.consultaProtegida =
                Objects.requireNonNull(consultaProtegida);
    }

    @Override
    public EstadisticasGlobalesDto generarEstadisticas() {
        return consultaProtegida.get();
    }
}