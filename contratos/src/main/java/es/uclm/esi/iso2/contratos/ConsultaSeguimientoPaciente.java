package es.uclm.esi.iso2.contratos;

import java.util.List;
import java.util.Optional;

/** Consulta de los seguimientos del paciente de la sesión autenticada. */
public interface ConsultaSeguimientoPaciente {

    /**
     * Devuelve los planes propios por fecha de inicio ascendente y, en caso de empate, por identificador.
     *
     * @return lista inmutable, vacía si el paciente no tiene seguimientos
     * @throws SecurityException si la sesión es inválida, ha caducado, se ha revocado o no es de paciente
     */
    List<SeguimientoPacienteDto> consultarSeguimientos();

    /**
     * Consulta una página de ocurrencias en orden ordinal, con las relaciones que el servidor pueda verificar.
     * El servidor determina el tamaño de página y comprueba la autorización antes de validar los argumentos.
     *
     * @param idPrescripcion identificador de la prescripción
     * @param desdeOcurrencia ordinal inicial inclusivo, empezando en 1
     * @return página con el siguiente ordinal si quedan ocurrencias, o un valor vacío si el plan es ajeno o inexistente
     * @throws IllegalArgumentException si el identificador es nulo o está en blanco, el ordinal es menor que 1
     *         o supera la cantidad prevista de una prescripción propia
     * @throws SecurityException si la sesión es inválida, ha caducado, se ha revocado o no es de paciente
     */
    Optional<PaginaOcurrenciasSeguimientoDto> consultarOcurrencias(String idPrescripcion, int desdeOcurrencia);
}
