package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.ParametroSistemaDto;
import es.uclm.esi.iso2.modelo.ParametroSistema;
import es.uclm.esi.iso2.servicio.IGestionParametrosSistema;

/**
 * Adaptador entre el contrato compartido con el cliente y el servicio real de CU17 en el servidor.
 */
public final class GestionParametrosSistemaAdaptador implements GestionParametrosSistema {

    private final IGestionParametrosSistema servicio;

    public GestionParametrosSistemaAdaptador(IGestionParametrosSistema servicio) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
    }

    @Override
    public boolean establecerParametro(String clave, String valor, String descripcion, String categoria) {
        return servicio.establecerParametro(clave, valor, descripcion, categoria);
    }

    @Override
    public Optional<ParametroSistemaDto> obtenerParametro(String clave) {
        return Optional.ofNullable(servicio.obtenerParametro(clave))
                .map(GestionParametrosSistemaAdaptador::aDto);
    }

    @Override
    public List<ParametroSistemaDto> obtenerTodosLosParametros() {
        return servicio.obtenerTodosLosParametros().stream()
                .map(GestionParametrosSistemaAdaptador::aDto)
                .toList();
    }

    @Override
    public boolean eliminarParametro(String clave) {
        return servicio.eliminarParametro(clave);
    }

    private static ParametroSistemaDto aDto(ParametroSistema parametro) {
        return new ParametroSistemaDto(
                parametro.getClave(),
                parametro.getValor(),
                parametro.getDescripcion(),
                parametro.getCategoria());
    }
}