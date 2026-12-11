package es.uclm.esi.iso2.servicio;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;
import java.util.List;
import java.util.UUID;

public class ServicioSolicitudesMedico implements GestionSolicitudesMedico {

    private final RepositorioSolicitudes repositorio;

    public ServicioSolicitudesMedico(RepositorioSolicitudes repositorio) {
        if (repositorio == null) {
            throw new IllegalArgumentException("El repositorio de solicitudes es obligatorio.");
        }
        this.repositorio = repositorio;
    }

    @Override
    public SolicitudPrueba solicitarPruebaDiagnostica(
            String dniPaciente,
            String idMedico,
            String codigoTipoPrueba,
            String indicacionClinica,
            String justificacion,
            Prioridad prioridad) {
        validarDatosSolicitud(dniPaciente, idMedico, codigoTipoPrueba, indicacionClinica, justificacion, prioridad);

        try {
            validarReferenciasSolicitud(dniPaciente, codigoTipoPrueba);
            return guardarNuevaSolicitud(generarIdSolicitud(), dniPaciente, idMedico, codigoTipoPrueba,
                    indicacionClinica, justificacion, prioridad);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new IllegalStateException("No fue posible registrar la solicitud de prueba.", ex);
        }
    }

    SolicitudPrueba registrarORecuperarSolicitud(String idSolicitud, String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion, Prioridad prioridad) {
        return registrarORecuperarConResultado(idSolicitud, dniPaciente, idMedico, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad).solicitud();
    }

    ResultadoEmision registrarORecuperarConResultado(String idSolicitud, String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion, Prioridad prioridad) {
        return registrarORecuperarConResultado(idSolicitud, dniPaciente, idMedico, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad, null);
    }

    ResultadoEmision registrarORecuperarConResultado(String idSolicitud, String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion, Prioridad prioridad,
            Runnable antesDeGuardar) {
        validarObligatorio(idSolicitud, "idSolicitud");
        synchronized (repositorio) {
            SolicitudPrueba existente = repositorio.buscarPorId(idSolicitud);
            if (existente != null) {
                if (!existente.getDniPaciente().equals(dniPaciente)
                        || !existente.getIdMedico().equals(idMedico)
                        || !existente.getCodigoTipoPrueba().equals(codigoTipoPrueba)
                        || !existente.getIndicacionClinica().equals(indicacionClinica)
                        || !existente.getJustificacion().equals(justificacion)) {
                    throw new IllegalArgumentException("El identificador corresponde a otra solicitud de prueba.");
                }
                return new ResultadoEmision(existente, false);
            }
            validarDatosSolicitud(dniPaciente, idMedico, codigoTipoPrueba, indicacionClinica, justificacion, prioridad);
            validarReferenciasSolicitud(dniPaciente, codigoTipoPrueba);
            return new ResultadoEmision(guardarNuevaSolicitud(idSolicitud, dniPaciente, idMedico, codigoTipoPrueba,
                    indicacionClinica, justificacion, prioridad, antesDeGuardar), true);
        }
    }

    record ResultadoEmision(SolicitudPrueba solicitud, boolean creada) {
    }

    @Override
    public List<SolicitudPrueba> consultarSolicitudesPorMedico(String idMedico) {
        validarObligatorio(idMedico, "idMedico");

        try {
            List<SolicitudPrueba> solicitudes = repositorio.consultarPorMedico(idMedico);
            if (solicitudes == null) {
                throw new IllegalStateException("El repositorio no devolvió una lista de solicitudes.");
            }
            return solicitudes;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "No fue posible consultar las solicitudes del médico.", ex);
        }
    }

    private void validarDatosSolicitud(String dniPaciente, String idMedico, String codigoTipoPrueba,
            String indicacionClinica, String justificacion, Prioridad prioridad) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idMedico, "idMedico");
        validarObligatorio(codigoTipoPrueba, "codigoTipoPrueba");
        validarObligatorio(indicacionClinica, "indicacionClinica");
        validarObligatorio(justificacion, "justificacion");
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad no puede ser nula.");
        }
    }

    private void validarReferenciasSolicitud(String dniPaciente, String codigoTipoPrueba) {
        if (!repositorio.existePaciente(dniPaciente)) {
            throw new IllegalArgumentException("El paciente no existe en el sistema.");
        }
        if (!repositorio.existeTipoPrueba(codigoTipoPrueba)) {
            throw new IllegalArgumentException("El tipo de prueba no existe en el sistema.");
        }
    }

    private SolicitudPrueba guardarNuevaSolicitud(String idSolicitud, String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion, Prioridad prioridad) {
        return guardarNuevaSolicitud(idSolicitud, dniPaciente, idMedico, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad, null);
    }

    private SolicitudPrueba guardarNuevaSolicitud(String idSolicitud, String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion, Prioridad prioridad,
            Runnable antesDeGuardar) {
        SolicitudPrueba solicitud = new SolicitudPrueba(idSolicitud, dniPaciente, idMedico,
                codigoTipoPrueba, indicacionClinica, justificacion, prioridad);
        if (antesDeGuardar != null) {
            antesDeGuardar.run();
        }
        SolicitudPrueba guardada = repositorio.guardar(solicitud);
        if (guardada == null) {
            throw new IllegalStateException("El repositorio no devolvió la solicitud registrada.");
        }
        return guardada;
    }

    private String generarIdSolicitud() {
        String idSolicitud;
        do {
            idSolicitud = "SOL-" + UUID.randomUUID();
        } while (repositorio.existeSolicitud(idSolicitud));
        return idSolicitud;
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco.");
        }
    }
}
