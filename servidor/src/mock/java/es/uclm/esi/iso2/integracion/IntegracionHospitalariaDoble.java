package es.uclm.esi.iso2.integracion;

import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstadoIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;

public class IntegracionHospitalariaDoble implements IntegracionHospitalaria {

    private ResultadoIntegracion resultadoVerificacion =
            new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Conexión disponible");
    private ResultadoIntegracion resultadoSincronizacion =
            new ResultadoIntegracion(true, EstadoIntegracion.ACTIVA, "Sincronización completada");
    private int verificaciones;
    private int sincronizaciones;
    private ConfiguracionIntegracion ultimaConfiguracionVerificada;
    private ConfiguracionIntegracion ultimaConfiguracionSincronizada;
    private String ultimaReferenciaDatos;

    public void configurarResultadoVerificacion(ResultadoIntegracion resultado) {
        resultadoVerificacion = resultado;
    }

    public void configurarResultadoSincronizacion(ResultadoIntegracion resultado) {
        resultadoSincronizacion = resultado;
    }

    public int getVerificaciones() {
        return verificaciones;
    }

    public int getSincronizaciones() {
        return sincronizaciones;
    }

    public ConfiguracionIntegracion getUltimaConfiguracionVerificada() {
        return ultimaConfiguracionVerificada;
    }

    public ConfiguracionIntegracion getUltimaConfiguracionSincronizada() {
        return ultimaConfiguracionSincronizada;
    }

    public String getUltimaReferenciaDatos() {
        return ultimaReferenciaDatos;
    }

    public void reiniciarInteracciones() {
        verificaciones = 0;
        sincronizaciones = 0;
        ultimaConfiguracionVerificada = null;
        ultimaConfiguracionSincronizada = null;
        ultimaReferenciaDatos = null;
    }

    @Override
    public ResultadoIntegracion verificarConexion(ConfiguracionIntegracion config) {
        verificaciones++;
        ultimaConfiguracionVerificada = config;
        return resultadoVerificacion;
    }

    @Override
    public ResultadoIntegracion sincronizarDatos(
            ConfiguracionIntegracion config,
            String referenciaDatos) {
        sincronizaciones++;
        ultimaConfiguracionSincronizada = config;
        ultimaReferenciaDatos = referenciaDatos;
        return resultadoSincronizacion;
    }
}
