package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;

public class RepositorioPrescripcionesSeguimiento {

    private final Map<String, PrescripcionSeguimiento> prescripciones = new LinkedHashMap<>();

    public synchronized void guardar(PrescripcionSeguimiento prescripcion) {
        if (prescripcion == null) {
            throw new IllegalArgumentException("La prescripción es obligatoria.");
        }
        if (prescripciones.putIfAbsent(prescripcion.getIdPrescripcion(), prescripcion) != null) {
            throw new IllegalArgumentException("Ya existe una prescripción con ese identificador.");
        }
    }

    public synchronized PrescripcionSeguimiento buscarPorId(String idPrescripcion) {
        return prescripciones.get(idPrescripcion);
    }

    public synchronized boolean existePorId(String idPrescripcion) {
        return prescripciones.containsKey(idPrescripcion);
    }

    public synchronized List<PrescripcionSeguimiento> consultarTodas() {
        return List.copyOf(prescripciones.values());
    }

    public synchronized List<PrescripcionSeguimiento> consultarPorPaciente(String dniPaciente) {
        return prescripciones.values().stream()
                .filter(prescripcion -> prescripcion.getDniPaciente().equals(dniPaciente))
                .toList();
    }
}
