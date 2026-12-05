package es.uclm.esi.iso2.persistencia;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class RepositorioSolicitudesMock implements RepositorioSolicitudes {

    private final List<SolicitudPrueba> solicitudes = new ArrayList<>();
    private final Set<String> pacientesExistentes =
            new HashSet<>(Set.of("12345678A", "87654321B"));
    private final Set<String> tiposPruebaExistentes =
            new HashSet<>(Set.of("RX-TORAX", "TAC-CRANEAL"));
    private boolean simularFallo;

    public RepositorioSolicitudesMock() {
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
    }

    public void setSimularFallo(boolean simularFallo) {
        this.simularFallo = simularFallo;
    }

    @Override
    public boolean existePaciente(String dniPaciente) {
        comprobarDisponibilidad();
        return pacientesExistentes.contains(dniPaciente);
    }

    @Override
    public boolean existeTipoPrueba(String codigoTipoPrueba) {
        comprobarDisponibilidad();
        return tiposPruebaExistentes.contains(codigoTipoPrueba);
    }

    @Override
    public boolean existeSolicitud(String idSolicitud) {
        comprobarDisponibilidad();
        return solicitudes.stream()
                .anyMatch(solicitud -> solicitud.getIdSolicitud().equals(idSolicitud));
    }

    @Override
    public SolicitudPrueba buscarPorId(String idSolicitud) {
        comprobarDisponibilidad();
        return solicitudes.stream()
                .filter(solicitud -> idSolicitud != null && idSolicitud.equals(solicitud.getIdSolicitud()))
                .findFirst().orElse(null);
    }

    @Override
    public SolicitudPrueba guardar(SolicitudPrueba solicitud) {
        comprobarDisponibilidad();
        solicitudes.add(solicitud);
        return solicitud;
    }

    @Override
    public void actualizar(SolicitudPrueba solicitud) {
        comprobarDisponibilidad();
        for (int indice = 0; indice < solicitudes.size(); indice++) {
            if (solicitud.getIdSolicitud().equals(solicitudes.get(indice).getIdSolicitud())) {
                solicitudes.set(indice, solicitud);
                return;
            }
        }
        throw new IllegalArgumentException("La solicitud no existe.");
    }

    @Override
    public List<SolicitudPrueba> consultarPorMedico(String idMedico) {
        comprobarDisponibilidad();
        return solicitudes.stream()
                .filter(solicitud -> solicitud.getIdMedico().equals(idMedico))
                .toList();
    }

    @Override
    public List<SolicitudPrueba> consultarPorPacienteYEstado(String dniPaciente, String estado) {
        comprobarDisponibilidad();
        return solicitudes.stream()
                .filter(solicitud -> solicitud.getDniPaciente().equals(dniPaciente)
                        && Objects.equals(solicitud.getEstado(), estado))
                .map(SolicitudPrueba::new)
                .toList();
    }

    @Override
    public List<SolicitudPrueba> consultarPendientes() {
        comprobarDisponibilidad();
        return solicitudes.stream()
                .filter(solicitud -> SolicitudPrueba.PENDIENTE_CITACION.equals(solicitud.getEstado()))
                .map(SolicitudPrueba::new)
                .toList();
    }

    private void comprobarDisponibilidad() {
        if (simularFallo) {
            throw new IllegalStateException("Repositorio de solicitudes no disponible.");
        }
    }
}
