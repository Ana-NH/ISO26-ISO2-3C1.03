package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.ConfiguracionIntegracionDto;
import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.ResultadoIntegracionDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;
import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstandarInteroperabilidad;
import es.uclm.esi.iso2.modelo.EstadoIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;
import es.uclm.esi.iso2.modelo.TipoSistemaHospitalario;
import es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria;

public final class GestionIntegracionesAdaptador implements GestionIntegraciones {

    private final ServicioIntegracionHospitalaria servicio;

    public GestionIntegracionesAdaptador(ServicioIntegracionHospitalaria servicio) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
    }

    @Override
    public IntegracionDto registrarIntegracion(Rol rolActor, ConfiguracionIntegracionDto configuracion) {
        // Conserva la precedencia de autorización del servicio antes de convertir valores DTO inválidos.
        servicio.consultarIntegraciones(rolActor);
        ConfiguracionIntegracion config = aModelo(configuracion);
        return aDto(servicio.registrarIntegracion(rolActor, config));
    }

    @Override
    public ResultadoIntegracionDto activarYVerificar(Rol rolActor, String idIntegracion) {
        return aDto(servicio.activarYVerificar(rolActor, idIntegracion));
    }

    @Override
    public EstadoIntegracionDto deshabilitarIntegracion(Rol rolActor, String idIntegracion) {
        return aDto(servicio.deshabilitarIntegracion(rolActor, idIntegracion));
    }

    @Override
    public List<IntegracionDto> consultarIntegraciones(Rol rolActor) {
        return List.copyOf(servicio.consultarIntegraciones(rolActor).stream()
                .map(GestionIntegracionesAdaptador::aDto)
                .toList());
    }

    private static ConfiguracionIntegracion aModelo(ConfiguracionIntegracionDto configuracion) {
        Objects.requireNonNull(configuracion, "La configuración no puede ser nula");
        return new ConfiguracionIntegracion(
                configuracion.idIntegracion(),
                aModelo(configuracion.tipoSistema()),
                aModelo(configuracion.estandar()),
                configuracion.endpointUrl());
    }

    private static TipoSistemaHospitalario aModelo(TipoSistemaHospitalarioDto tipoSistema) {
        if (tipoSistema == null) {
            return null;
        }
        return switch (tipoSistema) {
            case SSO -> TipoSistemaHospitalario.SSO;
            case HCE -> TipoSistemaHospitalario.HCE;
            case ADMISION -> TipoSistemaHospitalario.ADMISION;
            case RIS_PACS -> TipoSistemaHospitalario.RIS_PACS;
        };
    }

    private static EstandarInteroperabilidad aModelo(EstandarInteroperabilidadDto estandar) {
        if (estandar == null) {
            return null;
        }
        return switch (estandar) {
            case DICOM -> EstandarInteroperabilidad.DICOM;
            case HL7 -> EstandarInteroperabilidad.HL7;
            case FHIR -> EstandarInteroperabilidad.FHIR;
            case OIDC_SAML -> EstandarInteroperabilidad.OIDC_SAML;
        };
    }

    private static IntegracionDto aDto(ConfiguracionIntegracion configuracion) {
        return new IntegracionDto(
                configuracion.getIdIntegracion(),
                aDto(configuracion.getTipoSistema()),
                aDto(configuracion.getEstandar()),
                configuracion.getEndpointUrl(),
                aDto(configuracion.getEstado()));
    }

    private static ResultadoIntegracionDto aDto(ResultadoIntegracion resultado) {
        return new ResultadoIntegracionDto(
                resultado.isExito(),
                aDto(resultado.getEstado()),
                resultado.getMensaje());
    }

    private static TipoSistemaHospitalarioDto aDto(TipoSistemaHospitalario tipoSistema) {
        return switch (tipoSistema) {
            case SSO -> TipoSistemaHospitalarioDto.SSO;
            case HCE -> TipoSistemaHospitalarioDto.HCE;
            case ADMISION -> TipoSistemaHospitalarioDto.ADMISION;
            case RIS_PACS -> TipoSistemaHospitalarioDto.RIS_PACS;
        };
    }

    private static EstandarInteroperabilidadDto aDto(EstandarInteroperabilidad estandar) {
        return switch (estandar) {
            case DICOM -> EstandarInteroperabilidadDto.DICOM;
            case HL7 -> EstandarInteroperabilidadDto.HL7;
            case FHIR -> EstandarInteroperabilidadDto.FHIR;
            case OIDC_SAML -> EstandarInteroperabilidadDto.OIDC_SAML;
        };
    }

    private static EstadoIntegracionDto aDto(EstadoIntegracion estado) {
        return switch (estado) {
            case PENDIENTE -> EstadoIntegracionDto.PENDIENTE;
            case ACTIVA -> EstadoIntegracionDto.ACTIVA;
            case ERROR_CONEXION -> EstadoIntegracionDto.ERROR_CONEXION;
            case DESHABILITADA -> EstadoIntegracionDto.DESHABILITADA;
        };
    }
}
