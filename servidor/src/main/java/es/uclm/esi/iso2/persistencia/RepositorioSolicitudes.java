package es.uclm.esi.iso2.persistencia;

import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import java.util.List;

public interface RepositorioSolicitudes {

    boolean existePaciente(String dniPaciente);

    boolean existeTipoPrueba(String codigoTipoPrueba);

    boolean existeSolicitud(String idSolicitud);

    SolicitudPrueba buscarPorId(String idSolicitud);

    SolicitudPrueba guardar(SolicitudPrueba solicitud);

    void actualizar(SolicitudPrueba solicitud);

    List<SolicitudPrueba> consultarPorMedico(String idMedico);

    List<SolicitudPrueba> consultarPorPacienteYEstado(String dniPaciente, String estado);

    List<SolicitudPrueba> consultarPendientes();
}
