package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;

/** Lógica de la lista de espera y delegación de citación en CU13. */
public final class ServicioListasEspera {

    private static final Comparator<SolicitudPrueba> ORDEN_LISTA_ESPERA =
            Comparator.comparing(SolicitudPrueba::getPrioridad)
                    .thenComparing(SolicitudPrueba::getFechaSolicitud);

    private final RepositorioSolicitudes repositorio;
    private final GestionCitasAdministrativo gestionCitas;

    public ServicioListasEspera(RepositorioSolicitudes repositorio, GestionCitasAdministrativo gestionCitas) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio de solicitudes es obligatorio.");
        this.gestionCitas = Objects.requireNonNull(gestionCitas, "La gestión administrativa de citas es obligatoria.");
    }

    public List<SolicitudPrueba> consultarListaEspera() {
        List<SolicitudPrueba> pendientes = repositorio.consultarPendientes();
        if (pendientes == null) {
            throw new IllegalStateException("El repositorio no devolvió la lista de solicitudes pendientes.");
        }
        return pendientes.stream().sorted(ORDEN_LISTA_ESPERA).toList();
    }

    public void cambiarPrioridad(String idSolicitud, Prioridad prioridad) {
        validarIdentificador(idSolicitud);
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria.");
        }

        synchronized (repositorio) {
            SolicitudPrueba solicitud = repositorio.buscarPorId(idSolicitud);
            if (solicitud == null || !SolicitudPrueba.PENDIENTE_CITACION.equals(solicitud.getEstado())) {
                throw new IllegalArgumentException(
                        "La solicitud debe existir y estar pendiente de citación.");
            }
            solicitud.cambiarPrioridad(prioridad);
            repositorio.actualizar(solicitud);
        }
    }

    public List<HuecoAgenda> consultarHuecosDisponibles(String idMedico, LocalDate fecha) {
        return gestionCitas.consultarHuecosDisponibles(idMedico, fecha);
    }

    public Cita asignarHueco(String idSolicitud, String idHueco) {
        return gestionCitas.asignarCita(idSolicitud, idHueco);
    }

    private static void validarIdentificador(String idSolicitud) {
        if (idSolicitud == null || idSolicitud.isBlank()) {
            throw new IllegalArgumentException("El identificador de solicitud es obligatorio.");
        }
    }
}
