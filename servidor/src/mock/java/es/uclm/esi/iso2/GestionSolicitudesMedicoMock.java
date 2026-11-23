package es.uclm.esi.iso2;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class GestionSolicitudesMedicoMock implements GestionSolicitudesMedico {

    private final List<SolicitudPrueba> solicitudes;
    private final Set<String> pacientesExistentes;
    private final Set<String> tiposPruebaExistentes;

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
    }

    @Override
    public SolicitudPrueba solicitarPruebaDiagnostica(
            String dniPaciente,
            String idMedico,
            String codigoTipoPrueba,
            String indicacionClinica,
            String justificacion,
            Prioridad prioridad) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idMedico, "idMedico");
        validarObligatorio(codigoTipoPrueba, "codigoTipoPrueba");
        validarObligatorio(indicacionClinica, "indicacionClinica");
        validarObligatorio(justificacion, "justificacion");
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad no puede ser nula.");
        }
        if (!pacientesExistentes.contains(dniPaciente)) {
            throw new IllegalArgumentException("El paciente no existe en el sistema.");
        }
        if (!tiposPruebaExistentes.contains(codigoTipoPrueba)) {
            throw new IllegalArgumentException("El tipo de prueba no existe en el sistema.");
        }

        SolicitudPrueba solicitud = new SolicitudPrueba(
                "SOL-" + UUID.randomUUID(),
                dniPaciente,
                idMedico,
                codigoTipoPrueba,
                indicacionClinica,
                justificacion,
                prioridad);
        solicitudes.add(solicitud);
        return solicitud;
    }

    @Override
    public List<SolicitudPrueba> consultarSolicitudesPorMedico(String idMedico) {
        validarObligatorio(idMedico, "idMedico");

        return solicitudes.stream()
                .filter(solicitud -> solicitud.getIdMedico().equals(idMedico))
                .toList();
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco.");
        }
    }
}
