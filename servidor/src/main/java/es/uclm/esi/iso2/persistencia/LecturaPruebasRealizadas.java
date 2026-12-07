package es.uclm.esi.iso2.persistencia;

import java.util.List;
import java.util.Optional;

import es.uclm.esi.iso2.PruebaRealizada;

/** Lectura interna para servicios que apliquen su propia autorización. */
public interface LecturaPruebasRealizadas {
    Optional<PruebaRealizada> buscarPorId(String idPrueba);

    Optional<PruebaRealizada> buscarPorCita(String idCita);

    List<PruebaRealizada> consultarPorPaciente(String dniPaciente);

    List<PruebaRealizada> listarRealizaciones();
}
