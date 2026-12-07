package es.uclm.esi.iso2.servicio;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

/** Coordina las escrituras de citación y realización sobre los almacenes compartidos. */
public final class OperacionesCitas {

    private final RepositorioCitas citas;
    private final RepositorioSolicitudesEnMemoria solicitudes;
    private final RepositorioAgendasMedicos agendas;

    public OperacionesCitas(RepositorioCitas citas, RepositorioSolicitudesEnMemoria solicitudes,
            RepositorioAgendasMedicos agendas) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio.");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio.");
        this.agendas = Objects.requireNonNull(agendas, "El repositorio de agendas es obligatorio.");
    }

    RepositorioCitas citas() {
        return citas;
    }

    RepositorioSolicitudesEnMemoria solicitudes() {
        return solicitudes;
    }

    RepositorioAgendasMedicos agendas() {
        return agendas;
    }

    boolean actualizarCitaPaciente(String dni, String idCita, Predicate<EstadoCita> permite,
            Consumer<Cita> modificar) {
        synchronized (citas) {
            Cita original = buscarCitaPropia(dni, idCita);
            if (original == null || !permite.test(original.getEstado())) {
                return false;
            }
            var actualizada = new Cita(original);
            modificar.accept(actualizada);
            guardarCambios(original, actualizada, null, null);
            return true;
        }
    }

    boolean cancelarPaciente(String dni, String idCita) {
        return coordinar(() -> {
            Cita original = buscarCitaPropia(dni, idCita);
            if (original == null || esTerminal(original)) {
                return false;
            }
            cancelar(original);
            return true;
        });
    }

    Cita cancelarAdministrativa(String idCita) {
        return coordinar(() -> cancelar(buscarCitaModificable(idCita)));
    }

    private Cita cancelar(Cita original) {
        var cancelada = new Cita(original);
        cancelada.setEstado(EstadoCita.CANCELADA);
        if (original.getIdSolicitud() == null) {
            guardarCambios(original, cancelada, null, null);
        } else {
            SolicitudPrueba solicitud = buscarSolicitudCitada(original);
            HuecoAgenda origen = buscarHuecoDeLaCita(original);
            guardarCambios(original, cancelada, solicitud, SolicitudPrueba.PENDIENTE_CITACION,
                    cambiarHueco(origen, EstadoHueco.DISPONIBLE, null));
        }
        return cancelada;
    }

    private Cita buscarCitaPropia(String dni, String idCita) {
        Cita cita = citas.buscarPorId(idCita);
        return cita != null && dni.equals(cita.getDniPaciente()) ? cita : null;
    }

    private static boolean esTerminal(Cita cita) {
        return cita.getEstado() == EstadoCita.REALIZADA || cita.getEstado() == EstadoCita.CANCELADA;
    }

    <T> T coordinar(Supplier<T> operacion) {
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

    <T> T coordinarRealizacion(RepositorioPruebasRealizadas realizaciones, Supplier<T> operacion) {
        return coordinar(() -> {
            synchronized (realizaciones) {
                return operacion.get();
            }
        });
    }

    /** Se invoca con los cuatro monitores adquiridos y con la ausencia de realización verificada. */
    void guardarRealizacion(Cita original, Cita realizada, SolicitudPrueba solicitudOriginal,
            SolicitudPrueba solicitudRealizada, PruebaRealizada prueba, RepositorioPruebasRealizadas realizaciones) {
        try {
            citas.guardar(realizada);
            solicitudes.actualizar(solicitudRealizada);
            realizaciones.insertar(prueba);
        } catch (RuntimeException fallo) {
            realizaciones.restaurarAusencia(prueba.getIdCita(), prueba.getIdPrueba());
            solicitudes.restaurar(solicitudOriginal);
            citas.restaurar(original.getIdCita(), original);
            throw new IllegalStateException("No fue posible guardar la realización de la prueba.", fallo);
        }
    }

    void guardarCambios(Cita original, Cita nueva, SolicitudPrueba solicitudOriginal,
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

    Cita buscarCitaModificable(String idCita) {
        Cita cita = citas.buscarPorId(idCita);
        if (cita == null) {
            throw new IllegalArgumentException("La cita no existe.");
        }
        if (esTerminal(cita)) {
            throw new IllegalArgumentException("La cita realizada o cancelada no admite modificaciones.");
        }
        if (cita.getIdSolicitud() == null || cita.getIdHueco() == null) {
            throw new IllegalArgumentException("La cita carece de solicitud o hueco asociado.");
        }
        return cita;
    }

    SolicitudPrueba buscarSolicitudCitada(Cita cita) {
        SolicitudPrueba solicitud = solicitudes.buscarPorId(cita.getIdSolicitud());
        if (solicitud == null || !SolicitudPrueba.CITADA.equals(solicitud.getEstado())
                || !cita.getDniPaciente().equals(solicitud.getDniPaciente())) {
            throw new IllegalStateException("La solicitud asociada a la cita no es coherente.");
        }
        return solicitud;
    }

    HuecoAgenda buscarHuecoDeLaCita(Cita cita) {
        HuecoAgenda hueco = agendas.buscarPorId(cita.getIdHueco());
        if (hueco == null || hueco.getEstado() != EstadoHueco.OCUPADO
                || !cita.getIdCita().equals(hueco.getIdCitaAsociada())) {
            throw new IllegalStateException("El hueco de origen no está ocupado por la cita.");
        }
        return new HuecoAgenda(hueco);
    }

    static CambioHueco cambiarHueco(HuecoAgenda original, EstadoHueco estado, String idCita) {
        var actualizado = new HuecoAgenda(original);
        actualizado.setEstado(estado);
        actualizado.setIdCitaAsociada(idCita);
        return new CambioHueco(original, actualizado);
    }

    record CambioHueco(HuecoAgenda original, HuecoAgenda actualizado) {
    }
}
