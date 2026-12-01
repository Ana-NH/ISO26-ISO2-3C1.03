package es.uclm.esi.iso2;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;
import es.uclm.esi.iso2.servicio.GestionSolicitudesMedico;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GestionSolicitudesMedicoMock implements GestionSolicitudesMedico, RepositorioSolicitudes {

    private final List<SolicitudPrueba> solicitudes;
    private final Set<String> pacientesExistentes;
    private final Set<String> tiposPruebaExistentes;
    private final GestionSolicitudesMedico servicio;

    public GestionSolicitudesMedicoMock() {
        solicitudes = new ArrayList<>();
        pacientesExistentes = new HashSet<>(Set.of("12345678A", "87654321B"));
        tiposPruebaExistentes = new HashSet<>(Set.of("RX-TORAX", "TAC-CRANEAL"));

        solicitudes.add(new SolicitudPrueba(
                "SOL-001", "12345678A", "MED-001", "RX-TORAX",
                "Dolor torácico persistente",
                "Valorar posible patología pulmonar",
                Prioridad.PREFERENTE));
        solicitudes.add(new SolicitudPrueba(
                "SOL-002", "12345678A", "MED-001", "TAC-CRANEAL",
                "Cefalea intensa tras traumatismo",
                "Descartar lesión intracraneal",
                Prioridad.URGENTE));
        solicitudes.add(new SolicitudPrueba(
                "SOL-003", "87654321B", "MED-002", "RX-TORAX",
                "Tos persistente",
                "Evaluar evolución respiratoria",
                Prioridad.ORDINARIO));
        servicio = new ServicioSolicitudesMedico(this);
    }

    @Override
    public SolicitudPrueba solicitarPruebaDiagnostica(
            String dniPaciente,
            String idMedico,
            String codigoTipoPrueba,
            String indicacionClinica,
            String justificacion,
            Prioridad prioridad) {
        return servicio.solicitarPruebaDiagnostica(
                dniPaciente, idMedico, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad);
    }

    @Override
    public List<SolicitudPrueba> consultarSolicitudesPorMedico(String idMedico) {
        return servicio.consultarSolicitudesPorMedico(idMedico);
    }

    @Override
    public boolean existePaciente(String dniPaciente) {
        return pacientesExistentes.contains(dniPaciente);
    }

    @Override
    public boolean existeTipoPrueba(String codigoTipoPrueba) {
        return tiposPruebaExistentes.contains(codigoTipoPrueba);
    }

    @Override
    public boolean existeSolicitud(String idSolicitud) {
        return solicitudes.stream()
                .anyMatch(solicitud -> solicitud.getIdSolicitud().equals(idSolicitud));
    }

    @Override
    public SolicitudPrueba guardar(SolicitudPrueba solicitud) {
        solicitudes.add(solicitud);
        return solicitud;
    }

    @Override
    public List<SolicitudPrueba> consultarPorMedico(String idMedico) {
        return solicitudes.stream()
                .filter(solicitud -> solicitud.getIdMedico().equals(idMedico))
                .toList();
    }
}
