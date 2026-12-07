package es.uclm.esi.iso2;

import java.util.List;

public interface GestionHistorialPruebasPaciente {

    /**
     * Devuelve el historial completo de pruebas realizadas de un paciente concreto.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @return Lista de pruebas realizadas del paciente (vacía si no tiene ninguna).
     * @throws IllegalArgumentException si dniPaciente es nulo o está en blanco.
     */
    List<PruebaRealizada> consultarHistorialPruebas(String dniPaciente);

    /**
     * Devuelve las pruebas realizadas de un paciente filtradas por modalidad.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @param modalidad Modalidad de prueba a filtrar (no nula).
     * @return Lista de pruebas del paciente que coinciden con la modalidad (vacía si no hay coincidencias).
     * @throws IllegalArgumentException si dniPaciente es nulo/blanco o modalidad es nula.
     */
    List<PruebaRealizada> consultarHistorialPorModalidad(String dniPaciente, ModalidadPrueba modalidad);

    /**
     * Consulta el detalle de una prueba concreta si existe y pertenece al paciente.
     *
     * @param dniPaciente DNI del paciente propietario de la prueba (no nulo ni en blanco).
     * @param idPrueba Identificador de la prueba (no nulo ni en blanco).
     * @return La PruebaRealizada si existe y pertenece al paciente; null en caso contrario.
     * @throws IllegalArgumentException si dniPaciente o idPrueba son nulos o están en blanco.
     */
    PruebaRealizada consultarDetallePrueba(String dniPaciente, String idPrueba);
}