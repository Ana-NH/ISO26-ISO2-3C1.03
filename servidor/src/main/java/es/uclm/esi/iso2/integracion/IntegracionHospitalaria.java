package es.uclm.esi.iso2.integracion;

import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;

/**
 * Puerto para comunicarse con los sistemas hospitalarios externos.
 * Las implementaciones deben informar los fallos de comunicación mediante el resultado.
 */
public interface IntegracionHospitalaria {

    ResultadoIntegracion verificarConexion(ConfiguracionIntegracion config);

    ResultadoIntegracion sincronizarDatos(ConfiguracionIntegracion config, String referenciaDatos);
}
