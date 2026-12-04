
package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;

/**
 * Implementación real del servicio de gestión de agendas
 * diarias de los médicos (CU14).
 */
public class GestionAgendasMedicosImpl implements GestionAgendasMedicos {

    private final RepositorioAgendasMedicos repositorio;

    public GestionAgendasMedicosImpl(RepositorioAgendasMedicos repositorio) {
        this.repositorio = Objects.requireNonNull(
                repositorio, "El repositorio no puede ser nulo.");
    }

    @Override
    public List<HuecoAgenda> consultarAgendaDiaria(
            String idMedico, LocalDate fecha) {

        if (idMedico == null || idMedico.isBlank() || fecha == null) {
            throw new IllegalArgumentException(
                    "El identificador del médico y la fecha son obligatorios.");
        }

        synchronized (repositorio) {
            return repositorio.consultarPorMedicoYFecha(idMedico, fecha).stream()
                    .map(HuecoAgenda::new)
                    .collect(Collectors.toCollection(ArrayList::new));
        }
    }

    @Override
    public HuecoAgenda habilitarHuecoAgenda(
            String idMedico, LocalDate fecha,
            LocalTime horaInicio, LocalTime horaFin) {

        if (idMedico == null || idMedico.isBlank()
                || fecha == null || horaInicio == null || horaFin == null) {
            throw new IllegalArgumentException(
                    "Los datos del hueco son obligatorios.");
        }

        if (!horaFin.isAfter(horaInicio)) {
            throw new IllegalArgumentException(
                    "La hora de fin debe ser posterior a la hora de inicio.");
        }

        synchronized (repositorio) {
            List<HuecoAgenda> agenda = repositorio.consultarPorMedicoYFecha(idMedico, fecha);

            for (HuecoAgenda hueco : agenda) {
                if (horaInicio.isBefore(hueco.getHoraFin())
                        && horaFin.isAfter(hueco.getHoraInicio())) {
                    throw new IllegalArgumentException(
                            "El hueco se solapa con otro existente.");
                }
            }

            HuecoAgenda nuevoHueco = new HuecoAgenda(
                    generarIdHueco(), idMedico, fecha, horaInicio, horaFin);
            repositorio.guardar(new HuecoAgenda(nuevoHueco));
            return nuevoHueco;
        }
    }

    @Override
    public boolean bloquearHuecoAgenda(String idHueco, String motivo) {

        if (idHueco == null || idHueco.isBlank()
                || motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador del hueco y el motivo son obligatorios.");
        }

        synchronized (repositorio) {
            HuecoAgenda hueco = new HuecoAgenda(buscarHueco(idHueco));
            if (hueco.getEstado() == EstadoHueco.OCUPADO) {
                throw new IllegalArgumentException(
                        "No se puede bloquear un hueco ocupado.");
            }
            hueco.setEstado(EstadoHueco.BLOQUEADO);
            repositorio.guardar(hueco);
            return true;
        }
    }

    @Override
    public boolean desbloquearHuecoAgenda(String idHueco) {

        if (idHueco == null || idHueco.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador del hueco es obligatorio.");
        }

        synchronized (repositorio) {
            HuecoAgenda hueco = new HuecoAgenda(buscarHueco(idHueco));
            if (hueco.getEstado() != EstadoHueco.BLOQUEADO) {
                throw new IllegalArgumentException(
                        "Solo se pueden desbloquear huecos bloqueados.");
            }
            hueco.setEstado(EstadoHueco.DISPONIBLE);
            repositorio.guardar(hueco);
            return true;
        }
    }

    private HuecoAgenda buscarHueco(String idHueco) {

        HuecoAgenda hueco = repositorio.buscarPorId(idHueco);

        if (hueco == null) {
            throw new IllegalArgumentException(
                    "No existe ningún hueco con ese identificador.");
        }

        return hueco;
    }

    private String generarIdHueco() {

        String idHueco;

        do {
            idHueco = "H-" + UUID.randomUUID().toString().substring(0, 6);
        } while (repositorio.existePorId(idHueco));

        return idHueco;
    }
}
