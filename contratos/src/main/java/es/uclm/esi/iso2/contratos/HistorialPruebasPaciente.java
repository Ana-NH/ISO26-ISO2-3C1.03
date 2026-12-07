package es.uclm.esi.iso2.contratos;

import java.util.List;
import java.util.Optional;

/**
 * Operaciones de consulta del historial de pruebas realizadas disponibles para el cliente (CU03 / RF03).
 * La identidad del paciente se resuelve y autoriza en el servidor.
 */
public interface HistorialPruebasPaciente {

    /**
     * Devuelve el historial completo de pruebas realizadas del paciente autenticado.
     *
     * @return Lista de pruebas realizadas (vacía si no tiene ninguna).
     */
    List<PruebaRealizadaDto> consultarHistorialPruebas();

    /**
     * Devuelve las pruebas realizadas del paciente autenticado filtradas por modalidad.
     *
     * @param modalidad Modalidad por la que filtrar (no nula).
     * @return Lista de pruebas coincidentes (vacía si no hay coincidencias).
     */
    List<PruebaRealizadaDto> consultarHistorialPorModalidad(ModalidadPruebaDto modalidad);

    /**
     * Consulta el detalle de una prueba concreta si existe y pertenece al paciente autenticado.
     *
     * @param idPrueba Identificador de la prueba (no nulo ni en blanco).
     * @return Optional con la prueba encontrada, o vacío si no existe o pertenece a otro paciente.
     */
    Optional<PruebaRealizadaDto> consultarDetallePrueba(String idPrueba);
}