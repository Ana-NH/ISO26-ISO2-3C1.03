
package es.uclm.esi.iso2.persistencia;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import es.uclm.esi.iso2.modelo.HuecoAgenda;


public class RepositorioAgendasMedicos {

    private final Map<String, HuecoAgenda> huecos;

    public RepositorioAgendasMedicos() {
        this.huecos = new LinkedHashMap<>();
    }

    public void guardar(HuecoAgenda hueco) {
        if (hueco == null) {
            throw new IllegalArgumentException("El hueco no puede ser nulo.");
        }

        huecos.put(hueco.getIdHueco(), hueco);
    }

    public HuecoAgenda buscarPorId(String idHueco) {
        if (idHueco == null) {
            return null;
        }

        return huecos.get(idHueco);
    }

    public List<HuecoAgenda> consultarPorMedicoYFecha(
            String idMedico, LocalDate fecha) {

        List<HuecoAgenda> resultado = new ArrayList<>();

        for (HuecoAgenda hueco : huecos.values()) {
            if (hueco.getIdMedico().equals(idMedico)
                    && hueco.getFecha().equals(fecha)) {
                resultado.add(hueco);
            }
        }

        return resultado;
    }

    public boolean existePorId(String idHueco) {
        if (idHueco == null) {
            return false;
        }

        return huecos.containsKey(idHueco);
    }
}
