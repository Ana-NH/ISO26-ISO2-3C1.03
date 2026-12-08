
package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import es.uclm.esi.iso2.Incidencia;

/** Repositorio en memoria de las incidencias de los pacientes. */
public final class RepositorioIncidenciasEnMemoria
        implements RepositorioIncidencias {

    private final Map<String, Incidencia> incidencias =
            new LinkedHashMap<>();

    private long siguienteNumero = 1;

    @Override
    public synchronized String siguienteIdentificador() {
        String identificador;

        do {
            identificador = String.format(
                    Locale.ROOT, "INC-%03d", siguienteNumero++);
        } while (incidencias.containsKey(identificador));

        return identificador;
    }

    @Override
    public synchronized Incidencia guardar(Incidencia incidencia) {
        if (incidencia == null) {
            throw new IllegalArgumentException(
                    "La incidencia no puede ser nula.");
        }

        String identificador = incidencia.getIdIncidencia();

        if (incidencias.containsKey(identificador)) {
            throw new IllegalArgumentException(
                    "El identificador de la incidencia ya existe.");
        }

        Incidencia almacenada = copiar(incidencia);
        incidencias.put(identificador, almacenada);

        return copiar(almacenada);
    }

    @Override
    public synchronized List<Incidencia> consultarPorPaciente(
            String dniPaciente) {

        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException(
                    "El DNI del paciente es obligatorio.");
        }

        return incidencias.values().stream()
                .filter(incidencia -> incidencia.getDniPaciente()
                        .equals(dniPaciente))
                .map(RepositorioIncidenciasEnMemoria::copiar)
                .toList();
    }

    private static Incidencia copiar(Incidencia original) {
        Incidencia copia = new Incidencia(
                original.getIdIncidencia(),
                original.getDniPaciente(),
                original.getDescripcion(),
                original.getFechaRegistro());

        copia.actualizarEstado(original.getEstado());

        return copia;
    }
}
