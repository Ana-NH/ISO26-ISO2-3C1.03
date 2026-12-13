package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;

/** Almacén en memoria que conserva las citas canceladas. */
public class RepositorioCitas {

    private final Map<String, Cita> citas = new LinkedHashMap<>();

    public synchronized Cita buscarPorId(String idCita) {
        Cita cita = citas.get(idCita);
        return cita == null ? null : new Cita(cita);
    }

    public synchronized List<Cita> consultarPorPaciente(String dniPaciente) {
        return citas.values().stream()
                .filter(cita -> cita.getDniPaciente().equals(dniPaciente))
                .map(Cita::new)
                .toList();
    }

    public synchronized boolean existeNoCanceladaPorSolicitud(String idSolicitud) {
        return citas.values().stream()
                .anyMatch(cita -> idSolicitud.equals(cita.getIdSolicitud())
                        && cita.getEstado() != EstadoCita.CANCELADA);
    }

    public synchronized List<Cita> consultarNoCanceladasPorSolicitudes(String dniPaciente, Set<String> idsSolicitud) {
        return citas.values().stream()
                .filter(cita -> cita.getDniPaciente().equals(dniPaciente)
                        && cita.getIdSolicitud() != null
                        && idsSolicitud.contains(cita.getIdSolicitud())
                        && cita.getEstado() != EstadoCita.CANCELADA)
                .map(Cita::new)
                .toList();
    }

    public synchronized List<Cita> listarCitas() {
        return citas.values().stream().map(Cita::new).toList();
    }

    public synchronized void guardar(Cita cita) {
        citas.put(cita.getIdCita(), new Cita(cita));
    }

    /** Restaura la entrada previa o elimina un alta fallida. */
    public final synchronized void restaurar(String idCita, Cita original) {
        if (original == null) {
            citas.remove(idCita);
        } else {
            if (!original.getIdCita().equals(idCita)) {
                throw new IllegalArgumentException("La clave debe coincidir con el identificador de la cita.");
            }
            citas.put(idCita, new Cita(original));
        }
    }
}
