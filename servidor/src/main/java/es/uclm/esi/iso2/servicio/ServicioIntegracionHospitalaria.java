package es.uclm.esi.iso2.servicio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import es.uclm.esi.iso2.integracion.IntegracionHospitalaria;
import es.uclm.esi.iso2.modelo.ConfiguracionIntegracion;
import es.uclm.esi.iso2.modelo.EstadoIntegracion;
import es.uclm.esi.iso2.modelo.ResultadoIntegracion;

public class ServicioIntegracionHospitalaria {

    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";

    private final IntegracionHospitalaria integracionExterna;
    private final Map<String, ConfiguracionIntegracion> configuraciones;

    public ServicioIntegracionHospitalaria(IntegracionHospitalaria integracionExterna) {
        this.integracionExterna = Objects.requireNonNull(
                integracionExterna, "La integración externa no puede ser nula");
        this.configuraciones = new LinkedHashMap<>();
    }

    public synchronized ConfiguracionIntegracion registrarIntegracion(
            String rolActor,
            ConfiguracionIntegracion config) {
        validarAdministrador(rolActor);
        Objects.requireNonNull(config, "La configuración no puede ser nula");

        String id = config.getIdIntegracion();
        if (configuraciones.containsKey(id)) {
            throw new IllegalArgumentException("Ya existe una integración con identificador " + id);
        }

        ConfiguracionIntegracion registrada = copiar(config);
        registrada.setEstado(EstadoIntegracion.PENDIENTE);
        configuraciones.put(id, registrada);
        return copiar(registrada);
    }

    public ResultadoIntegracion activarYVerificar(String rolActor, String idIntegracion) {
        validarAdministrador(rolActor);
        ConfiguracionIntegracion config = buscarConfiguracion(idIntegracion);
        synchronized (config) {
            ResultadoIntegracion resultado = Objects.requireNonNull(
                    integracionExterna.verificarConexion(copiar(config)),
                    "La integración externa devolvió un resultado nulo");

            EstadoIntegracion estado = resultado.isExito()
                    ? EstadoIntegracion.ACTIVA
                    : EstadoIntegracion.ERROR_CONEXION;
            config.setEstado(estado);
            return new ResultadoIntegracion(resultado.isExito(), estado, resultado.getMensaje());
        }
    }

    public ResultadoIntegracion sincronizar(
            String rolActor,
            String idIntegracion,
            String referenciaDatos) {
        validarAdministrador(rolActor);
        ConfiguracionIntegracion config = buscarConfiguracion(idIntegracion);
        if (referenciaDatos == null || referenciaDatos.isBlank()) {
            throw new IllegalArgumentException("La referencia de datos no puede ser nula ni estar en blanco");
        }
        synchronized (config) {
            if (config.getEstado() != EstadoIntegracion.ACTIVA) {
                return new ResultadoIntegracion(
                        false, config.getEstado(), "La integración no está activa");
            }

            ResultadoIntegracion resultado = Objects.requireNonNull(
                    integracionExterna.sincronizarDatos(copiar(config), referenciaDatos),
                    "La integración externa devolvió un resultado nulo");
            EstadoIntegracion estado = resultado.isExito()
                    ? EstadoIntegracion.ACTIVA
                    : EstadoIntegracion.ERROR_CONEXION;
            config.setEstado(estado);
            return new ResultadoIntegracion(resultado.isExito(), estado, resultado.getMensaje());
        }
    }

    public EstadoIntegracion deshabilitarIntegracion(String rolActor, String idIntegracion) {
        validarAdministrador(rolActor);
        ConfiguracionIntegracion config = buscarConfiguracion(idIntegracion);
        synchronized (config) {
            config.setEstado(EstadoIntegracion.DESHABILITADA);
            return config.getEstado();
        }
    }

    public synchronized List<ConfiguracionIntegracion> consultarIntegraciones(String rolActor) {
        validarAdministrador(rolActor);
        List<ConfiguracionIntegracion> resultado = new ArrayList<>(configuraciones.size());
        for (ConfiguracionIntegracion config : configuraciones.values()) {
            resultado.add(copiar(config));
        }
        return List.copyOf(resultado);
    }

    private synchronized ConfiguracionIntegracion buscarConfiguracion(String idIntegracion) {
        if (idIntegracion == null || idIntegracion.isBlank()) {
            throw new IllegalArgumentException("El identificador no puede ser nulo ni estar en blanco");
        }
        ConfiguracionIntegracion config = configuraciones.get(idIntegracion);
        if (config == null) {
            throw new IllegalArgumentException("No existe una integración con identificador " + idIntegracion);
        }
        return config;
    }

    private static void validarAdministrador(String rolActor) {
        if (!ROL_ADMINISTRADOR.equals(rolActor)) {
            throw new SecurityException("La operación requiere el rol ADMINISTRADOR");
        }
    }

    private static ConfiguracionIntegracion copiar(ConfiguracionIntegracion config) {
        ConfiguracionIntegracion copia = new ConfiguracionIntegracion(
                config.getIdIntegracion(),
                config.getTipoSistema(),
                config.getEstandar(),
                config.getEndpointUrl());
        copia.setEstado(config.getEstado());
        return copia;
    }
}
