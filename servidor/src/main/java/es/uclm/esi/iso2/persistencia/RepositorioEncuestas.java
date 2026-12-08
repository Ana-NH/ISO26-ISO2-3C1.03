
package es.uclm.esi.iso2.persistencia;

import java.util.List;

import es.uclm.esi.iso2.EncuestaSatisfaccion;

/** Contrato de persistencia de las encuestas de satisfacción. */
public interface RepositorioEncuestas {

    /**
     * Reserva un identificador único para una nueva encuesta.
     *
     * @return identificador reservado
     */
    String siguienteIdentificador();

    /**
     * Guarda una nueva encuesta de satisfacción.
     *
     * @param encuesta encuesta que se desea guardar
     * @return encuesta almacenada
     * @throws IllegalArgumentException si la encuesta es nula
     *         o su identificador ya existe
     */
    EncuestaSatisfaccion guardar(EncuestaSatisfaccion encuesta);

    /**
     * Consulta las encuestas de un paciente.
     *
     * @param dniPaciente DNI del paciente
     * @return lista inmutable de sus encuestas,
     *         vacía si no existen registros
     * @throws IllegalArgumentException si el DNI es nulo
     *         o está en blanco
     */
    List<EncuestaSatisfaccion> consultarPorPaciente(String dniPaciente);
}

