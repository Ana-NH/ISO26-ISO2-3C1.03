package es.uclm.esi.iso2;

import java.util.Map;

/**
 * Contrato legado conservado temporalmente para compilar las pruebas anteriores de CU20.
 */
public interface IntegracionHospitalaria {

    void registrarIntegracion(TipoSistemaHospitalario tipo);

    Map<TipoSistemaHospitalario, EstadoIntegracion> listarIntegraciones();

    EstadoIntegracion consultarEstado(TipoSistemaHospitalario tipo);

    void habilitarIntegracion(TipoSistemaHospitalario tipo);

    void deshabilitarIntegracion(TipoSistemaHospitalario tipo);

    boolean probarConexion(TipoSistemaHospitalario tipo);
}
