package es.uclm.esi.iso2.persistencia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import es.uclm.esi.iso2.modelo.SolicitudPrueba;

/** Persistencia compartida por el registro médico y la citación administrativa. */
public class RepositorioSolicitudesEnMemoria implements RepositorioSolicitudes {

    private final Map<String, SolicitudPrueba> solicitudes = new LinkedHashMap<>();
    private final RepositorioPacientes pacientes;
    private final Predicate<String> catalogoTiposPrueba;

    public RepositorioSolicitudesEnMemoria(RepositorioPacientes pacientes, Predicate<String> catalogoTiposPrueba) {
        this.pacientes = Objects.requireNonNull(pacientes);
        this.catalogoTiposPrueba = Objects.requireNonNull(catalogoTiposPrueba);
    }

    @Override
    public boolean existePaciente(String dniPaciente) {
        return pacientes.existePorDni(dniPaciente);
    }

    @Override
    public boolean existeTipoPrueba(String codigoTipoPrueba) {
        return catalogoTiposPrueba.test(codigoTipoPrueba);
    }

    @Override
    public synchronized boolean existeSolicitud(String idSolicitud) {
        return solicitudes.containsKey(idSolicitud);
    }

    @Override
    public synchronized SolicitudPrueba buscarPorId(String idSolicitud) {
        SolicitudPrueba solicitud = solicitudes.get(idSolicitud);
        return solicitud == null ? null : new SolicitudPrueba(solicitud);
    }

    @Override
    public synchronized SolicitudPrueba guardar(SolicitudPrueba solicitud) {
        String id = solicitud.getIdSolicitud();
        if (id == null || id.isBlank() || solicitudes.containsKey(id)) {
            throw new IllegalArgumentException("La solicitud debe tener un identificador nuevo y válido.");
        }
        solicitudes.put(id, new SolicitudPrueba(solicitud));
        return new SolicitudPrueba(solicitud);
    }

    @Override
    public synchronized void actualizar(SolicitudPrueba solicitud) {
        if (solicitudes.replace(solicitud.getIdSolicitud(), new SolicitudPrueba(solicitud)) == null) {
            throw new IllegalArgumentException("La solicitud no existe.");
        }
    }

    @Override
    public synchronized List<SolicitudPrueba> consultarPorMedico(String idMedico) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.getIdMedico().equals(idMedico))
                .map(SolicitudPrueba::new)
                .toList();
    }

    @Override
    public synchronized List<SolicitudPrueba> consultarPorPacienteYEstado(String dniPaciente, String estado) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.getDniPaciente().equals(dniPaciente)
                        && Objects.equals(solicitud.getEstado(), estado))
                .map(SolicitudPrueba::new)
                .toList();
    }

    @Override
    public synchronized List<SolicitudPrueba> consultarPendientes() {
        return solicitudes.values().stream()
                .filter(solicitud -> SolicitudPrueba.PENDIENTE_CITACION.equals(solicitud.getEstado()))
                .map(SolicitudPrueba::new)
                .toList();
    }

    public synchronized List<SolicitudPrueba> listarSolicitudes() {
        return solicitudes.values().stream().map(SolicitudPrueba::new).toList();
    }

    /** Restaura una solicitud existente si falla una escritura coordinada. */
    public final synchronized void restaurar(SolicitudPrueba original) {
        solicitudes.put(original.getIdSolicitud(), new SolicitudPrueba(original));
    }
}
