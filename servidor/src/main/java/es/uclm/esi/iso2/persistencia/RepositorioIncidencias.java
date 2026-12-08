
package es.uclm.esi.iso2.persistencia;

import java.util.List;

import es.uclm.esi.iso2.Incidencia;

/** Contrato de persistencia de las incidencias de los pacientes. */
public interface RepositorioIncidencias {

    /**
     * Reserva un identificador único para una nueva incidencia.
     *
     * @return identificador reservado
     */
    String siguienteIdentificador();

    /**
     * Guarda una nueva incidencia.
     *
     * @param incidencia incidencia que se desea guardar
     * @return copia de la incidencia almacenada
     * @throws IllegalArgumentException si la incidencia es nula
     *         o su identificador ya existe
     */
    Incidencia guardar(Incidencia incidencia);

    /**
     * Consulta las incidencias de un paciente.
     *
     * @param dniPaciente DNI del paciente
     * @return lista inmutable de copias de sus incidencias,
     *         vacía si no existen registros
     * @throws IllegalArgumentException si el DNI es nulo
     *         o está en blanco
     */
    List<Incidencia> consultarPorPaciente(String dniPaciente);
}
