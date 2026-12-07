package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Piloto histórico conservado para la regresión de D-0011.
 * Sus reglas pertenecen al piloto. El comportamiento funcional de CU01 se
 * verifica sobre el servicio real y sus repositorios compartidos.
 */
public class GestionCitasPacienteMock implements GestionCitasPaciente {

    private final List<Cita> citas;

    public GestionCitasPacienteMock() {
        citas = new ArrayList<>();
        citas.add(new Cita(
                "CITA-001",
                "12345678A",
                LocalDateTime.of(2026, 1, 15, 10, 30),
                "Radiografía"));
        citas.add(new Cita(
                "CITA-002",
                "12345678A",
                LocalDateTime.of(2026, 2, 20, 12, 0),
                "Resonancia magnética"));
        citas.add(new Cita(
                "CITA-003",
                "99999999X",
                LocalDateTime.of(2026, 3, 10, 9, 15),
                "Análisis de sangre"));
    }

    @Override
    public List<Cita> consultarCitas(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");

        return citas.stream()
                .filter(cita -> cita.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    @Override
    public boolean confirmarCita(String dniPaciente, String idCita) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idCita, "idCita");

        Cita cita = buscarCita(dniPaciente, idCita);
        if (cita == null) {
            return false;
        }
        cita.setEstado(EstadoCita.CONFIRMADA);
        return true;
    }

    @Override
    public boolean solicitarCambioCita(String dniPaciente, String idCita, String motivo) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idCita, "idCita");
        validarObligatorio(motivo, "motivo");

        Cita cita = buscarCita(dniPaciente, idCita);
        if (cita == null) {
            return false;
        }
        cita.setEstado(EstadoCita.CAMBIO_SOLICITADO);
        return true;
    }

    @Override
    public boolean cancelarCita(String dniPaciente, String idCita) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idCita, "idCita");

        Cita cita = buscarCita(dniPaciente, idCita);
        if (cita == null) {
            return false;
        }
        cita.setEstado(EstadoCita.CANCELADA);
        return true;
    }

    private Cita buscarCita(String dniPaciente, String idCita) {
        return citas.stream()
                .filter(cita -> cita.getIdCita().equals(idCita)
                        && cita.getDniPaciente().equals(dniPaciente))
                .findFirst()
                .orElse(null);
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }
}
