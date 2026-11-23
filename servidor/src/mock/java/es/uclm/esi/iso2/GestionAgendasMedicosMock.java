package es.uclm.esi.iso2;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class GestionAgendasMedicosMock implements GestionAgendasMedicos {

    private final List<HuecoAgenda> baseDatosAgendas = new ArrayList<>();

    public GestionAgendasMedicosMock() {
        // Registros iniciales realistas para pruebas (Decisión D-006)
        LocalDate fechaBase = LocalDate.of(2026, 11, 24);
        HuecoAgenda h1 = new HuecoAgenda("H-001", "MED-101", fechaBase, LocalTime.of(9, 0), LocalTime.of(9, 30));
        HuecoAgenda h2 = new HuecoAgenda("H-002", "MED-101", fechaBase, LocalTime.of(9, 30), LocalTime.of(10, 0));
        h2.setEstado(EstadoHueco.OCUPADO);
        h2.setIdCitaAsociada("CITA-500");

        HuecoAgenda h3 = new HuecoAgenda("H-003", "MED-102", fechaBase, LocalTime.of(10, 0), LocalTime.of(10, 30));

        baseDatosAgendas.add(h1);
        baseDatosAgendas.add(h2);
        baseDatosAgendas.add(h3);
    }

    @Override
    public List<HuecoAgenda> consultarAgendaDiaria(String idMedico, LocalDate fecha) {
        if (idMedico == null || idMedico.isBlank() || fecha == null) {
            throw new IllegalArgumentException("El identificador del médico y la fecha son obligatorios.");
        }
        return baseDatosAgendas.stream()
                .filter(h -> h.getIdMedico().equals(idMedico) && h.getFecha().equals(fecha))
                .collect(Collectors.toList());
    }

    @Override
    public HuecoAgenda habilitarHuecoAgenda(String idMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        if (idMedico == null || idMedico.isBlank() || fecha == null || horaInicio == null || horaFin == null) {
            throw new IllegalArgumentException("Todos los datos del hueco son obligatorios.");
        }
        if (!horaFin.isAfter(horaInicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio.");
        }

        boolean solapado = baseDatosAgendas.stream()
                .filter(h -> h.getIdMedico().equals(idMedico) && h.getFecha().equals(fecha))
                .anyMatch(h -> horaInicio.isBefore(h.getHoraFin()) && horaFin.isAfter(h.getHoraInicio()));

        if (solapado) {
            throw new IllegalArgumentException("El hueco horario se solapa con otro existente en la agenda del médico.");
        }

        String nuevoId = "H-" + UUID.randomUUID().toString().substring(0, 6);
        HuecoAgenda nuevoHueco = new HuecoAgenda(nuevoId, idMedico, fecha, horaInicio, horaFin);
        baseDatosAgendas.add(nuevoHueco);
        return nuevoHueco;
    }

    @Override
    public boolean bloquearHuecoAgenda(String idHueco, String motivo) {
        if (idHueco == null || idHueco.isBlank() || motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debe indicar un hueco válido y un motivo de bloqueo.");
        }
        HuecoAgenda hueco = buscarPorId(idHueco);
        if (EstadoHueco.OCUPADO.equals(hueco.getEstado())) {
            throw new IllegalArgumentException("No se puede bloquear un hueco que ya tiene una cita asignada.");
        }
        hueco.setEstado(EstadoHueco.BLOQUEADO);
        return true;
    }

    @Override
    public boolean desbloquearHuecoAgenda(String idHueco) {
        if (idHueco == null || idHueco.isBlank()) {
            throw new IllegalArgumentException("El identificador del hueco es obligatorio.");
        }
        HuecoAgenda hueco = buscarPorId(idHueco);
        if (!EstadoHueco.BLOQUEADO.equals(hueco.getEstado())) {
            throw new IllegalArgumentException("Solo se pueden desbloquear huecos que estén en estado BLOQUEADO.");
        }
        hueco.setEstado(EstadoHueco.DISPONIBLE);
        return true;
    }

    private HuecoAgenda buscarPorId(String idHueco) {
        return baseDatosAgendas.stream()
                .filter(h -> h.getIdHueco().equals(idHueco))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe ningún hueco con el ID: " + idHueco));
    }
}