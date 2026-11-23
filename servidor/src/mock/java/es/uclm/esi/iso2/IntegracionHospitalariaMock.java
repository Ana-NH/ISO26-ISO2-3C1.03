package es.uclm.esi.iso2;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;


public class IntegracionHospitalariaMock implements IntegracionHospitalaria {

    private final Map<TipoSistemaHospitalario, EstadoIntegracion> integraciones;

    public IntegracionHospitalariaMock() {
        integraciones = new EnumMap<>(TipoSistemaHospitalario.class);
        integraciones.put(TipoSistemaHospitalario.SSO, EstadoIntegracion.HABILITADA);
        integraciones.put(TipoSistemaHospitalario.HCE, EstadoIntegracion.HABILITADA);
    }

    @Override
    public void registrarIntegracion(TipoSistemaHospitalario tipo) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de sistema no puede ser nulo");
        }
        if (integraciones.containsKey(tipo)) {
            throw new IllegalArgumentException("Ya existe una integración para el sistema " + tipo);
        }

        integraciones.put(tipo, EstadoIntegracion.DESHABILITADA);
    }

    @Override
    public Map<TipoSistemaHospitalario, EstadoIntegracion> listarIntegraciones() {
        Map<TipoSistemaHospitalario, EstadoIntegracion> copia =
                new EnumMap<>(TipoSistemaHospitalario.class);
        copia.putAll(integraciones);
        return Collections.unmodifiableMap(copia);
    }

    @Override
    public EstadoIntegracion consultarEstado(TipoSistemaHospitalario tipo) {
        return obtenerEstadoRegistrado(tipo);
    }

    @Override
    public void habilitarIntegracion(TipoSistemaHospitalario tipo) {
        obtenerEstadoRegistrado(tipo);
        integraciones.put(tipo, EstadoIntegracion.HABILITADA);
    }

    @Override
    public void deshabilitarIntegracion(TipoSistemaHospitalario tipo) {
        obtenerEstadoRegistrado(tipo);
        integraciones.put(tipo, EstadoIntegracion.DESHABILITADA);
    }

    @Override
    public boolean probarConexion(TipoSistemaHospitalario tipo) {
        return obtenerEstadoRegistrado(tipo) == EstadoIntegracion.HABILITADA;
    }

    private EstadoIntegracion obtenerEstadoRegistrado(TipoSistemaHospitalario tipo) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de sistema no puede ser nulo");
        }

        EstadoIntegracion estado = integraciones.get(tipo);
        if (estado == null) {
            throw new IllegalArgumentException("No existe una integración para el sistema " + tipo);
        }
        return estado;
    }
}
