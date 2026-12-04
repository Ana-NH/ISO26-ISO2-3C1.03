package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

public class GestionCitasAdministrativoImpl implements GestionCitasAdministrativo {

    private final RepositorioCitas citas;
    private final RepositorioSolicitudesEnMemoria solicitudes;
    private final RepositorioPacientes pacientes;
    private final RepositorioAgendasMedicos agendas;

    public GestionCitasAdministrativoImpl(RepositorioCitas citas, RepositorioSolicitudesEnMemoria solicitudes,
            RepositorioPacientes pacientes, RepositorioAgendasMedicos agendas) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio.");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio.");
        this.pacientes = Objects.requireNonNull(pacientes, "El repositorio de pacientes es obligatorio.");
        this.agendas = Objects.requireNonNull(agendas, "El repositorio de agendas es obligatorio.");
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

        return coordinar(() -> {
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

            guardarCambios(null, cita, solicitud, SolicitudPrueba.CITADA,
                    cambiarHueco(destino, EstadoHueco.OCUPADO, cita.getIdCita()));
            return cita;
        });
    }

    @Override
    public Cita reprogramarCita(String idCita, String idNuevoHueco) {
        validarId(idCita, "cita");
        validarId(idNuevoHueco, "hueco de destino");

        return coordinar(() -> {
            Cita original = buscarCitaModificable(idCita);
            if (idNuevoHueco.equals(original.getIdHueco())) {
                throw new IllegalArgumentException("El hueco de destino debe ser distinto del actual.");
            }
            buscarSolicitudCitada(original);
            exigirPacienteActivo(original.getDniPaciente());
            HuecoAgenda origen = buscarHuecoDeLaCita(original);
            HuecoAgenda destino = buscarHuecoDisponible(idNuevoHueco);
            var reprogramada = new Cita(idCita, original.getDniPaciente(), fechaDelHueco(destino),
                    original.getTipoPrueba(), original.getIdSolicitud(), idNuevoHueco);

            guardarCambios(original, reprogramada, null, null,
                    cambiarHueco(origen, EstadoHueco.DISPONIBLE, null),
                    cambiarHueco(destino, EstadoHueco.OCUPADO, idCita));
            return reprogramada;
        });
    }

    @Override
    public Cita cancelarCita(String idCita) {
        validarId(idCita, "cita");

        return coordinar(() -> {
            Cita original = buscarCitaModificable(idCita);
            SolicitudPrueba solicitud = buscarSolicitudCitada(original);
            HuecoAgenda origen = buscarHuecoDeLaCita(original);
            var cancelada = new Cita(original);
            cancelada.setEstado(EstadoCita.CANCELADA);

            guardarCambios(original, cancelada, solicitud, SolicitudPrueba.PENDIENTE_CITACION,
                    cambiarHueco(origen, EstadoHueco.DISPONIBLE, null));
            return cancelada;
        });
    }

    private Cita coordinar(Supplier<Cita> operacion) {
        // Orden fijo. CU14 toma el monitor de agendas y CU06 toma el de solicitudes
        // en cada acceso a su almacén. CU12 no participa en esta sección crítica.
        synchronized (agendas) {
            synchronized (solicitudes) {
                synchronized (citas) {
                    return operacion.get();
                }
            }
        }
    }

    private void guardarCambios(Cita original, Cita nueva, SolicitudPrueba solicitudOriginal,
            String nuevoEstadoSolicitud, CambioHueco... cambios) {
        SolicitudPrueba solicitudActualizada = null;
        if (solicitudOriginal != null) {
            solicitudActualizada = new SolicitudPrueba(solicitudOriginal);
            solicitudActualizada.setEstado(nuevoEstadoSolicitud);
        }

        try {
            citas.guardar(nueva);
            if (solicitudActualizada != null) {
                solicitudes.actualizar(solicitudActualizada);
            }
            for (CambioHueco cambio : cambios) {
                agendas.guardar(cambio.actualizado());
            }
        } catch (RuntimeException fallo) {
            // Las restauraciones escriben directamente en los almacenes en memoria.
            for (CambioHueco cambio : cambios) {
                agendas.restaurar(cambio.original());
            }
            if (solicitudOriginal != null) {
                solicitudes.restaurar(solicitudOriginal);
            }
            citas.restaurar(nueva.getIdCita(), original);
            throw new IllegalStateException("No fue posible guardar los cambios de citación.", fallo);
        }
    }

    private Cita buscarCitaModificable(String idCita) {
        Cita cita = citas.buscarPorId(idCita);
        if (cita == null) {
            throw new IllegalArgumentException("La cita no existe.");
        }
        if (cita.getEstado() == EstadoCita.REALIZADA || cita.getEstado() == EstadoCita.CANCELADA) {
            throw new IllegalArgumentException("La cita realizada o cancelada no admite modificaciones.");
        }
        if (cita.getIdSolicitud() == null || cita.getIdHueco() == null) {
            throw new IllegalArgumentException("La cita carece de solicitud o hueco asociado.");
        }
        return cita;
    }

    private SolicitudPrueba buscarSolicitudCitada(Cita cita) {
        SolicitudPrueba solicitud = solicitudes.buscarPorId(cita.getIdSolicitud());
        if (solicitud == null || !SolicitudPrueba.CITADA.equals(solicitud.getEstado())
                || !cita.getDniPaciente().equals(solicitud.getDniPaciente())) {
            throw new IllegalStateException("La solicitud asociada a la cita no es coherente.");
        }
        return solicitud;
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

    private HuecoAgenda buscarHuecoDeLaCita(Cita cita) {
        HuecoAgenda hueco = agendas.buscarPorId(cita.getIdHueco());
        if (hueco == null || hueco.getEstado() != EstadoHueco.OCUPADO
                || !cita.getIdCita().equals(hueco.getIdCitaAsociada())) {
            throw new IllegalStateException("El hueco de origen no está ocupado por la cita.");
        }
        return new HuecoAgenda(hueco);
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

    private static CambioHueco cambiarHueco(HuecoAgenda original, EstadoHueco estado, String idCita) {
        var actualizado = new HuecoAgenda(original);
        actualizado.setEstado(estado);
        actualizado.setIdCitaAsociada(idCita);
        return new CambioHueco(original, actualizado);
    }

    private record CambioHueco(HuecoAgenda original, HuecoAgenda actualizado) {
    }
}
