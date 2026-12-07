package es.uclm.esi.iso2.contratos;

import java.util.List;

/**
 * Operaciones sobre las citas del paciente de la sesión.
 * Las mutaciones devuelven false para citas ausentes, ajenas o en un estado incompatible.
 * Una entrada inválida produce IllegalArgumentException; un fallo interno, IllegalStateException.
 * Una sesión sin identidad de paciente válida produce SecurityException.
 */
public interface CitasPaciente {

    List<CitaPacienteDto> consultarCitas();

    boolean confirmarCita(String idCita);

    boolean solicitarCambioCita(String idCita, String motivo);

    boolean cancelarCita(String idCita);
}
