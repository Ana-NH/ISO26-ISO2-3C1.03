package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.OperacionesCitas.cambiarHueco;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

public class GestionCitasAdministrativoImpl implements GestionCitasAdministrativo {

    private final OperacionesCitas operaciones;
    private final RepositorioCitas citas;
    private final RepositorioSolicitudesEnMemoria solicitudes;
    private final RepositorioPacientes pacientes;
    private final RepositorioAgendasMedicos agendas;

    public GestionCitasAdministrativoImpl(RepositorioCitas citas, RepositorioSolicitudesEnMemoria solicitudes,
            RepositorioPacientes pacientes, RepositorioAgendasMedicos agendas) {
        this(new OperacionesCitas(citas, solicitudes, agendas), pacientes);
    }

    public GestionCitasAdministrativoImpl(OperacionesCitas operaciones, RepositorioPacientes pacientes) {
        this.operaciones = Objects.requireNonNull(operaciones);
        this.citas = operaciones.citas();
        this.solicitudes = operaciones.solicitudes();
        this.pacientes = Objects.requireNonNull(pacientes, "El repositorio de pacientes es obligatorio.");
        this.agendas = operaciones.agendas();
    }

    @Override
    public List<SolicitudPrueba> consultarSolicitudesPendientes(String dniPaciente) {
        validarId(dniPaciente, "paciente (DNI)");
        return solicitudes.consultarPorPacienteYEstado(dniPaciente, SolicitudPrueba.PENDIENTE_CITACION);
    }

    @Override
    public List<Cita> consultarCitasPorPaciente(String dniPaciente) {
        validarId(dniPaciente, "paciente (DNI)");
        return citas.consultarPorPaciente(dniPaciente);
    }

    @Override
    public List<HuecoAgenda> consultarHuecosDisponibles(String idMedico, LocalDate fecha) {
        validarId(idMedico, "médico");
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria.");
        }
        return agendas.consultarPorMedicoYFecha(idMedico, fecha).stream()
                .filter(GestionCitasAdministrativoImpl::estaDisponible)
                .toList();
    }

    @Override
    public Cita asignarCita(String idSolicitud, String idHueco) {
        validarId(idSolicitud, "solicitud");
        validarId(idHueco, "hueco");

        return operaciones.coordinar(() -> {
            SolicitudPrueba solicitud = solicitudes.buscarPorId(idSolicitud);
            if (solicitud == null || !SolicitudPrueba.PENDIENTE_CITACION.equals(solicitud.getEstado())) {
                throw new IllegalArgumentException("La solicitud debe existir y estar pendiente de citación.");
            }
            if (citas.existeNoCanceladaPorSolicitud(idSolicitud)) {
                throw new IllegalArgumentException("La solicitud ya tiene una cita no cancelada.");
            }
            exigirPacienteActivo(solicitud.getDniPaciente());
            HuecoAgenda destino = buscarHuecoDisponible(idHueco);
            var cita = new Cita(generarIdCita(), solicitud.getDniPaciente(), fechaDelHueco(destino),
                    solicitud.getCodigoTipoPrueba(), idSolicitud, idHueco);

            operaciones.guardarCambios(null, cita, solicitud, SolicitudPrueba.CITADA,
                    cambiarHueco(destino, EstadoHueco.OCUPADO, cita.getIdCita()));
            return cita;
        });
    }

    @Override
    public Cita reprogramarCita(String idCita, String idNuevoHueco) {
        validarId(idCita, "cita");
        validarId(idNuevoHueco, "hueco de destino");

        return operaciones.coordinar(() -> {
            Cita original = operaciones.buscarCitaModificable(idCita);
            if (idNuevoHueco.equals(original.getIdHueco())) {
                throw new IllegalArgumentException("El hueco de destino debe ser distinto del actual.");
            }
            operaciones.buscarSolicitudCitada(original);
            exigirPacienteActivo(original.getDniPaciente());
            HuecoAgenda origen = operaciones.buscarHuecoDeLaCita(original);
            HuecoAgenda destino = buscarHuecoDisponible(idNuevoHueco);
            var reprogramada = new Cita(idCita, original.getDniPaciente(), fechaDelHueco(destino),
                    original.getTipoPrueba(), original.getIdSolicitud(), idNuevoHueco);

            operaciones.guardarCambios(original, reprogramada, null, null,
                    cambiarHueco(origen, EstadoHueco.DISPONIBLE, null),
                    cambiarHueco(destino, EstadoHueco.OCUPADO, idCita));
            return reprogramada;
        });
    }

    @Override
    public Cita cancelarCita(String idCita) {
        validarId(idCita, "cita");

        return operaciones.cancelarAdministrativa(idCita);
    }

    private void exigirPacienteActivo(String dniPaciente) {
        var paciente = pacientes.buscarPorDni(dniPaciente);
        if (paciente == null || !paciente.isActivo()) {
            throw new IllegalArgumentException("El paciente debe existir y estar activo.");
        }
    }

    private HuecoAgenda buscarHuecoDisponible(String idHueco) {
        HuecoAgenda hueco = agendas.buscarPorId(idHueco);
        if (!estaDisponible(hueco)) {
            throw new IllegalArgumentException("El hueco debe existir y estar disponible sin cita asociada.");
        }
        return new HuecoAgenda(hueco);
    }

    private static boolean estaDisponible(HuecoAgenda hueco) {
        return hueco != null && hueco.getEstado() == EstadoHueco.DISPONIBLE && hueco.getIdCitaAsociada() == null;
    }

    private String generarIdCita() {
        String id;
        do {
            id = "CITA-" + UUID.randomUUID();
        } while (citas.buscarPorId(id) != null);
        return id;
    }

    private static LocalDateTime fechaDelHueco(HuecoAgenda hueco) {
        return LocalDateTime.of(hueco.getFecha(), hueco.getHoraInicio());
    }

    private static void validarId(String id, String entidad) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador de " + entidad + " es obligatorio.");
        }
    }

}
