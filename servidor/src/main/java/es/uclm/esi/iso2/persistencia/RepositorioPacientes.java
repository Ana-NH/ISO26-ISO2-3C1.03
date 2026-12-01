package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.Map;

import es.uclm.esi.iso2.modelo.Paciente;

public class RepositorioPacientes {

    private final Map<String, Paciente> pacientes;

    public RepositorioPacientes() {
        pacientes = new LinkedHashMap<>();
    }

    public void guardar(Paciente paciente) {
        pacientes.put(paciente.getDni(), paciente);
    }

    public Paciente buscarPorDni(String dni) {
        return pacientes.get(dni);
    }

    public boolean existePorDni(String dni) {
        return pacientes.containsKey(dni);
    }
}
