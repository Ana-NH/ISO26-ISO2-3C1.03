package es.uclm.esi.iso2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import es.uclm.esi.iso2.modelo.ParametroSistema;
import es.uclm.esi.iso2.servicio.IGestionParametrosSistema;

public class GestionParametrosSistemaMock implements IGestionParametrosSistema {

    private final Map<String, ParametroSistema> parametros;

    public GestionParametrosSistemaMock() {
        parametros = new LinkedHashMap<>();
        parametros.put("POLITICA_CITACION_MAX_DIAS", new ParametroSistema(
                "POLITICA_CITACION_MAX_DIAS",
                "30",
                "Antelación máxima en días para solicitar una cita.",
                "POLITICA_CITACION"));
        parametros.put("POLITICA_CITACION_AVISO_PREVIO_HORAS", new ParametroSistema(
                "POLITICA_CITACION_AVISO_PREVIO_HORAS",
                "24",
                "Antelación mínima en horas para avisar de una cita.",
                "POLITICA_CITACION"));
        parametros.put("POLITICA_CITACION_REPROGRAMACION_MAX_INTENTOS", new ParametroSistema(
                "POLITICA_CITACION_REPROGRAMACION_MAX_INTENTOS",
                "2",
                "Número máximo de veces que se puede reprogramar una cita.",
                "POLITICA_CITACION"));
    }

    @Override
    public boolean establecerParametro(
            String clave,
            String valor,
            String descripcion,
            String categoria) {
        if (clave == null || clave.isBlank() || valor == null) {
            return false;
        }

        parametros.put(clave, new ParametroSistema(clave, valor, descripcion, categoria));
        return true;
    }

    @Override
    public ParametroSistema obtenerParametro(String clave) {
        return parametros.get(clave);
    }

    @Override
    public List<ParametroSistema> obtenerTodosLosParametros() {
        return new ArrayList<>(parametros.values());
    }

    @Override
    public boolean eliminarParametro(String clave) {
        return parametros.remove(clave) != null;
    }
}
