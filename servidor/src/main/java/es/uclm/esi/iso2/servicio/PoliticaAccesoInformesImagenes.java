package es.uclm.esi.iso2.servicio;

import java.util.Objects;

import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.integracion.DirectorioMedicoCu09;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;

final class PoliticaAccesoInformesImagenes {
    enum Permiso { DENEGADO, CONSULTA, CREACION }

    private final RepositorioSolicitudes solicitudes;
    private final DirectorioMedicoCu09 directorio;

    PoliticaAccesoInformesImagenes(RepositorioSolicitudes solicitudes, DirectorioMedicoCu09 directorio) {
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.directorio = Objects.requireNonNull(directorio);
    }

    Permiso comprobar(String medico, PruebaRealizada prueba) {
        if (!directorio.acredita(medico) || prueba.getIdCita() == null || prueba.getIdSolicitud() == null
                || prueba.getCodigoTipoPrueba() == null || !directorio.acredita(prueba.getIdMedico())) {
            return Permiso.DENEGADO;
        }
        var solicitud = solicitudes.buscarPorId(prueba.getIdSolicitud());
        if (solicitud == null || !SolicitudPrueba.REALIZADA.equals(solicitud.getEstado())
                || !prueba.getIdSolicitud().equals(solicitud.getIdSolicitud())
                || !prueba.getDniPaciente().equals(solicitud.getDniPaciente())
                || !prueba.getCodigoTipoPrueba().equals(solicitud.getCodigoTipoPrueba())
                || !directorio.acredita(solicitud.getIdMedico())) {
            return Permiso.DENEGADO;
        }
        if (medico.equals(prueba.getIdMedico())) {
            return Permiso.CREACION;
        }
        return medico.equals(solicitud.getIdMedico()) ? Permiso.CONSULTA : Permiso.DENEGADO;
    }
}
