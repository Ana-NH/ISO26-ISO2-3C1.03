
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

    public synchronized void guardar(HuecoAgenda hueco) {
        if (hueco == null) {
            throw new IllegalArgumentException("El hueco no puede ser nulo.");
        }

        huecos.put(hueco.getIdHueco(), new HuecoAgenda(hueco));
    }

    public synchronized HuecoAgenda buscarPorId(String idHueco) {
        if (idHueco == null) {
            return null;
        }

        HuecoAgenda hueco = huecos.get(idHueco);
        return hueco == null ? null : new HuecoAgenda(hueco);
    }

    public synchronized List<HuecoAgenda> consultarPorMedicoYFecha(
            String idMedico, LocalDate fecha) {

        List<HuecoAgenda> resultado = new ArrayList<>();

        for (HuecoAgenda hueco : huecos.values()) {
            if (hueco.getIdMedico().equals(idMedico)
                    && hueco.getFecha().equals(fecha)) {
                resultado.add(new HuecoAgenda(hueco));
            }
        }

        return resultado;
    }

    public synchronized List<HuecoAgenda> listarHuecos() {
        return huecos.values().stream().map(HuecoAgenda::new).toList();
    }

    public synchronized boolean existePorId(String idHueco) {
        if (idHueco == null) {
            return false;
        }

        return huecos.containsKey(idHueco);
    }

    /** Restaura un hueco existente si falla una escritura coordinada. */
    public final synchronized void restaurar(HuecoAgenda original) {
        huecos.put(original.getIdHueco(), new HuecoAgenda(original));
    }
}
